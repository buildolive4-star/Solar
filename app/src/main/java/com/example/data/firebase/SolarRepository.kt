package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.CompanyProfile
import com.example.data.model.ProjectStage
import com.example.data.model.RoofObstacle
import com.example.data.model.SolarProject
import com.example.data.model.SolarSimulationResult
import com.example.domain.StudioDesignConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SolarRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProjects(userId: String): Flow<List<SolarProject>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users").document(uid).collection("projects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SolarProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCompanyProfile(userId: String): Flow<CompanyProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/profiles/company"
        emitAll(
            db.collection("users").document(uid).collection("profiles").document("company")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CompanyProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveOrUpdateProject(
        config: StudioDesignConfig,
        sim: SolarSimulationResult,
        stage: ProjectStage
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects"
        return try {
            val uid = requireUserId()
            val cleanProjectName = config.projectName.trim().ifBlank { "Untitled Solar Plant" }.take(120)
            val cleanClientName = config.clientName.trim().ifBlank { "Walk-in Client" }.take(100)
            val cleanPhone = config.clientPhone.trim().take(30)
            val cleanCity = config.cityName.trim().ifBlank { "Jaipur" }.take(60)
            val cleanNotes = config.notes.trim().take(1000)
            val boundedObstacles = config.obstacles.take(25).map(RoofObstacle::toFirestoreMap)

            val commonFields = mutableMapOf<String, Any>(
                "projectName" to cleanProjectName,
                "clientName" to cleanClientName,
                "clientPhone" to cleanPhone,
                "cityName" to cleanCity,
                "stage" to stage.name,
                "category" to config.category.name,
                "roofType" to config.roofType.name,
                "roofLengthM" to config.roofLengthM.coerceIn(3.0, 100.0),
                "roofWidthM" to config.roofWidthM.coerceIn(3.0, 100.0),
                "buildingHeightM" to config.buildingHeightM.coerceIn(2.0, 60.0),
                "parapetHeightM" to config.parapetHeightM.coerceIn(0.0, 3.0),
                "azimuthDeg" to config.azimuthDeg.coerceIn(0.0, 360.0),
                "tiltDeg" to config.tiltDeg.coerceIn(0.0, 60.0),
                "panelWattageW" to config.panelWattageW.toLong().coerceIn(250L, 800L),
                "portraitOrientation" to config.portraitOrientation,
                "tariffInrPerKwh" to config.tariffInrPerKwh.coerceIn(1.0, 30.0),
                "costPerWattInr" to config.costPerWattInr.coerceIn(20.0, 150.0),
                "estimatedKw" to sim.systemDcKw.coerceIn(0.0, 5000.0),
                "panelCount" to sim.totalPanels.toLong().coerceIn(0L, 20000L),
                "shadingLossPct" to sim.annualShadingLossPct.coerceIn(0.0, 100.0),
                "obstacles" to boundedObstacles,
                "notes" to cleanNotes,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val existingId = config.activeProjectId
            val projectsCol = db.collection("users").document(uid).collection("projects")
            if (!existingId.isNullOrBlank()) {
                val docRef = projectsCol.document(existingId)
                docPath = docRef.path
                docRef.update(commonFields).await()
                Result.success(existingId)
            } else {
                val docRef = projectsCol.document()
                docPath = docRef.path
                val createPayload = commonFields.toMutableMap().apply {
                    put("userId", uid)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
                Result.success(docRef.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (config.activeProjectId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE
            handleFirestoreError(e, op, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProjectStage(projectId: String, newStage: ProjectStage): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "stage" to newStage.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCompanyProfile(
        companyName: String,
        phone: String,
        email: String,
        city: String,
        defaultTariff: Double,
        defaultCostPerWatt: Double,
        isExisting: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/profiles/company"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("profiles").document("company")
            docPath = docRef.path

            val updateMap = mapOf<String, Any>(
                "companyName" to companyName.trim().ifBlank { "HelioGrid Solar EPC" }.take(120),
                "installerPhone" to phone.trim().take(30),
                "installerEmail" to email.trim().take(120),
                "city" to city.trim().ifBlank { "Jaipur" }.take(60),
                "defaultTariff" to defaultTariff.coerceIn(1.0, 30.0),
                "defaultCostPerWatt" to defaultCostPerWatt.coerceIn(20.0, 150.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isExisting) {
                docRef.update(updateMap).await()
            } else {
                val createMap = updateMap.toMutableMap().apply {
                    put("userId", uid)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isExisting) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
