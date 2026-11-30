package com.example.data.local

import com.example.data.model.CompanyProfile
import com.example.data.model.InquiryStatus
import com.example.data.model.PlantCategory
import com.example.data.model.ProjectStage
import com.example.data.model.RoofType
import com.example.data.model.SolarInquiry
import com.example.data.model.SolarProject
import com.example.data.model.SolarSimulationResult
import com.example.domain.StudioDesignConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class LocalSolarRepository(
    private val projectDao: SolarProjectDao,
    private val inquiryDao: SolarInquiryDao,
    private val profileDao: CompanyProfileDao
) {
    fun observeProjects(): Flow<List<SolarProject>> =
        projectDao.observeAllProjects().map { list -> list.map { it.toDomain() } }

    fun observeInquiries(): Flow<List<SolarInquiry>> =
        inquiryDao.observeAllInquiries().map { list -> list.map { it.toDomain() } }

    fun observeCompanyProfile(): Flow<CompanyProfile?> =
        profileDao.observeProfile().map { it?.toDomain() }

    suspend fun saveOrUpdateProject(
        config: StudioDesignConfig,
        sim: SolarSimulationResult,
        stage: ProjectStage
    ): Result<String> {
        return try {
            val now = System.currentTimeMillis()
            val id = config.activeProjectId?.takeIf { it.isNotBlank() } ?: "proj_${UUID.randomUUID().toString().take(8)}"
            val existing = projectDao.getProjectById(id)
            val entity = SolarProjectEntity(
                id = id,
                projectName = config.projectName.trim().ifBlank { "Untitled Solar Plant" }.take(120),
                clientName = config.clientName.trim().ifBlank { "Walk-in Client" }.take(100),
                clientPhone = config.clientPhone.trim().take(30),
                cityName = config.cityName.trim().ifBlank { "Jaipur" }.take(60),
                stage = stage.name,
                category = config.category.name,
                roofType = config.roofType.name,
                roofLengthM = config.roofLengthM.coerceIn(3.0, 100.0),
                roofWidthM = config.roofWidthM.coerceIn(3.0, 100.0),
                buildingHeightM = config.buildingHeightM.coerceIn(2.0, 60.0),
                parapetHeightM = config.parapetHeightM.coerceIn(0.0, 3.0),
                azimuthDeg = config.azimuthDeg.coerceIn(0.0, 360.0),
                tiltDeg = config.tiltDeg.coerceIn(0.0, 60.0),
                panelWattageW = config.panelWattageW.toLong().coerceIn(250L, 800L),
                portraitOrientation = config.portraitOrientation,
                tariffInrPerKwh = config.tariffInrPerKwh.coerceIn(1.0, 30.0),
                costPerWattInr = config.costPerWattInr.coerceIn(20.0, 150.0),
                estimatedKw = sim.systemDcKw.coerceIn(0.0, 5000.0),
                panelCount = sim.totalPanels.toLong().coerceIn(0L, 20000L),
                shadingLossPct = sim.annualShadingLossPct.coerceIn(0.0, 100.0),
                obstaclesJson = SolarProjectEntity.encodeObstacles(config.obstacles),
                notes = config.notes.trim().take(1000),
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now
            )
            projectDao.upsertProject(entity)
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProjectStage(projectId: String, newStage: ProjectStage): Result<Unit> {
        return try {
            require(projectId.isNotBlank()) { "Project ID must not be blank" }
            projectDao.updateStage(projectId, newStage.name, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        return try {
            require(projectId.isNotBlank()) { "Project ID must not be blank" }
            projectDao.deleteProjectById(projectId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addInquiry(
        customerName: String,
        phone: String,
        cityName: String,
        monthlyBillInr: Double,
        recommendedKw: Double,
        category: PlantCategory,
        roofType: RoofType,
        address: String,
        notes: String
    ): Result<String> {
        return try {
            val id = "inq_${UUID.randomUUID().toString().take(8)}"
            inquiryDao.upsertInquiry(
                SolarInquiryEntity(
                    id = id,
                    customerName = customerName.trim().ifBlank { "New Customer" }.take(100),
                    phone = phone.trim().take(30),
                    cityName = cityName.trim().ifBlank { "Jaipur" }.take(60),
                    monthlyBillInr = monthlyBillInr.coerceIn(500.0, 500000.0),
                    recommendedKw = recommendedKw.coerceIn(1.0, 500.0),
                    category = category.name,
                    roofType = roofType.name,
                    address = address.trim().take(200),
                    notes = notes.trim().take(500),
                    status = InquiryStatus.NEW.name,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateInquiryStatus(inquiryId: String, status: InquiryStatus): Result<Unit> {
        return try {
            inquiryDao.updateStatus(inquiryId, status.name)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteInquiry(inquiryId: String): Result<Unit> {
        return try {
            inquiryDao.deleteInquiryById(inquiryId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveCompanyProfile(
        companyName: String,
        phone: String,
        email: String,
        city: String,
        defaultTariff: Double,
        defaultCostPerWatt: Double
    ): Result<Unit> {
        return try {
            profileDao.upsertProfile(
                CompanyProfileEntity(
                    id = "company",
                    companyName = companyName.trim().ifBlank { "HelioGrid Solar" }.take(120),
                    installerPhone = phone.trim().take(30),
                    installerEmail = email.trim().take(120),
                    city = city.trim().ifBlank { "Jaipur" }.take(60),
                    defaultTariff = defaultTariff.coerceIn(1.0, 30.0),
                    defaultCostPerWatt = defaultCostPerWatt.coerceIn(20.0, 150.0)
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
