package com.example.core.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeAccent(val wireValue: String, val displayLabel: String) {
    CYAN("cyan", "Cyan Pulse"),
    VIOLET("violet", "Nebula Violet"),
    BLUE("blue", "Arctic Blue");

    companion object {
        fun fromWire(value: String?): ThemeAccent =
            entries.firstOrNull { it.wireValue == value } ?: CYAN
    }
}

enum class AvatarDensity(val wireValue: String, val displayLabel: String) {
    MINIMAL("minimal", "Minimal"),
    BALANCED("balanced", "Balanced"),
    DENSE("dense", "Dense HUD");

    companion object {
        fun fromWire(value: String?): AvatarDensity =
            entries.firstOrNull { it.wireValue == value } ?: BALANCED
    }
}

enum class RoxyModelOption(val modelId: String, val label: String, val subtitle: String) {
    HYDROGEN(
        modelId = "gemini-4-hydrogen",
        label = "Gemini 4 Hydrogen",
        subtitle = "Primary balanced intelligence with fast low-thinking mode",
    ),
    FLASH_LITE(
        modelId = "gemini-3.5-flash-lite",
        label = "Gemini 3.5 Flash-Lite",
        subtitle = "Ultra-fast low-latency mode for quick commands",
    );

    companion object {
        fun fromId(value: String?): RoxyModelOption =
            entries.firstOrNull { it.modelId == value } ?: HYDROGEN
    }
}

enum class VoiceState(val label: String) {
    IDLE("IDLE"),
    LISTENING("LISTENING"),
    PROCESSING("PROCESSING"),
    SPEAKING("SPEAKING"),
    ERROR("ERROR"),
}

sealed interface BridgeConnectionState {
    data object Disconnected : BridgeConnectionState
    data object Connecting : BridgeConnectionState
    data class Connected(val latencyMs: Long, val serverName: String, val version: String) : BridgeConnectionState
    data class Error(val message: String) : BridgeConnectionState
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class ConversationMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val content: String = "",
    val modelUsed: String = "",
    val sourceMode: String = SOURCE_CLOUD_GEMINI,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    companion object {
        const val ROLE_USER = "user"
        const val ROLE_ASSISTANT = "assistant"
        const val ROLE_SYSTEM = "system"
        const val SOURCE_CLOUD_GEMINI = "cloud_gemini"
        const val SOURCE_DESKTOP_BRIDGE = "desktop_bridge"
    }
}

@Keep
@IgnoreExtraProperties
data class AssistantSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val selectedModel: String = RoxyModelOption.HYDROGEN.modelId,
    val companionModeEnabled: Boolean = false,
    val desktopBaseUrl: String = "",
    val autoSpeakResponses: Boolean = true,
    val speechRate: Double = 1.0,
    val speechPitch: Double = 1.0,
    val avatarDensity: String = AvatarDensity.BALANCED.wireValue,
    val avatarGlowIntensity: Double = 0.8,
    val themeAccent: String = ThemeAccent.CYAN.wireValue,
    val contextWindowTurns: Long = 12L,
    val activityLoggingEnabled: Boolean = true,
    val languageCode: String = "en-US",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val accentEnum: ThemeAccent get() = ThemeAccent.fromWire(themeAccent)
    val densityEnum: AvatarDensity get() = AvatarDensity.fromWire(avatarDensity)
    val modelEnum: RoxyModelOption get() = RoxyModelOption.fromId(selectedModel)
}

@Keep
@IgnoreExtraProperties
data class CapabilityPermission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val capabilityKey: String = "",
    val enabled: Boolean = false,
    val requiresConfirmation: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ActivityLogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "ai",
    val action: String = "",
    val status: String = "info",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class CapabilityDescriptor(
    val key: String,
    val title: String,
    val description: String,
    val riskLevel: String,
    val stageNote: String,
)

object CapabilityCatalog {
    val all: List<CapabilityDescriptor> = listOf(
        CapabilityDescriptor(
            key = "online_research",
            title = "Online Research",
            description = "Allow future research modules to query web sources and summarize findings.",
            riskLevel = "Medium",
            stageNote = "Policy gate ready · Stage 2 module",
        ),
        CapabilityDescriptor(
            key = "file_access",
            title = "File Access",
            description = "Authorize scoped desktop folder reading when paired with a companion backend.",
            riskLevel = "High",
            stageNote = "Locked by default · Requires desktop bridge",
        ),
        CapabilityDescriptor(
            key = "app_control",
            title = "App Launching",
            description = "Permit companion server requests to open allowlisted desktop applications.",
            riskLevel = "High",
            stageNote = "Locked by default · Requires explicit approval",
        ),
        CapabilityDescriptor(
            key = "device_control",
            title = "Connected Devices",
            description = "Permit authorized smart-home and peripheral commands across paired devices.",
            riskLevel = "Critical",
            stageNote = "Locked by default · Stage 3 IoT adapter",
        ),
        CapabilityDescriptor(
            key = "autonomous_tasks",
            title = "Autonomous Multi-Step",
            description = "Allow chained workflows that pause for confirmation before irreversible steps.",
            riskLevel = "Critical",
            stageNote = "Locked by default · Always requires confirmation",
        ),
    )
}

data class PendingConfirmation(
    val title: String,
    val message: String,
    val confirmLabel: String,
    val isDestructive: Boolean = false,
    val onConfirm: () -> Unit,
)

data class LanguageOption(val code: String, val label: String)

object LanguageCatalog {
    val supported = listOf(
        LanguageOption("en-US", "English (US)"),
        LanguageOption("en-GB", "English (UK)"),
        LanguageOption("en-IN", "English (India)"),
        LanguageOption("hi-IN", "Hindi (India)"),
        LanguageOption("es-ES", "Spanish"),
        LanguageOption("fr-FR", "French"),
        LanguageOption("de-DE", "German"),
        LanguageOption("ja-JP", "Japanese"),
    )
}
