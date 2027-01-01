package com.example.ui.avatar

import com.example.core.model.AvatarDensity
import com.example.core.model.VoiceState

enum class AvatarRenderMode(val label: String, val subtitle: String) {
    ROXY_PREVIEW(
        label = "Roxy Reference Stage",
        subtitle = "Animated holographic preview synced to AI states",
    ),
    HOLOGRAPHIC_CORE(
        label = "3D Orbital Core",
        subtitle = "Minimal gyroscope energy orb · GLB/GLTF ready",
    ),
}

enum class AvatarExpression(val label: String, val startMs: Int, val endMs: Int) {
    NEUTRAL("Calm", 0, 4400),
    LISTENING("Attentive", 0, 4400),
    THINKING("Analyzing", 5000, 11400),
    SPEAKING("Expressive", 12000, 17000),
    HAPPY("Joyful", 26000, 30500),
    ERROR("Alert", 18200, 23800),
    SLEEPY("Rest", 32000, 36500);

    companion object {
        fun fromVoiceState(state: VoiceState): AvatarExpression = when (state) {
            VoiceState.IDLE -> NEUTRAL
            VoiceState.LISTENING -> LISTENING
            VoiceState.PROCESSING -> THINKING
            VoiceState.SPEAKING -> SPEAKING
            VoiceState.ERROR -> ERROR
        }
    }
}

/**
 * Facial animation & lip-sync frame contract designed for future GLB/GLTF blendshape
 * (ARKit / VRM / Viseme) drivers.
 */
data class LipSyncFrame(
    val amplitude: Float = 0f,
    val visemeHint: String = "sil",
    val isActive: Boolean = false,
)

/**
 * Runtime avatar stage configuration. Kept in client state so users can adjust
 * camera distance, lighting, and custom GLB/GLTF model slot without altering Firestore rules.
 */
data class AvatarConfig(
    val renderMode: AvatarRenderMode = AvatarRenderMode.ROXY_PREVIEW,
    val customModelName: String? = null,
    val customModelFormat: String? = null,
    val customModelUri: String? = null,
    val cameraZoom: Float = 1.04f,
    val cameraElevation: Float = 0f,
    val ambientLight: Float = 0.72f,
    val keyLight: Float = 0.85f,
    val lipSyncEnabled: Boolean = true,
    val facialAnimationsEnabled: Boolean = true,
    val idleBreathingEnabled: Boolean = true,
    val density: AvatarDensity = AvatarDensity.BALANCED,
    val glowIntensity: Float = 0.85f,
)
