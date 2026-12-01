package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ClipExportStatus
import com.example.data.model.StudioSettings
import com.example.data.model.VideoProject
import com.example.data.model.ViralClip
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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

class StudioRepository(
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

    fun observeProjects(userId: String): Flow<List<VideoProject>> = flow {
        val path = "users/$userId/projects"
        emitAll(
            db.collection("users").document(userId).collection("projects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VideoProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeClips(userId: String, projectId: String): Flow<List<ViralClip>> = flow {
        val path = "users/$userId/projects/$projectId/clips"
        emitAll(
            db.collection("users").document(userId)
                .collection("projects").document(projectId)
                .collection("clips")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ViralClip::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.clipNumber }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSettings(userId: String): Flow<StudioSettings> = flow {
        val path = "users/$userId/settings/preferences"
        emitAll(
            db.collection("users").document(userId)
                .collection("settings").document("preferences")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StudioSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: StudioSettings(userId = userId)
                    } else {
                        StudioSettings(userId = userId)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProjectWithClips(
        project: VideoProject,
        clips: List<ViralClip>
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects"
        return try {
            val uid = requireUserId()
            val projectRef = db.collection("users").document(uid).collection("projects").document()
            val projectId = projectRef.id
            path = projectRef.path

            val avgScore = if (clips.isNotEmpty()) {
                clips.map { it.engagementScore }.average().toLong().coerceIn(0L, 100L)
            } else {
                0L
            }

            val finalProject = project.copy(
                userId = uid,
                status = "READY",
                clipCount = clips.size.toLong().coerceIn(0L, 30L),
                avgEngagementScore = avgScore
            )

            // Step 1: Create parent project first so parent-exists security rule passes cleanly
            projectRef.set(finalProject.toCreateMap()).await()

            // Step 2: Write all 20-30 clips atomically in a WriteBatch
            val batch = db.batch()
            clips.take(30).forEachIndexed { idx, clip ->
                val clipDocId = "clip_%02d".format(idx + 1)
                val clipRef = projectRef.collection("clips").document(clipDocId)
                val prepared = clip.copy(
                    userId = uid,
                    projectId = projectId,
                    clipNumber = (idx + 1).toLong()
                )
                batch.set(clipRef, prepared.toCreateMap())
            }
            batch.commit().await()

            Result.success(projectId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateClipEdit(clip: ViralClip): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/${clip.projectId}/clips/${clip.id}"
        return try {
            val uid = requireUserId()
            require(clip.projectId.isNotBlank() && clip.id.isNotBlank()) { "Clip and project IDs are required." }
            val clipRef = db.collection("users").document(uid)
                .collection("projects").document(clip.projectId)
                .collection("clips").document(clip.id)
            path = clipRef.path
            clipRef.update(clip.toEditUpdateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleClipSelection(projectId: String, clipId: String, selected: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/clips/$clipId"
        return try {
            val uid = requireUserId()
            val clipRef = db.collection("users").document(uid)
                .collection("projects").document(projectId)
                .collection("clips").document(clipId)
            path = clipRef.path
            clipRef.update(
                mapOf(
                    "selected" to selected,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setAllClipsSelected(projectId: String, clipIds: List<String>, selected: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/clips"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val clipsCol = db.collection("users").document(uid)
                .collection("projects").document(projectId)
                .collection("clips")
            clipIds.forEach { clipId ->
                batch.update(
                    clipsCol.document(clipId),
                    mapOf(
                        "selected" to selected,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateClipExportStatus(
        projectId: String,
        clipId: String,
        status: ClipExportStatus
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/clips/$clipId"
        return try {
            val uid = requireUserId()
            val clipRef = db.collection("users").document(uid)
                .collection("projects").document(projectId)
                .collection("clips").document(clipId)
            path = clipRef.path
            clipRef.update(
                mapOf(
                    "exportStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            val projectRef = db.collection("users").document(uid)
                .collection("projects").document(projectId)
            path = projectRef.path

            val clipsSnap = projectRef.collection("clips").get().await()
            val batch = db.batch()
            clipsSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(projectRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSettings(settings: StudioSettings): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/preferences"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("settings").document("preferences")
            path = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(settings.toUpdateMap()).await()
            } else {
                docRef.set(settings.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
