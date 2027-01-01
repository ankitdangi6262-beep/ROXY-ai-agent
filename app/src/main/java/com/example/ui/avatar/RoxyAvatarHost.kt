package com.example.ui.avatar

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.core.model.AvatarDensity
import com.example.core.model.VoiceState
import com.example.ui.theme.LocalRoxyAccents
import com.example.ui.theme.StatusError
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 3D-ready swappable avatar contract.
 * Replace the default [HolographicOrbRenderer] with a future Filament / SceneView / WebGL
 * 3D character renderer without rebuilding the HUD, voice pipeline, or navigation.
 */
interface RoxyAvatarRenderer {
    @Composable
    fun Render(
        voiceState: VoiceState,
        audioLevel: Float,
        density: AvatarDensity,
        glowIntensity: Float,
        modifier: Modifier,
    )
}

@Composable
fun RoxyAvatarHost(
    voiceState: VoiceState,
    audioLevel: Float,
    density: AvatarDensity,
    glowIntensity: Float,
    modifier: Modifier = Modifier,
    renderer: RoxyAvatarRenderer = HolographicOrbRenderer,
) {
    Box(
        modifier = modifier.semantics {
            contentDescription = "ROXY AI interactive avatar core, status ${voiceState.label}"
        },
        contentAlignment = Alignment.Center,
    ) {
        renderer.Render(
            voiceState = voiceState,
            audioLevel = audioLevel,
            density = density,
            glowIntensity = glowIntensity,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

object HolographicOrbRenderer : RoxyAvatarRenderer {
    @Composable
    override fun Render(
        voiceState: VoiceState,
        audioLevel: Float,
        density: AvatarDensity,
        glowIntensity: Float,
        modifier: Modifier,
    ) {
        val accents = LocalRoxyAccents.current
        val infiniteTransition = rememberInfiniteTransition(label = "roxy_orb_motion")

        val slowAngle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (voiceState) {
                        VoiceState.PROCESSING -> 4200
                        VoiceState.SPEAKING -> 7000
                        VoiceState.LISTENING -> 9000
                        else -> 18000
                    },
                    easing = LinearEasing,
                ),
            ),
            label = "slow_angle",
        )

        val counterAngle by infiniteTransition.animateFloat(
            initialValue = 360f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (voiceState) {
                        VoiceState.PROCESSING -> 3100
                        VoiceState.SPEAKING -> 5500
                        else -> 14000
                    },
                    easing = LinearEasing,
                ),
            ),
            label = "counter_angle",
        )

        val breathe by infiniteTransition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (voiceState) {
                        VoiceState.LISTENING -> 900
                        VoiceState.PROCESSING -> 650
                        VoiceState.SPEAKING -> 800
                        else -> 2800
                    },
                    easing = FastOutSlowInEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "breathe",
        )

        val smoothLevel by animateFloatAsState(
            targetValue = audioLevel.coerceIn(0f, 1f),
            animationSpec = spring(dampingRatio = 0.65f, stiffness = 240f),
            label = "smooth_audio_level",
        )

        val glowAlpha = glowIntensity.coerceIn(0.2f, 1.0f)

        val corePrimary: Color = when (voiceState) {
            VoiceState.ERROR -> StatusError
            VoiceState.PROCESSING -> accents.tertiary
            VoiceState.SPEAKING -> accents.secondary
            VoiceState.LISTENING -> accents.primary
            VoiceState.IDLE -> accents.primary
        }

        val coreSecondary: Color = when (voiceState) {
            VoiceState.ERROR -> StatusError.copy(alpha = 0.7f)
            VoiceState.PROCESSING -> accents.primary
            VoiceState.SPEAKING -> accents.tertiary
            VoiceState.LISTENING -> accents.secondary
            VoiceState.IDLE -> accents.secondary
        }

        Canvas(modifier = modifier) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = minDim * 0.23f
            val levelBoost = smoothLevel * minDim * 0.045f
            val coreRadius = baseRadius * breathe + levelBoost

            // 1. Deep ambient volumetric halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        corePrimary.copy(alpha = 0.34f * glowAlpha),
                        coreSecondary.copy(alpha = 0.16f * glowAlpha),
                        accents.tertiary.copy(alpha = 0.06f * glowAlpha),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = minDim * 0.50f,
                ),
                radius = minDim * 0.50f,
                center = center,
            )

            // 2. Outer HUD reticle ring & degree ticks (scaled by AvatarDensity)
            val outerRingRadius = minDim * 0.44f
            drawCircle(
                color = corePrimary.copy(alpha = 0.14f),
                radius = outerRingRadius,
                center = center,
                style = Stroke(width = 1.5f),
            )

            if (density != AvatarDensity.MINIMAL) {
                val tickCount = if (density == AvatarDensity.DENSE) 48 else 24
                rotate(degrees = slowAngle * 0.25f, pivot = center) {
                    for (i in 0 until tickCount) {
                        val rad = (i * (360f / tickCount)) * (PI / 180.0)
                        val isMajor = i % (if (density == AvatarDensity.DENSE) 6 else 4) == 0
                        val innerTick = outerRingRadius - if (isMajor) 14f else 6f
                        val outerTick = outerRingRadius + if (isMajor) 4f else 0f
                        drawLine(
                            color = corePrimary.copy(alpha = if (isMajor) 0.42f else 0.18f),
                            start = Offset(
                                x = center.x + (innerTick * cos(rad)).toFloat(),
                                y = center.y + (innerTick * sin(rad)).toFloat(),
                            ),
                            end = Offset(
                                x = center.x + (outerTick * cos(rad)).toFloat(),
                                y = center.y + (outerTick * sin(rad)).toFloat(),
                            ),
                            strokeWidth = if (isMajor) 2.5f else 1.2f,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }

            // 3. Rotating segmented orbital arcs
            val midArcRadius = minDim * 0.36f + levelBoost * 0.6f
            rotate(degrees = slowAngle, pivot = center) {
                val arcSize = Size(midArcRadius * 2f, midArcRadius * 2f)
                val topLeft = Offset(center.x - midArcRadius, center.y - midArcRadius)
                drawArc(
                    color = corePrimary.copy(alpha = 0.72f * glowAlpha),
                    startAngle = 0f,
                    sweepAngle = 86f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 4f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = accents.tertiary.copy(alpha = 0.60f * glowAlpha),
                    startAngle = 140f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = coreSecondary.copy(alpha = 0.48f * glowAlpha),
                    startAngle = 258f,
                    sweepAngle = 58f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 3f, cap = StrokeCap.Round),
                )
            }

            // 4. Counter-rotating inner orbital ellipse / gyroscope ring
            val innerArcRadius = minDim * 0.30f + levelBoost * 0.4f
            rotate(degrees = counterAngle, pivot = center) {
                val innerSize = Size(innerArcRadius * 2f, innerArcRadius * 2f)
                val innerTopLeft = Offset(center.x - innerArcRadius, center.y - innerArcRadius)
                drawArc(
                    color = coreSecondary.copy(alpha = 0.65f * glowAlpha),
                    startAngle = 30f,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerSize,
                    style = Stroke(width = 2.8f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = corePrimary.copy(alpha = 0.45f * glowAlpha),
                    startAngle = 210f,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerSize,
                    style = Stroke(width = 2.2f, cap = StrokeCap.Round),
                )
            }

            // 5. Dense mode orbital telemetry nodes
            if (density == AvatarDensity.DENSE) {
                for (i in 0 until 6) {
                    val deg = slowAngle * 1.4f + i * 60f
                    val rad = deg * (PI / 180.0)
                    val nodeRadius = midArcRadius
                    val nodeCenter = Offset(
                        x = center.x + (nodeRadius * cos(rad)).toFloat(),
                        y = center.y + (nodeRadius * sin(rad)).toFloat(),
                    )
                    drawCircle(
                        color = if (i % 2 == 0) corePrimary else accents.tertiary,
                        radius = if (voiceState == VoiceState.PROCESSING) 5f else 3.5f,
                        center = nodeCenter,
                    )
                }
            }

            // 6. Reactive audio pulse wave ring when listening or speaking
            if (voiceState == VoiceState.LISTENING || voiceState == VoiceState.SPEAKING || voiceState == VoiceState.PROCESSING) {
                val pulseRingRadius = coreRadius * 1.28f + smoothLevel * 24f
                drawCircle(
                    color = corePrimary.copy(alpha = (0.30f + smoothLevel * 0.45f).coerceAtMost(0.75f)),
                    radius = pulseRingRadius,
                    center = center,
                    style = Stroke(width = 2.5f + smoothLevel * 3f),
                )
            }

            // 7. Central luminous holographic sphere core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        corePrimary.copy(alpha = 0.88f),
                        coreSecondary.copy(alpha = 0.56f),
                        accents.tertiary.copy(alpha = 0.25f),
                        Color.Transparent,
                    ),
                    center = Offset(center.x - coreRadius * 0.16f, center.y - coreRadius * 0.18f),
                    radius = coreRadius * 1.35f,
                ),
                radius = coreRadius * 1.15f,
                center = center,
            )

            // Crisp specular rim on sphere core
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        corePrimary.copy(alpha = 0.8f),
                        coreSecondary.copy(alpha = 0.4f),
                        accents.tertiary.copy(alpha = 0.8f),
                        corePrimary.copy(alpha = 0.8f),
                    ),
                    center = center,
                ),
                radius = coreRadius * 0.82f,
                center = center,
                style = Stroke(width = 2.2f),
            )
        }
    }
}
