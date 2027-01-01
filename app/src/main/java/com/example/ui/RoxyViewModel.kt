package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.FirebaseGeminiAiService
import com.example.ai.RoxyAiService
import com.example.bridge.DesktopBridgeClient
import com.example.core.model.ActivityLogEntry
import com.example.core.model.AssistantSettings
import com.example.core.model.AvatarDensity
import com.example.core.model.BridgeConnectionState
import com.example.core.model.CapabilityPermission
import com.example.core.model.ConversationMessage
import com.example.core.model.PendingConfirmation
import com.example.core.model.RoxyModelOption
import com.example.core.model.ThemeAccent
import com.example.core.model.UiState
import com.example.core.model.VoiceState
import com.example.data.memory.RoxyFirestoreRepository
import com.example.ui.avatar.AvatarConfig
import com.example.ui.avatar.LipSyncFrame
import com.example.ui.components.NotificationSeverity
import com.example.ui.components.RoxyNotification
import com.example.voice.RoxyVoiceEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "RoxyViewModel"

class RoxyViewModel(
    appContext: Context,
    val userId: String,
    private val repository: RoxyFirestoreRepository = RoxyFirestoreRepository(appContext),
    private val aiService: RoxyAiService = FirebaseGeminiAiService(),
    private val bridgeClient: DesktopBridgeClient = DesktopBridgeClient(),
) : ViewModel() {

    private var activeGenerationJob: Job? = null

    private val voiceEngine = RoxyVoiceEngine(
        context = appContext,
        onFinalTranscript = { spokenText ->
            logEventIfEnabled("voice", "Voice input captured", "info", "Length: ${spokenText.length} chars")
            submitPrompt(spokenText)
        },
        onVoiceError = { errorMsg ->
            _bannerMessage.value = errorMsg
            logEventIfEnabled("voice", "Speech recognition notice", "warning", errorMsg)
        },
    )

    val voiceState: StateFlow<VoiceState> = voiceEngine.voiceState
    val partialTranscript: StateFlow<String> = voiceEngine.partialTranscript
    val audioLevel: StateFlow<Float> = voiceEngine.audioLevel
    val isSpeechAvailable: StateFlow<Boolean> = voiceEngine.isSpeechAvailable
    val isTtsReady: StateFlow<Boolean> = voiceEngine.isTtsReady

    val messagesState: StateFlow<UiState<List<ConversationMessage>>> = repository
        .observeMessages(userId)
        .map<List<ConversationMessage>, UiState<List<ConversationMessage>>> { UiState.Success(it) }
        .catch { error -> emitStreamError(error, "Failed to sync conversation history.") }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val settingsState: StateFlow<AssistantSettings> = repository
        .observeSettings(userId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.e(TAG, "Settings observer failed", error)
            emit(AssistantSettings(userId = userId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AssistantSettings(userId = userId),
        )

    val permissionsState: StateFlow<UiState<List<CapabilityPermission>>> = repository
        .observePermissions(userId)
        .map<List<CapabilityPermission>, UiState<List<CapabilityPermission>>> { UiState.Success(it) }
        .catch { error -> emitStreamError(error, "Failed to load permission registry.") }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val activityLogsState: StateFlow<UiState<List<ActivityLogEntry>>> = repository
        .observeActivityLogs(userId)
        .map<List<ActivityLogEntry>, UiState<List<ActivityLogEntry>>> { UiState.Success(it) }
        .catch { error -> emitStreamError(error, "Failed to load activity log.") }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _avatarConfig = MutableStateFlow(AvatarConfig())
    val avatarConfig: StateFlow<AvatarConfig> = _avatarConfig.asStateFlow()

    val lipSyncFrame: StateFlow<LipSyncFrame> = audioLevel
        .map { level ->
            val vState = voiceState.value
            val active = vState == VoiceState.LISTENING || vState == VoiceState.SPEAKING
            LipSyncFrame(
                amplitude = level,
                visemeHint = if (active && level > 0.35f) "aa" else "sil",
                isActive = active,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = LipSyncFrame(),
        )

    private val _notification = MutableStateFlow<RoxyNotification?>(null)
    val notification: StateFlow<RoxyNotification?> = _notification.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _bridgeState = MutableStateFlow<BridgeConnectionState>(BridgeConnectionState.Disconnected)
    val bridgeState: StateFlow<BridgeConnectionState> = _bridgeState.asStateFlow()

    // Session-only memory for optional desktop companion pairing token (never written to Firestore)
    private val _pairingToken = MutableStateFlow("")
    val pairingToken: StateFlow<String> = _pairingToken.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<PendingConfirmation?>(null)
    val pendingConfirmation: StateFlow<PendingConfirmation?> = _pendingConfirmation.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultSettings()
        }
        viewModelScope.launch {
            settingsState.collect { cfg ->
                voiceEngine.applyVoiceConfig(
                    languageTag = cfg.languageCode,
                    rate = cfg.speechRate.toFloat(),
                    pitch = cfg.speechPitch.toFloat(),
                )
                _avatarConfig.value = _avatarConfig.value.copy(
                    density = cfg.densityEnum,
                    glowIntensity = cfg.avatarGlowIntensity.toFloat(),
                )
            }
        }
        viewModelScope.launch {
            _bannerMessage.collect { msg ->
                if (!msg.isNullOrBlank()) {
                    _notification.value = RoxyNotification(
                        message = msg,
                        severity = if (voiceState.value == VoiceState.ERROR) {
                            NotificationSeverity.ERROR
                        } else {
                            NotificationSeverity.WARNING
                        },
                    )
                }
            }
        }
    }

    private suspend fun <T> kotlinx.coroutines.flow.FlowCollector<UiState<T>>.emitStreamError(
        error: Throwable,
        fallback: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        emit(UiState.Error(rootError.localizedMessage ?: fallback))
    }

    fun dismissBanner() {
        _bannerMessage.value = null
        _notification.value = null
    }

    fun notify(message: String, severity: NotificationSeverity = NotificationSeverity.INFO) {
        _notification.value = RoxyNotification(message = message, severity = severity)
    }

    fun updateAvatarConfig(transform: (AvatarConfig) -> AvatarConfig) {
        _avatarConfig.value = transform(_avatarConfig.value)
    }

    fun setCustomAvatarModel(name: String, format: String, uri: String) {
        _avatarConfig.value = _avatarConfig.value.copy(
            customModelName = name,
            customModelFormat = format,
            customModelUri = uri,
        )
        notify("Linked ${format.uppercase()} slot: $name", NotificationSeverity.SUCCESS)
        logEventIfEnabled("ai", "Custom 3D avatar model linked", "info", "File: $name ($format)")
    }

    fun clearCustomAvatarModel() {
        _avatarConfig.value = _avatarConfig.value.copy(
            customModelName = null,
            customModelFormat = null,
            customModelUri = null,
        )
        notify("Custom 3D model slot cleared", NotificationSeverity.INFO)
    }

    fun startNewConversation() {
        viewModelScope.launch {
            repository.addMessage(
                role = ConversationMessage.ROLE_SYSTEM,
                content = "New conversation",
                modelUsed = "system",
                sourceMode = ConversationMessage.SOURCE_CLOUD_GEMINI,
            ).onSuccess {
                notify("Started a new conversation thread", NotificationSeverity.SUCCESS)
            }.onFailure { err ->
                notify(err.localizedMessage ?: "Unable to start new conversation.", NotificationSeverity.ERROR)
            }
        }
    }

    fun dismissConfirmation() {
        _pendingConfirmation.value = null
    }

    fun requestConfirmation(confirmation: PendingConfirmation) {
        _pendingConfirmation.value = confirmation
    }

    fun updatePairingToken(token: String) {
        _pairingToken.value = token
    }

    fun toggleMicrophone() {
        when (voiceState.value) {
            VoiceState.LISTENING -> voiceEngine.stopListening()
            VoiceState.SPEAKING -> {
                voiceEngine.stopSpeaking()
                voiceEngine.startListening()
            }
            VoiceState.PROCESSING -> {
                cancelActiveGeneration()
                voiceEngine.setIdle()
            }
            VoiceState.IDLE, VoiceState.ERROR -> {
                _bannerMessage.value = null
                voiceEngine.startListening()
            }
        }
    }

    fun stopSpeaking() {
        voiceEngine.stopSpeaking()
    }

    fun speakMessage(text: String) {
        voiceEngine.speak(text)
    }

    fun reportMicPermissionDenied() {
        _bannerMessage.value = "Microphone permission denied. You can still type commands to ROXY AI or enable mic access in Android Settings."
        logEventIfEnabled(
            category = "permission",
            action = "Microphone permission denied",
            status = "blocked",
            details = "Android RECORD_AUDIO runtime permission not granted.",
        )
    }

    fun cancelActiveGeneration() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _isGenerating.value = false
        _streamingReply.value = ""
        voiceEngine.setIdle()
    }

    fun submitPrompt(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _isGenerating.value) return

        val settings = settingsState.value
        val existingHistory = (messagesState.value as? UiState.Success)?.data.orEmpty()
        val enabledCapabilities = (permissionsState.value as? UiState.Success)?.data
            ?.filter { it.enabled }
            ?.map { it.capabilityKey }
            ?.toSet()
            .orEmpty()

        val useDesktopBridge = settings.companionModeEnabled &&
            settings.desktopBaseUrl.isNotBlank() &&
            _bridgeState.value is BridgeConnectionState.Connected

        val sourceMode = if (useDesktopBridge) {
            ConversationMessage.SOURCE_DESKTOP_BRIDGE
        } else {
            ConversationMessage.SOURCE_CLOUD_GEMINI
        }

        _bannerMessage.value = null
        _isGenerating.value = true
        _streamingReply.value = ""
        voiceEngine.setProcessing()

        activeGenerationJob = viewModelScope.launch {
            try {
                // Persist user message first
                repository.addMessage(
                    role = ConversationMessage.ROLE_USER,
                    content = prompt,
                    modelUsed = "user",
                    sourceMode = sourceMode,
                )

                val replyText: String
                val modelUsed: String

                if (useDesktopBridge) {
                    val bridgeResult = bridgeClient.sendCompanionMessage(
                        baseUrl = settings.desktopBaseUrl,
                        pairingToken = _pairingToken.value,
                        message = prompt,
                        model = settings.selectedModel,
                        historyCount = existingHistory.size,
                        authorizedCapabilities = enabledCapabilities.toList(),
                    )
                    val response = bridgeResult.getOrElse { err ->
                        throw err
                    }
                    replyText = response.reply.trim()
                    modelUsed = response.modelUsed.ifBlank { "desktop-companion" }
                    _streamingReply.value = replyText
                } else {
                    val result = aiService.streamReply(
                        prompt = prompt,
                        history = existingHistory,
                        preferredModel = settings.modelEnum,
                        contextWindowTurns = settings.contextWindowTurns.toInt(),
                        enabledCapabilities = enabledCapabilities,
                        onPartialText = { accumulated ->
                            _streamingReply.value = accumulated
                        },
                    )
                    replyText = result.text.trim()
                    modelUsed = if (result.usedFallback) {
                        "${result.modelUsed} (fallback)"
                    } else {
                        result.modelUsed
                    }
                }

                if (replyText.isNotEmpty()) {
                    repository.addMessage(
                        role = ConversationMessage.ROLE_ASSISTANT,
                        content = replyText,
                        modelUsed = modelUsed,
                        sourceMode = sourceMode,
                    )
                    logEventIfEnabled(
                        category = if (useDesktopBridge) "bridge" else "ai",
                        action = if (useDesktopBridge) "Desktop companion reply" else "Gemini reply completed",
                        status = "success",
                        details = "Model: $modelUsed · Context turns: ${settings.contextWindowTurns}",
                    )
                    // Spoken responses are always enabled for ROXY AI.
                    voiceEngine.speak(replyText)
                } else {
                    voiceEngine.setErrorState()
                    _bannerMessage.value = "ROXY AI returned an empty response. Please try again."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out", e)
                voiceEngine.setErrorState()
                _bannerMessage.value = "Request timed out. Check your connection and try again."
                logEventIfEnabled("ai", "AI request timed out", "error", e.localizedMessage.orEmpty())
            } catch (e: CancellationException) {
                voiceEngine.setIdle()
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI inference failed", e)
                voiceEngine.setErrorState()
                val msg = e.localizedMessage ?: "Unable to reach ROXY AI service."
                _bannerMessage.value = msg
                logEventIfEnabled(
                    category = if (useDesktopBridge) "bridge" else "ai",
                    action = if (useDesktopBridge) "Desktop bridge error" else "Gemini inference error",
                    status = "error",
                    details = msg,
                )
            } finally {
                _isGenerating.value = false
                _streamingReply.value = ""
                activeGenerationJob = null
            }
        }
    }

    fun updateSettings(transform: (AssistantSettings) -> AssistantSettings) {
        val next = transform(settingsState.value).copy(autoSpeakResponses = true)
        viewModelScope.launch {
            val result = repository.updateSettings(next)
            result.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Unable to save settings."
            }
        }
    }

    fun setModel(model: RoxyModelOption) {
        updateSettings { it.copy(selectedModel = model.modelId) }
        logEventIfEnabled("ai", "Model preference changed", "info", "Selected: ${model.modelId}")
    }

    fun setThemeAccent(accent: ThemeAccent) {
        updateSettings { it.copy(themeAccent = accent.wireValue) }
    }

    fun setAvatarDensity(density: AvatarDensity) {
        updateSettings { it.copy(avatarDensity = density.wireValue) }
    }

    fun testDesktopBridgeConnection(urlOverride: String? = null) {
        val targetUrl = (urlOverride ?: settingsState.value.desktopBaseUrl).trim()
        if (targetUrl.isEmpty()) {
            _bridgeState.value = BridgeConnectionState.Error("Enter a companion backend URL (for example https://your-pc.local:8443).")
            return
        }
        _bridgeState.value = BridgeConnectionState.Connecting
        viewModelScope.launch {
            val state = bridgeClient.testConnection(
                baseUrl = targetUrl,
                pairingToken = _pairingToken.value,
            )
            _bridgeState.value = state
            when (state) {
                is BridgeConnectionState.Connected -> {
                    logEventIfEnabled(
                        category = "bridge",
                        action = "Companion backend connected",
                        status = "success",
                        details = "${state.serverName} v${state.version} (${state.latencyMs}ms)",
                    )
                }
                is BridgeConnectionState.Error -> {
                    logEventIfEnabled(
                        category = "bridge",
                        action = "Companion backend unreachable",
                        status = "warning",
                        details = state.message,
                    )
                }
                else -> Unit
            }
        }
    }

    fun disconnectDesktopBridge() {
        bridgeClient.disconnectEventSocket()
        _bridgeState.value = BridgeConnectionState.Disconnected
        updateSettings { it.copy(companionModeEnabled = false) }
        logEventIfEnabled("bridge", "Companion bridge disconnected", "info", "Switched back to Cloud Gemini")
    }

    fun requestToggleCapabilityPermission(
        capabilityKey: String,
        title: String,
        currentlyEnabled: Boolean,
        requiresConfirmation: Boolean,
    ) {
        val targetEnabled = !currentlyEnabled
        if (targetEnabled) {
            requestConfirmation(
                PendingConfirmation(
                    title = "Enable $title?",
                    message = "This authorizes the $title policy gate in your profile. Stage 1 Android does not run local OS commands; this flag prepares authorization for a paired desktop companion backend.",
                    confirmLabel = "Authorize Gate",
                    isDestructive = false,
                    onConfirm = {
                        commitPermissionChange(capabilityKey, enabled = true, requiresConfirmation = requiresConfirmation, title = title)
                    },
                ),
            )
        } else {
            commitPermissionChange(capabilityKey, enabled = false, requiresConfirmation = requiresConfirmation, title = title)
        }
    }

    fun setCapabilityConfirmationRequired(
        capabilityKey: String,
        currentlyEnabled: Boolean,
        requiresConfirmation: Boolean,
    ) {
        viewModelScope.launch {
            val result = repository.setPermission(capabilityKey, currentlyEnabled, requiresConfirmation)
            result.onSuccess {
                logEventIfEnabled(
                    category = "security",
                    action = "Confirmation policy updated",
                    status = "info",
                    details = "$capabilityKey requiresConfirmation=$requiresConfirmation",
                )
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to update confirmation policy."
            }
        }
    }

    private fun commitPermissionChange(
        capabilityKey: String,
        enabled: Boolean,
        requiresConfirmation: Boolean,
        title: String,
    ) {
        viewModelScope.launch {
            val result = repository.setPermission(capabilityKey, enabled, requiresConfirmation)
            result.onSuccess {
                logEventIfEnabled(
                    category = "permission",
                    action = if (enabled) "$title authorized" else "$title locked",
                    status = if (enabled) "warning" else "info",
                    details = "Capability key: $capabilityKey · Confirmation required: $requiresConfirmation",
                )
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Unable to update permission."
            }
        }
    }

    fun requestClearConversationHistory() {
        requestConfirmation(
            PendingConfirmation(
                title = "Clear Conversation History?",
                message = "All synced messages in your cloud history will be permanently deleted. This cannot be undone.",
                confirmLabel = "Delete History",
                isDestructive = true,
                onConfirm = {
                    viewModelScope.launch {
                        repository.clearMessages()
                            .onSuccess {
                                logEventIfEnabled("security", "Conversation history cleared", "warning", "User confirmed deletion")
                            }
                            .onFailure { err ->
                                _bannerMessage.value = err.localizedMessage ?: "Unable to clear history."
                            }
                    }
                },
            ),
        )
    }

    fun requestClearActivityLogs() {
        requestConfirmation(
            PendingConfirmation(
                title = "Clear Activity Log?",
                message = "All recorded audit log entries for this account will be permanently deleted.",
                confirmLabel = "Clear Logs",
                isDestructive = true,
                onConfirm = {
                    viewModelScope.launch {
                        repository.clearActivityLogs()
                            .onFailure { err ->
                                _bannerMessage.value = err.localizedMessage ?: "Unable to clear activity logs."
                            }
                    }
                },
            ),
        )
    }

    private fun logEventIfEnabled(
        category: String,
        action: String,
        status: String,
        details: String,
    ) {
        if (!settingsState.value.activityLoggingEnabled) return
        viewModelScope.launch {
            repository.logActivity(category, action, status, details)
        }
    }

    override fun onCleared() {
        activeGenerationJob?.cancel()
        bridgeClient.disconnectEventSocket()
        voiceEngine.release()
        super.onCleared()
    }
}
