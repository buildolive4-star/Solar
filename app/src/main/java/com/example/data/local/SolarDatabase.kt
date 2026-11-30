package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.CompanyProfile
import com.example.data.model.InquiryStatus
import com.example.data.model.ObstacleType
import com.example.data.model.PlantCategory
import com.example.data.model.RoofObstacle
import com.example.data.model.RoofType
import com.example.data.model.SolarInquiry
import com.example.data.model.SolarProject
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "solar_projects")
data class SolarProjectEntity(
    @PrimaryKey val id: String,
    val projectName: String,
    val clientName: String,
    val clientPhone: String,
    val cityName: String,
    val stage: String,
    val category: String,
    val roofType: String,
    val roofLengthM: Double,
    val roofWidthM: Double,
    val buildingHeightM: Double,
    val parapetHeightM: Double,
    val azimuthDeg: Double,
    val tiltDeg: Double,
    val panelWattageW: Long,
    val portraitOrientation: Boolean,
    val tariffInrPerKwh: Double,
    val costPerWattInr: Double,
    val estimatedKw: Double,
    val panelCount: Long,
    val shadingLossPct: Double,
    val obstaclesJson: String,
    val notes: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): SolarProject = SolarProject(
        id = id,
        projectName = projectName,
        clientName = clientName,
        clientPhone = clientPhone,
        cityName = cityName,
        stage = stage,
        category = category,
        roofType = roofType,
        roofLengthM = roofLengthM,
        roofWidthM = roofWidthM,
        buildingHeightM = buildingHeightM,
        parapetHeightM = parapetHeightM,
        azimuthDeg = azimuthDeg,
        tiltDeg = tiltDeg,
        panelWattageW = panelWattageW,
        portraitOrientation = portraitOrientation,
        tariffInrPerKwh = tariffInrPerKwh,
        costPerWattInr = costPerWattInr,
        estimatedKw = estimatedKw,
        panelCount = panelCount,
        shadingLossPct = shadingLossPct,
        obstacles = decodeObstacles(obstaclesJson),
        notes = notes,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun encodeObstacles(list: List<RoofObstacle>): String {
            val arr = JSONArray()
            list.take(25).forEach { obs ->
                arr.put(
                    JSONObject().apply {
                        put("id", obs.id)
                        put("type", obs.type.name)
                        put("label", obs.label)
                        put("xNorm", obs.xNorm)
                        put("yNorm", obs.yNorm)
                        put("widthM", obs.widthM)
                        put("depthM", obs.depthM)
                        put("heightM", obs.heightM)
                    }
                )
            }
            return arr.toString()
        }

        fun decodeObstacles(json: String): List<RoofObstacle> {
            if (json.isBlank()) return emptyList()
            return try {
                val arr = JSONArray(json)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val type = ObstacleType.fromRaw(o.optString("type"))
                    RoofObstacle(
                        id = o.optString("id").ifBlank { "obs_$i" },
                        type = type,
                        label = o.optString("label").ifBlank { type.label },
                        xNorm = o.optDouble("xNorm", 0.2).coerceIn(0.05, 0.95),
                        yNorm = o.optDouble("yNorm", 0.2).coerceIn(0.05, 0.95),
                        widthM = o.optDouble("widthM", type.defaultWidthM).coerceIn(0.5, 15.0),
                        depthM = o.optDouble("depthM", type.defaultDepthM).coerceIn(0.5, 15.0),
                        heightM = o.optDouble("heightM", type.defaultHeightM).coerceIn(0.5, 15.0)
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

@Entity(tableName = "solar_inquiries")
data class SolarInquiryEntity(
    @PrimaryKey val id: String,
    val customerName: String,
    val phone: String,
    val cityName: String,
    val monthlyBillInr: Double,
    val recommendedKw: Double,
    val category: String,
    val roofType: String,
    val address: String,
    val notes: String,
    val status: String,
    val createdAtMillis: Long
) {
    fun toDomain(): SolarInquiry = SolarInquiry(
        id = id,
        customerName = customerName,
        phone = phone,
        cityName = cityName,
        monthlyBillInr = monthlyBillInr,
        recommendedKw = recommendedKw,
        category = PlantCategory.fromRaw(category),
        roofType = RoofType.fromRaw(roofType),
        address = address,
        notes = notes,
        status = InquiryStatus.fromRaw(status),
        createdAtMillis = createdAtMillis
    )
}

@Entity(tableName = "company_profile")
data class CompanyProfileEntity(
    @PrimaryKey val id: String = "company",
    val companyName: String,
    val installerPhone: String,
    val installerEmail: String,
    val city: String,
    val defaultTariff: Double,
    val defaultCostPerWatt: Double
) {
    fun toDomain(): CompanyProfile = CompanyProfile(
        id = id,
        companyName = companyName,
        installerPhone = installerPhone,
        installerEmail = installerEmail,
        city = city,
        defaultTariff = defaultTariff,
        defaultCostPerWatt = defaultCostPerWatt
    )
}

@Dao
interface SolarProjectDao {
    @Query("SELECT * FROM solar_projects ORDER BY updatedAtMillis DESC")
    fun observeAllProjects(): Flow<List<SolarProjectEntity>>

    @Query("SELECT * FROM solar_projects WHERE id = :projectId LIMIT 1")
    suspend fun getProjectById(projectId: String): SolarProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(entity: SolarProjectEntity)

    @Query("UPDATE solar_projects SET stage = :stage, updatedAtMillis = :updatedAtMillis WHERE id = :projectId")
    suspend fun updateStage(projectId: String, stage: String, updatedAtMillis: Long)

    @Query("DELETE FROM solar_projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: String)
}

@Dao
interface SolarInquiryDao {
    @Query("SELECT * FROM solar_inquiries ORDER BY createdAtMillis DESC")
    fun observeAllInquiries(): Flow<List<SolarInquiryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInquiry(entity: SolarInquiryEntity)

    @Query("UPDATE solar_inquiries SET status = :status WHERE id = :inquiryId")
    suspend fun updateStatus(inquiryId: String, status: String)

    @Query("DELETE FROM solar_inquiries WHERE id = :inquiryId")
    suspend fun deleteInquiryById(inquiryId: String)
}

@Dao
interface CompanyProfileDao {
    @Query("SELECT * FROM company_profile WHERE id = 'company' LIMIT 1")
    fun observeProfile(): Flow<CompanyProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(entity: CompanyProfileEntity)
}

@Database(
    entities = [SolarProjectEntity::class, SolarInquiryEntity::class, CompanyProfileEntity::class],
    version = 2,
    exportSchema = false
)
abstract class SolarDatabase : RoomDatabase() {
    abstract fun solarProjectDao(): SolarProjectDao
    abstract fun solarInquiryDao(): SolarInquiryDao
    abstract fun companyProfileDao(): CompanyProfileDao

    companion object {
        @Volatile
        private var INSTANCE: SolarDatabase? = null

        fun getInstance(context: Context): SolarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SolarDatabase::class.java,
                    "heliogrid_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
