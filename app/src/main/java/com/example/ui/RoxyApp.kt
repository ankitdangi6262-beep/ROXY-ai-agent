package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.performSignOut
import com.example.core.model.UiState
import com.example.ui.components.ChatPanel
import com.example.ui.components.ConfirmationGateDialog
import com.example.ui.components.MainLayout
import com.example.ui.components.RoxyNavSection
import com.example.ui.components.SettingsPanel
import com.example.ui.screens.ConnectedDevicesScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.ResearchScreen
import com.example.ui.screens.SecurityScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.RoxyTheme

@Composable
fun RoxyApp(
    currentUserId: String,
    userEmail: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: RoxyViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                RoxyViewModel(
                    appContext = context.applicationContext,
                    userId = currentUserId,
                )
            }
        },
    )

    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val avatarConfig by viewModel.avatarConfig.collectAsStateWithLifecycle()
    val lipSyncFrame by viewModel.lipSyncFrame.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val permissionsState by viewModel.permissionsState.collectAsStateWithLifecycle()
    val activityLogsState by viewModel.activityLogsState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val bridgeState by viewModel.bridgeState.collectAsStateWithLifecycle()
    val pairingToken by viewModel.pairingToken.collectAsStateWithLifecycle()
    val notification by viewModel.notification.collectAsStateWithLifecycle()
    val pendingConfirmation by viewModel.pendingConfirmation.collectAsStateWithLifecycle()
    val isSpeechAvailable by viewModel.isSpeechAvailable.collectAsStateWithLifecycle()
    val isTtsReady by viewModel.isTtsReady.collectAsStateWithLifecycle()

    var selectedSection by remember { mutableStateOf(RoxyNavSection.HOME) }

    BackHandler(enabled = selectedSection != RoxyNavSection.HOME) {
        selectedSection = RoxyNavSection.HOME
    }

    val latestAssistantMessage = (messagesState as? UiState.Success)?.data
        ?.lastOrNull { it.role == "assistant" }

    RoxyTheme(accent = settings.accentEnum) {
        pendingConfirmation?.let { confirm ->
            ConfirmationGateDialog(
                confirmation = confirm,
                onDismiss = viewModel::dismissConfirmation,
            )
        }

        MainLayout(
            selectedSection = selectedSection,
            voiceState = voiceState,
            bridgeState = bridgeState,
            companionModeEnabled = settings.companionModeEnabled,
            notification = notification,
            onDismissNotification = viewModel::dismissBanner,
            onSelectSection = { selectedSection = it },
        ) { isCompact ->
            when (selectedSection) {
                RoxyNavSection.HOME -> HubScreen(
                    avatarConfig = avatarConfig,
                    voiceState = voiceState,
                    lipSync = lipSyncFrame,
                    partialTranscript = partialTranscript,
                    streamingReply = streamingReply,
                    isGenerating = isGenerating,
                    latestAssistantMessage = latestAssistantMessage,
                    isSpeechAvailable = isSpeechAvailable,
                    isCompactLayout = isCompact,
                    onToggleMic = viewModel::toggleMicrophone,
                    onMicPermissionDenied = viewModel::reportMicPermissionDenied,
                    onStopSpeaking = viewModel::stopSpeaking,
                    onSubmitPrompt = viewModel::submitPrompt,
                    onOpenConversations = { selectedSection = RoxyNavSection.CONVERSATIONS },
                    onSpeakLatest = viewModel::speakMessage,
                )

                RoxyNavSection.CONVERSATIONS -> ChatPanel(
                    messagesState = messagesState,
                    streamingReply = streamingReply,
                    isGenerating = isGenerating,
                    onSendPrompt = viewModel::submitPrompt,
                    onSpeakMessage = viewModel::speakMessage,
                    onNewConversation = viewModel::startNewConversation,
                    onRequestClearHistory = viewModel::requestClearConversationHistory,
                )

                RoxyNavSection.RESEARCH -> ResearchScreen()

                RoxyNavSection.TASKS -> TasksScreen()

                RoxyNavSection.MEMORY -> MemoryScreen(
                    settings = settings,
                    messagesState = messagesState,
                    activityLogsState = activityLogsState,
                    onRequestClearHistory = viewModel::requestClearConversationHistory,
                )

                RoxyNavSection.CONNECTED_DEVICES -> ConnectedDevicesScreen(
                    settings = settings,
                    bridgeState = bridgeState,
                    pairingToken = pairingToken,
                    onPairingTokenChange = viewModel::updatePairingToken,
                    onUpdateSettings = viewModel::updateSettings,
                    onTestBridge = viewModel::testDesktopBridgeConnection,
                    onDisconnectBridge = viewModel::disconnectDesktopBridge,
                )

                RoxyNavSection.ACTIVITY_HISTORY -> SecurityScreen(
                    permissionsState = permissionsState,
                    activityLogsState = activityLogsState,
                    onRequestTogglePermission = viewModel::requestToggleCapabilityPermission,
                    onSetRequiresConfirmation = viewModel::setCapabilityConfirmationRequired,
                    onRequestClearLogs = viewModel::requestClearActivityLogs,
                )

                RoxyNavSection.SETTINGS -> SettingsPanel(
                    settings = settings,
                    avatarConfig = avatarConfig,
                    permissionsState = permissionsState,
                    userEmail = userEmail,
                    isTtsReady = isTtsReady,
                    isSpeechAvailable = isSpeechAvailable,
                    onSelectModel = viewModel::setModel,
                    onUpdateSettings = viewModel::updateSettings,
                    onUpdateAvatarConfig = viewModel::updateAvatarConfig,
                    onSelectAccent = viewModel::setThemeAccent,
                    onSelectDensity = viewModel::setAvatarDensity,
                    onCustomModelSelected = viewModel::setCustomAvatarModel,
                    onClearCustomModel = viewModel::clearCustomAvatarModel,
                    onRequestTogglePermission = viewModel::requestToggleCapabilityPermission,
                    onSetRequiresConfirmation = viewModel::setCapabilityConfirmationRequired,
                    onRequestClearHistory = viewModel::requestClearConversationHistory,
                    onRequestClearLogs = viewModel::requestClearActivityLogs,
                    onSignOut = {
                        performSignOut(
                            credentialManager = credentialManager,
                            scope = scope,
                        )
                    },
                )
            }
        }
    }
}
