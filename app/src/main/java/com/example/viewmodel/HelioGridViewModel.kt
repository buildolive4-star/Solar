package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalSolarRepository
import com.example.data.model.CompanyProfile
import com.example.data.model.ElectricalDesign
import com.example.data.model.FinancialAnalysis
import com.example.data.model.IndiaCities
import com.example.data.model.InquiryStatus
import com.example.data.model.ObstacleType
import com.example.data.model.PlantCategory
import com.example.data.model.ProjectStage
import com.example.data.model.RoofObstacle
import com.example.data.model.RoofType
import com.example.data.model.SolarInquiry
import com.example.data.model.SolarProject
import com.example.data.model.SolarSimulationResult
import com.example.data.model.UiState
import com.example.domain.SolarEngine
import com.example.domain.StudioDesignConfig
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
import kotlin.math.roundToInt

data class StudioBundle(
    val config: StudioDesignConfig,
    val simulation: SolarSimulationResult,
    val electrical: ElectricalDesign,
    val financial: FinancialAnalysis
)

class HelioGridViewModel(
    private val repository: LocalSolarRepository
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

    val projectsState: StateFlow<UiState<List<SolarProject>>> = repository.observeProjects()
        .map<List<SolarProject>, UiState<List<SolarProject>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing local projects", error)
            emit(UiState.Error(error.message ?: "Failed to load saved designs"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val inquiriesState: StateFlow<UiState<List<SolarInquiry>>> = repository.observeInquiries()
        .map<List<SolarInquiry>, UiState<List<SolarInquiry>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing inquiries", error)
            emit(UiState.Error(error.message ?: "Failed to load inquiries"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val companyProfile: StateFlow<CompanyProfile> = repository.observeCompanyProfile()
        .map { it ?: CompanyProfile() }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing local profile", error)
            emit(CompanyProfile())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CompanyProfile()
        )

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

    fun applyQuickSizePreset(targetKw: Int) {
        val preset = when (targetKw) {
            3 -> Triple(8.0, 6.5, PlantCategory.RESIDENTIAL)
            5 -> Triple(10.5, 8.0, PlantCategory.RESIDENTIAL)
            10 -> Triple(14.5, 11.0, PlantCategory.RESIDENTIAL)
            else -> Triple(20.0, 14.5, PlantCategory.COMMERCIAL)
        }
        val (len, wid, cat) = preset
        val defaultObstacles = when (targetKw) {
            3 -> listOf(
                RoofObstacle(
                    id = "obs_tank_preset",
                    type = ObstacleType.WATER_TANK,
                    label = "Water Tank",
                    xNorm = 0.16,
                    yNorm = 0.20,
                    widthM = 1.4,
                    depthM = 1.4,
                    heightM = 1.9
                )
            )
            else -> listOf(
                RoofObstacle(
                    id = "obs_tank_preset",
                    type = ObstacleType.WATER_TANK,
                    label = "Water Tank",
                    xNorm = 0.15,
                    yNorm = 0.20,
                    widthM = 1.5,
                    depthM = 1.5,
                    heightM = 2.0
                ),
                RoofObstacle(
                    id = "obs_mumty_preset",
                    type = ObstacleType.MUMTY,
                    label = "Stair Room",
                    xNorm = 0.82,
                    yNorm = 0.22,
                    widthM = 2.5,
                    depthM = 2.3,
                    heightM = 2.6
                )
            )
        }
        _designConfig.update {
            it.copy(
                roofLengthM = len,
                roofWidthM = wid,
                category = cat,
                buildingHeightM = if (targetKw >= 20) 9.0 else 7.0,
                obstacles = defaultObstacles,
                excludeShadedMode = false
            )
        }
        _selectedObstacleId.value = null
        _statusBanner.value = "Loaded $targetKw kW rooftop preset"
    }

    fun toggleExcludeShadedMode() {
        _designConfig.update { it.copy(excludeShadedMode = !it.excludeShadedMode) }
        val active = _designConfig.value.excludeShadedMode
        _statusBanner.value = if (active) {
            "Shaded panels hidden for higher efficiency"
        } else {
            "Showing all panels on the roof"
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
                        cfg.copy(sunHour = if (next > 17.5) 7.0 else next)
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
        if (current.size >= 15) {
            _statusBanner.value = "Maximum 15 obstacles allowed"
            return
        }
        val offset = ((current.size * 19) % 58) / 100.0
        val newObs = RoofObstacle(
            id = "obs_${System.currentTimeMillis()}",
            type = type,
            label = "${type.label} ${current.size + 1}",
            xNorm = (0.18 + offset).coerceIn(0.12, 0.88),
            yNorm = (0.20 + (offset * 0.55)).coerceIn(0.12, 0.88),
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
            projectName = "New Home Solar",
            clientName = "New Customer",
            clientPhone = "",
            cityName = city.name,
            tiltDeg = city.optimalTiltDeg,
            tariffInrPerKwh = prof.defaultTariff,
            costPerWattInr = prof.defaultCostPerWatt
        )
        _selectedObstacleId.value = null
        _statusBanner.value = "Started a fresh 3D rooftop design"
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
        _statusBanner.value = "Opened '${project.projectName}' in 3D"
    }

    fun loadInquiryInto3D(inquiry: SolarInquiry) {
        val city = IndiaCities.byName(inquiry.cityName)
        val kw = inquiry.recommendedKw.coerceIn(2.0, 40.0)
        // Estimate suitable roof dimensions to comfortably fit the recommended kW
        val (roofL, roofW) = when {
            kw <= 3.5 -> 8.5 to 6.5
            kw <= 6.0 -> 11.0 to 8.5
            kw <= 10.5 -> 14.5 to 11.0
            kw <= 16.0 -> 18.0 to 13.0
            else -> 22.0 to 15.0
        }
        val cleanName = inquiry.customerName.ifBlank { "Customer" }
        _designConfig.value = StudioDesignConfig(
            activeProjectId = null,
            projectName = "$cleanName ${kw.roundToInt()} kW Solar",
            clientName = cleanName,
            clientPhone = inquiry.phone,
            cityName = city.name,
            category = inquiry.category,
            roofType = inquiry.roofType,
            roofLengthM = roofL,
            roofWidthM = roofW,
            tiltDeg = city.optimalTiltDeg,
            tariffInrPerKwh = city.typicalTariffInr,
            notes = listOf(inquiry.address, inquiry.notes).filter { it.isNotBlank() }.joinToString(" • ")
        )
        _selectedObstacleId.value = null
        _statusBanner.value = "Loaded ${cleanName}'s ${kw.roundToInt()} kW inquiry into 3D"
    }

    fun submitInquiry(
        customerName: String,
        phone: String,
        cityName: String,
        monthlyBillInr: Double,
        recommendedKw: Double,
        category: PlantCategory,
        roofType: RoofType,
        address: String,
        notes: String,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.addInquiry(
                customerName = customerName,
                phone = phone,
                cityName = cityName,
                monthlyBillInr = monthlyBillInr,
                recommendedKw = recommendedKw,
                category = category,
                roofType = roofType,
                address = address,
                notes = notes
            )
            result.fold(
                onSuccess = {
                    _statusBanner.value = "Inquiry saved for ${customerName.ifBlank { "Customer" }}"
                    onSaved()
                },
                onFailure = { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not save inquiry"
                }
            )
        }
    }

    fun updateInquiryStatus(inquiryId: String, status: InquiryStatus) {
        viewModelScope.launch {
            val result = repository.updateInquiryStatus(inquiryId, status)
            result.fold(
                onSuccess = { _statusBanner.value = "Inquiry marked as ${status.label}" },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Status update failed" }
            )
        }
    }

    fun deleteInquiry(inquiryId: String) {
        viewModelScope.launch {
            val result = repository.deleteInquiry(inquiryId)
            result.fold(
                onSuccess = { _statusBanner.value = "Inquiry removed" },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Delete failed" }
            )
        }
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
                    projectName = projectName.trim().ifBlank { "Home Solar Design" },
                    clientName = clientName.trim().ifBlank { "Customer" },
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
                    _statusBanner.value = "Design '${currentCfg.projectName}' saved"
                },
                onFailure = { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to save design"
                }
            )
        }
    }

    fun updateStage(projectId: String, stage: ProjectStage) {
        viewModelScope.launch {
            val result = repository.updateProjectStage(projectId, stage)
            result.fold(
                onSuccess = { _statusBanner.value = "Updated status to ${stage.label}" },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Update failed" }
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
                    _statusBanner.value = "Design deleted"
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
                defaultCostPerWatt = defaultCostPerWatt
            )
            result.fold(
                onSuccess = { _statusBanner.value = "Company details saved" },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Could not save details" }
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
