package com.example.data.memory

import android.content.Context
import com.example.R
import com.example.core.model.ActivityLogEntry
import com.example.core.model.AssistantSettings
import com.example.core.model.AvatarDensity
import com.example.core.model.CapabilityPermission
import com.example.core.model.ConversationMessage
import com.example.core.model.RoxyModelOption
import com.example.core.model.ThemeAccent
import com.example.core.security.OperationType
import com.example.core.security.handleFirestoreError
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

private const val SETTINGS_DOC_ID = "preferences"
private const val MAX_MESSAGE_LENGTH = 16000
private const val MAX_MODEL_USED_LENGTH = 100
private const val MAX_ACTION_LENGTH = 160
private const val MAX_DETAILS_LENGTH = 1000
private const val MAX_URL_LENGTH = 300

private val VALID_ROLES = setOf("user", "assistant", "system")
private val VALID_SOURCES = setOf("cloud_gemini", "desktop_bridge")
private val VALID_MODELS = setOf("gemini-4-hydrogen", "gemini-3.5-flash-lite")
private val VALID_DENSITIES = setOf("minimal", "balanced", "dense")
private val VALID_ACCENTS = setOf("cyan", "violet", "blue")
private val VALID_CAPABILITIES = setOf(
    "file_access",
    "app_control",
    "device_control",
    "online_research",
    "autonomous_tasks",
)
private val VALID_LOG_CATEGORIES = setOf("ai", "voice", "bridge", "permission", "security")
private val VALID_LOG_STATUSES = setOf("info", "success", "warning", "blocked", "error")

