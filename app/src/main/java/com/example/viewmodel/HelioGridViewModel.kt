package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.SolarRepository
import com.example.data.model.CompanyProfile
import com.example.data.model.ElectricalDesign
import com.example.data.model.FinancialAnalysis
import com.example.data.model.IndiaCities
import com.example.data.model.ObstacleType
import com.example.data.model.PlantCategory
import com.example.data.model.ProjectStage
import com.example.data.model.RoofObstacle
import com.example.data.model.RoofType
import com.example.data.model.SolarProject
import com.example.data.model.SolarSimulationResult
import com.example.data.model.UiState
import com.example.domain.SolarEngine
import com.example.domain.StudioDesignConfig
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class StudioBundle(
    val config: StudioDesignConfig,
    val simulation: SolarSimulationResult,
    val electrical: ElectricalDesign,
    val financial: FinancialAnalysis
)

class HelioGridViewModel(
    private val repository: SolarRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _designConfig = MutableStateFlow(StudioDesignConfig())
    val designConfig: StateFlow<StudioDesignConfig> = _designConfig.asStateFlow()

    val studioBundle: StateFlow<StudioBundle> = _designConfig
        .map { cfg ->
            val sim = SolarEngine.simulateRoofDesign(cfg)
            val elec = SolarEngine.computeElectricalDesign(cfg, sim)
            val fin = SolarEngine.computeFinancialAnalysis(cfg, sim, elec)
            StudioBundle(cfg, sim, elec, fin)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = run {
                val cfg = StudioDesignConfig()
                val sim = SolarEngine.simulateRoofDesign(cfg)
                val elec = SolarEngine.computeElectricalDesign(cfg, sim)
                val fin = SolarEngine.computeFinancialAnalysis(cfg, sim, elec)
                StudioBundle(cfg, sim, elec, fin)
            }
        )

    private val _sunAnimating = MutableStateFlow(false)
    val sunAnimating: StateFlow<Boolean> = _sunAnimating.asStateFlow()
    private var sunAnimJob: Job? = null

    private val _selectedObstacleId = MutableStateFlow<String?>(null)
    val selectedObstacleId: StateFlow<String?> = _selectedObstacleId.asStateFlow()

    private val _savingProject = MutableStateFlow(false)
    val savingProject: StateFlow<Boolean> = _savingProject.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val projectsState: StateFlow<UiState<List<SolarProject>>> = repository.observeProjects(currentUserId)
        .map<List<SolarProject>, UiState<List<SolarProject>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing solar projects", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to sync projects"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val companyProfile: StateFlow<CompanyProfile> = repository.observeCompanyProfile(currentUserId)
        .map { it ?: CompanyProfile(userId = currentUserId) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing company profile", firestoreError ?: error)
            emit(CompanyProfile(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CompanyProfile(userId = currentUserId)
        )

    private val _hasSavedCompanyProfile = MutableStateFlow(false)
    val hasSavedCompanyProfile: StateFlow<Boolean> = _hasSavedCompanyProfile.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeCompanyProfile(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                }
                .collect { profile ->
                    _hasSavedCompanyProfile.value = profile != null
                }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun postBanner(message: String) {
        _statusBanner.value = message
    }

    fun updateDesign(transform: (StudioDesignConfig) -> StudioDesignConfig) {
        _designConfig.update(transform)
    }

    fun selectCity(cityName: String) {
        val city = IndiaCities.byName(cityName)
        _designConfig.update {
            it.copy(
                cityName = city.name,
                tiltDeg = city.optimalTiltDeg,
                tariffInrPerKwh = city.typicalTariffInr
            )
        }
    }

    fun applyFieldSensorMeasurements(azimuthDeg: Double? = null, tiltDeg: Double? = null) {
        _designConfig.update { cfg ->
            cfg.copy(
                azimuthDeg = azimuthDeg?.coerceIn(0.0, 360.0) ?: cfg.azimuthDeg,
                tiltDeg = tiltDeg?.coerceIn(0.0, 60.0) ?: cfg.tiltDeg
            )
        }
        val parts = buildList {
            if (azimuthDeg != null) add("Azimuth ${azimuthDeg.toInt()}°")
            if (tiltDeg != null) add("Tilt ${tiltDeg.toInt()}°")
        }
        _statusBanner.value = "Applied ${parts.joinToString(" & ")} to 3D Studio"
    }

    fun toggleExcludeShadedMode() {
        _designConfig.update { it.copy(excludeShadedMode = !it.excludeShadedMode) }
        val active = _designConfig.value.excludeShadedMode
        _statusBanner.value = if (active) {
            "Auto-Optimize ON: Heavily shaded modules removed"
        } else {
            "Showing full roof array including shaded zones"
        }
    }

    fun toggleSunAnimation() {
        if (_sunAnimating.value) {
            stopSunAnimation()
        } else {
            _sunAnimating.value = true
            sunAnimJob = viewModelScope.launch {
                while (isActive && _sunAnimating.value) {
                    _designConfig.update { cfg ->
                        val next = cfg.sunHour + 0.25
                        cfg.copy(sunHour = if (next > 17.5) 6.5 else next)
                    }
                    delay(120L)
                }
            }
        }
    }

    fun stopSunAnimation() {
        _sunAnimating.value = false
        sunAnimJob?.cancel()
        sunAnimJob = null
    }

    fun addObstacle(type: ObstacleType) {
        val current = _designConfig.value.obstacles
        if (current.size >= 25) {
            _statusBanner.value = "Maximum 25 obstacles allowed per rooftop"
            return
        }
        val offset = ((current.size * 17) % 60) / 100.0
        val newObs = RoofObstacle(
            id = "obs_${System.currentTimeMillis()}",
            type = type,
            label = "${type.label} ${current.size + 1}",
            xNorm = (0.20 + offset).coerceIn(0.12, 0.88),
            yNorm = (0.20 + (offset * 0.6)).coerceIn(0.12, 0.88),
            widthM = type.defaultWidthM,
            depthM = type.defaultDepthM,
            heightM = type.defaultHeightM
        )
        _designConfig.update { it.copy(obstacles = it.obstacles + newObs) }
        _selectedObstacleId.value = newObs.id
    }

    fun selectObstacle(id: String?) {
        _selectedObstacleId.value = id
    }

    fun updateObstacle(id: String, transform: (RoofObstacle) -> RoofObstacle) {
        _designConfig.update { cfg ->
            cfg.copy(
                obstacles = cfg.obstacles.map { obs ->
                    if (obs.id == id) transform(obs) else obs
                }
            )
        }
    }

    fun removeObstacle(id: String) {
        _designConfig.update { cfg ->
            cfg.copy(obstacles = cfg.obstacles.filterNot { it.id == id })
        }
        if (_selectedObstacleId.value == id) {
            _selectedObstacleId.value = null
        }
    }

    fun startNewBlankProject() {
        val prof = companyProfile.value
        val city = IndiaCities.byName(prof.city)
        _designConfig.value = StudioDesignConfig(
            activeProjectId = null,
            projectName = "New Rooftop Solar Plant",
            clientName = "New Customer",
            clientPhone = "",
            cityName = city.name,
            tiltDeg = city.optimalTiltDeg,
            tariffInrPerKwh = prof.defaultTariff,
            costPerWattInr = prof.defaultCostPerWatt
        )
        _selectedObstacleId.value = null
        _statusBanner.value = "Started a fresh 3D rooftop canvas"
    }

    fun loadProjectIntoStudio(project: SolarProject) {
        _designConfig.value = StudioDesignConfig(
            activeProjectId = project.id.ifBlank { null },
            projectName = project.projectName,
            clientName = project.clientName,
            clientPhone = project.clientPhone,
            cityName = project.cityName,
            category = project.parsedCategory(),
            roofType = project.parsedRoofType(),
            roofLengthM = project.roofLengthM,
            roofWidthM = project.roofWidthM,
            buildingHeightM = project.buildingHeightM,
            parapetHeightM = project.parapetHeightM,
            azimuthDeg = project.azimuthDeg,
            tiltDeg = project.tiltDeg,
            panelWattageW = project.panelWattageW.toInt(),
            portraitOrientation = project.portraitOrientation,
            tariffInrPerKwh = project.tariffInrPerKwh,
            costPerWattInr = project.costPerWattInr,
            obstacles = project.parsedObstacles(),
            notes = project.notes
        )
        _selectedObstacleId.value = null
        _statusBanner.value = "Loaded '${project.projectName}' into 3D Studio"
    }

    fun saveActiveProject(
        projectName: String,
        clientName: String,
        clientPhone: String,
        stage: ProjectStage,
        notes: String
    ) {
        viewModelScope.launch {
            _savingProject.value = true
            _designConfig.update {
                it.copy(
                    projectName = projectName.trim().ifBlank { "Untitled Solar Plant" },
                    clientName = clientName.trim().ifBlank { "Walk-in Client" },
                    clientPhone = clientPhone.trim(),
                    notes = notes.trim()
                )
            }
            val currentCfg = _designConfig.value
            val currentSim = SolarEngine.simulateRoofDesign(currentCfg)
            val result = repository.saveOrUpdateProject(currentCfg, currentSim, stage)
            _savingProject.value = false
            result.fold(
                onSuccess = { docId ->
                    _designConfig.update { it.copy(activeProjectId = docId) }
                    _statusBanner.value = "Saved '${currentCfg.projectName}' to Cloud"
                },
                onFailure = { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to save project"
                }
            )
        }
    }

    fun updateStage(projectId: String, stage: ProjectStage) {
        viewModelScope.launch {
            val result = repository.updateProjectStage(projectId, stage)
            result.fold(
                onSuccess = { _statusBanner.value = "Stage updated to ${stage.label}" },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Stage update failed" }
            )
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            val result = repository.deleteProject(projectId)
            result.fold(
                onSuccess = {
                    if (_designConfig.value.activeProjectId == projectId) {
                        _designConfig.update { it.copy(activeProjectId = null) }
                    }
                    _statusBanner.value = "Project deleted"
                },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Delete failed" }
            )
        }
    }

    fun saveCompanyBranding(
        companyName: String,
        phone: String,
        email: String,
        city: String,
        defaultTariff: Double,
        defaultCostPerWatt: Double
    ) {
        viewModelScope.launch {
            val result = repository.saveCompanyProfile(
                companyName = companyName,
                phone = phone,
                email = email,
                city = city,
                defaultTariff = defaultTariff,
                defaultCostPerWatt = defaultCostPerWatt,
                isExisting = _hasSavedCompanyProfile.value
            )
            result.fold(
                onSuccess = { _statusBanner.value = "Company proposal branding saved" },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Could not save profile" }
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopSunAnimation()
    }

    private companion object {
        const val TAG = "HelioGridVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
