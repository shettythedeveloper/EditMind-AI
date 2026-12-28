package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun handleFlowError(error: Throwable, uid: String, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // ---------------- Projects ----------------

    fun observeProjects(): Flow<List<EditProject>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users").document(uid).collection("projects")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        EditProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveProject(project: EditProject): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects"
        return try {
            val uid = requireUserId()
            val cleanTitle = project.title.trim().ifBlank { "Untitled Edit" }.take(120)
            val safeRatio = if (project.aspectRatio in setOf("9:16", "16:9", "1:1")) project.aspectRatio else "9:16"
            val safeRes = if (project.resolution in setOf("720p", "1080p", "4K")) project.resolution else "1080p"
            val safeMode = if (project.mode in ProjectMode.entries.map { it.name }) project.mode else ProjectMode.MANUAL.name
            val safeMediaType = if (project.mediaType in MediaType.entries.map { it.name }) project.mediaType else MediaType.VIDEO.name
            val safeStatus = if (project.status in ProjectStatus.entries.map { it.name }) project.status else ProjectStatus.DRAFT.name

            val docRef = if (project.id.isNotBlank()) {
                db.collection("users").document(uid).collection("projects").document(project.id)
            } else {
                db.collection("users").document(uid).collection("projects").document()
            }
            docPath = docRef.path

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "title" to cleanTitle,
                "mode" to safeMode,
                "mediaType" to safeMediaType,
                "aspectRatio" to safeRatio,
                "resolution" to safeRes,
                "durationSeconds" to project.durationSeconds.coerceIn(0L, 3600L),
                "filterPreset" to project.filterPreset.take(64),
                "status" to safeStatus,
                "summary" to project.summary.take(1000),
                "aiPlanText" to project.aiPlanText.take(8000),
                "musicTrack" to project.musicTrack.take(120),
                "demoUsed" to project.demoUsed,
                "qaPurpose" to project.qaPurpose.take(120),
                "qaAudience" to project.qaAudience.take(120),
                "qaMood" to project.qaMood.take(120),
                "mediaCount" to project.mediaCount.coerceIn(0L, 100L),
                "brightness" to project.brightness.coerceIn(-1.0, 1.0),
                "contrast" to project.contrast.coerceIn(0.5, 2.0),
                "saturation" to project.saturation.coerceIn(0.0, 2.0),
                "thumbnailKey" to project.thumbnailKey.take(200),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            if (project.id.isNotBlank()) {
                val updatePayload = mapOf<String, Any?>(
                    "title" to cleanTitle,
                    "aspectRatio" to safeRatio,
                    "resolution" to safeRes,
                    "durationSeconds" to project.durationSeconds.coerceIn(0L, 3600L),
                    "filterPreset" to project.filterPreset.take(64),
                    "status" to safeStatus,
                    "summary" to project.summary.take(1000),
                    "aiPlanText" to project.aiPlanText.take(8000),
                    "musicTrack" to project.musicTrack.take(120),
                    "demoUsed" to project.demoUsed,
                    "brightness" to project.brightness.coerceIn(-1.0, 1.0),
                    "contrast" to project.contrast.coerceIn(0.5, 2.0),
                    "saturation" to project.saturation.coerceIn(0.0, 2.0),
                    "thumbnailKey" to project.thumbnailKey.take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (project.id.isNotBlank()) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank." }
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

    // ---------------- Custom Templates ----------------

    fun observeCustomTemplates(): Flow<List<CustomTemplate>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/custom_templates"
        emitAll(
            db.collection("users").document(uid).collection("custom_templates")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomTemplate::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveCustomTemplate(template: CustomTemplate): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/custom_templates"
        return try {
            val uid = requireUserId()
            val cleanName = template.name.trim().ifBlank { "Custom Preset" }.take(100)
            val safeRatio = if (template.aspectRatio in setOf("9:16", "16:9", "1:1")) template.aspectRatio else "9:16"
            val safeSource = if (template.sourceType in TemplateSourceType.entries.map { it.name }) template.sourceType else TemplateSourceType.JSON.name
            val docRef = db.collection("users").document(uid).collection("custom_templates").document()
            docPath = docRef.path

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "name" to cleanName,
                "category" to template.category.trim().ifBlank { "Reels" }.take(40),
                "sourceType" to safeSource,
                "aspectRatio" to safeRatio,
                "durationSeconds" to template.durationSeconds.coerceIn(1L, 600L),
                "filterPreset" to template.filterPreset.take(64),
                "transitionStyle" to template.transitionStyle.take(64),
                "musicMood" to template.musicMood.take(80),
                "sourceReference" to template.sourceReference.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomTemplate(templateId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/custom_templates/$templateId"
        return try {
            val uid = requireUserId()
            require(templateId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("custom_templates").document(templateId)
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

    // ---------------- Preferences ----------------

    fun observePreferences(): Flow<UserPreference?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/preferences/default"
        emitAll(
            db.collection("users").document(uid).collection("preferences").document("default")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserPreference::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun savePreferences(
        defaultAspectRatio: String,
        defaultResolution: String,
        autoCaptionsEnabled: Boolean,
        watermarkFree: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/preferences/default"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("preferences").document("default")
            docPath = docRef.path
            val safeRatio = if (defaultAspectRatio in setOf("9:16", "16:9", "1:1")) defaultAspectRatio else "9:16"
            val safeRes = if (defaultResolution in setOf("720p", "1080p", "4K")) defaultResolution else "1080p"
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "defaultAspectRatio" to safeRatio,
                        "defaultResolution" to safeRes,
                        "autoCaptionsEnabled" to autoCaptionsEnabled,
                        "watermarkFree" to watermarkFree,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "defaultAspectRatio" to safeRatio,
                        "defaultResolution" to safeRes,
                        "autoCaptionsEnabled" to autoCaptionsEnabled,
                        "watermarkFree" to watermarkFree,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // ---------------- Export History ----------------

    fun observeExportHistory(): Flow<List<ExportRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/export_history"
        emitAll(
            db.collection("users").document(uid).collection("export_history")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ExportRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun recordExport(
        projectTitle: String,
        format: String,
        resolution: String,
        aspectRatio: String,
        savedUri: String
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/export_history"
        return try {
            val uid = requireUserId()
            val safeFormat = if (format in setOf("MP4", "WebM", "PNG", "JPG")) format else "MP4"
            val safeRes = if (resolution in setOf("720p", "1080p", "4K")) resolution else "1080p"
            val safeRatio = if (aspectRatio in setOf("9:16", "16:9", "1:1")) aspectRatio else "9:16"
            val docRef = db.collection("users").document(uid).collection("export_history").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "projectTitle" to projectTitle.trim().ifBlank { "EditFlow Export" }.take(120),
                    "format" to safeFormat,
                    "resolution" to safeRes,
                    "aspectRatio" to safeRatio,
                    "savedUri" to savedUri.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