class RoxyFirestoreRepository(
    private val db: FirebaseFirestore,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun messagesCollection(uid: String) =
        db.collection("users").document(uid).collection("messages")

    private fun settingsDocument(uid: String) =
        db.collection("users").document(uid).collection("settings").document(SETTINGS_DOC_ID)

    private fun permissionsCollection(uid: String) =
        db.collection("users").document(uid).collection("permissions")

    private fun activityLogsCollection(uid: String) =
        db.collection("users").document(uid).collection("activity_logs")

    private fun handleStreamError(error: Throwable, operation: OperationType, path: String, uid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) {
            throw error
        }
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, operation, path)
        }
        throw error
    }

    fun observeMessages(uid: String): Flow<List<ConversationMessage>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/messages"
        emitAll(
            messagesCollection(uid)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ConversationMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) },
        )
    }

    fun observeSettings(uid: String): Flow<AssistantSettings> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/settings/$SETTINGS_DOC_ID"
        emitAll(
            settingsDocument(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            AssistantSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        ) ?: AssistantSettings(userId = uid)
                    } else {
                        AssistantSettings(userId = uid)
                    }
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, uid) },
        )
    }

    fun observePermissions(uid: String): Flow<List<CapabilityPermission>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/permissions"
        emitAll(
            permissionsCollection(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CapabilityPermission::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) },
        )
    }

    fun observeActivityLogs(uid: String): Flow<List<ActivityLogEntry>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/activity_logs"
        emitAll(
            activityLogsCollection(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(120)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ActivityLogEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) },
        )
    }

    suspend fun addMessage(
        role: String,
        content: String,
        modelUsed: String,
        sourceMode: String,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
        return try {
            val uid = requireUserId()
            val trimmed = content.trim()
            require(trimmed.isNotEmpty()) { "Message content cannot be blank" }
            val safeRole = role.takeIf { it in VALID_ROLES } ?: ConversationMessage.ROLE_USER
            val safeSource = sourceMode.takeIf { it in VALID_SOURCES } ?: ConversationMessage.SOURCE_CLOUD_GEMINI
            val safeContent = trimmed.take(MAX_MESSAGE_LENGTH)
            val safeModel = modelUsed.take(MAX_MODEL_USED_LENGTH)

            val docRef = messagesCollection(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "role" to safeRole,
                "content" to safeContent,
                "modelUsed" to safeModel,
                "sourceMode" to safeSource,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearMessages(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
        return try {
            val uid = requireUserId()
            path = "users/$uid/messages"
            val snapshot = messagesCollection(uid).get().await()
            if (snapshot.isEmpty) return Result.success(Unit)
            snapshot.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureDefaultSettings(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/$SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            val ref = settingsDocument(uid)
            docPath = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "selectedModel" to RoxyModelOption.HYDROGEN.modelId,
                    "companionModeEnabled" to false,
                    "desktopBaseUrl" to "",
                    "autoSpeakResponses" to true,
                    "speechRate" to 1.0,
                    "speechPitch" to 1.0,
                    "avatarDensity" to AvatarDensity.BALANCED.wireValue,
                    "avatarGlowIntensity" to 0.8,
                    "themeAccent" to ThemeAccent.CYAN.wireValue,
                    "contextWindowTurns" to 12L,
                    "activityLoggingEnabled" to true,
                    "languageCode" to "en-US",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(updated: AssistantSettings): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/$SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            val ref = settingsDocument(uid)
            docPath = ref.path

            val safeModel = updated.selectedModel.takeIf { it in VALID_MODELS } ?: RoxyModelOption.HYDROGEN.modelId
            val safeDensity = updated.avatarDensity.takeIf { it in VALID_DENSITIES } ?: AvatarDensity.BALANCED.wireValue
            val safeAccent = updated.themeAccent.takeIf { it in VALID_ACCENTS } ?: ThemeAccent.CYAN.wireValue
            val safeUrl = updated.desktopBaseUrl.trim().take(MAX_URL_LENGTH)
            val safeRate = updated.speechRate.coerceIn(0.5, 2.0)
            val safePitch = updated.speechPitch.coerceIn(0.5, 2.0)
            val safeGlow = updated.avatarGlowIntensity.coerceIn(0.2, 1.0)
            val safeTurns = updated.contextWindowTurns.coerceIn(2L, 30L)
            val safeLang = updated.languageCode.trim().take(16).ifBlank { "en-US" }

            val snapshot = ref.get().await()
            if (!snapshot.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "selectedModel" to safeModel,
                    "companionModeEnabled" to updated.companionModeEnabled,
                    "desktopBaseUrl" to safeUrl,
                    "autoSpeakResponses" to updated.autoSpeakResponses,
                    "speechRate" to safeRate,
                    "speechPitch" to safePitch,
                    "avatarDensity" to safeDensity,
                    "avatarGlowIntensity" to safeGlow,
                    "themeAccent" to safeAccent,
                    "contextWindowTurns" to safeTurns,
                    "activityLoggingEnabled" to updated.activityLoggingEnabled,
                    "languageCode" to safeLang,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(createPayload).await()
            } else {
                // Partial update preserving immutable userId and createdAt
                val updatePayload = mapOf(
                    "selectedModel" to safeModel,
                    "companionModeEnabled" to updated.companionModeEnabled,
                    "desktopBaseUrl" to safeUrl,
                    "autoSpeakResponses" to updated.autoSpeakResponses,
                    "speechRate" to safeRate,
                    "speechPitch" to safePitch,
                    "avatarDensity" to safeDensity,
                    "avatarGlowIntensity" to safeGlow,
                    "themeAccent" to safeAccent,
                    "contextWindowTurns" to safeTurns,
                    "activityLoggingEnabled" to updated.activityLoggingEnabled,
                    "languageCode" to safeLang,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setPermission(
        capabilityKey: String,
        enabled: Boolean,
        requiresConfirmation: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/permissions/$capabilityKey"
        return try {
            val uid = requireUserId()
            require(capabilityKey in VALID_CAPABILITIES) { "Unsupported capability key: $capabilityKey" }
            val ref = permissionsCollection(uid).document(capabilityKey)
            docPath = ref.path
            val snapshot = ref.get().await()
            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "capabilityKey" to capabilityKey,
                    "enabled" to enabled,
                    "requiresConfirmation" to requiresConfirmation,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            } else {
                ref.update(
                    mapOf(
                        "enabled" to enabled,
                        "requiresConfirmation" to requiresConfirmation,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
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

    suspend fun logActivity(
        category: String,
        action: String,
        status: String,
        details: String = "",
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/activity_logs"
        return try {
            val uid = requireUserId()
            val safeCategory = category.takeIf { it in VALID_LOG_CATEGORIES } ?: "ai"
            val safeStatus = status.takeIf { it in VALID_LOG_STATUSES } ?: "info"
            val safeAction = action.trim().take(MAX_ACTION_LENGTH).ifEmpty { "Assistant event" }
            val safeDetails = details.trim().take(MAX_DETAILS_LENGTH)

            val docRef = activityLogsCollection(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "category" to safeCategory,
                "action" to safeAction,
                "status" to safeStatus,
                "details" to safeDetails,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearActivityLogs(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/activity_logs"
        return try {
            val uid = requireUserId()
            path = "users/$uid/activity_logs"
            val snapshot = activityLogsCollection(uid).get().await()
            if (snapshot.isEmpty) return Result.success(Unit)
            snapshot.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
