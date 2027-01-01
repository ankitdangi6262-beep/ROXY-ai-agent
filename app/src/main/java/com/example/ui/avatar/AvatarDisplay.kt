package com.example.ui.avatar

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.core.model.VoiceState
import com.example.ui.theme.LocalRoxyAccents
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.VoidBackground
import kotlinx.coroutines.delay

private const val AVATAR_TAG = "AvatarDisplay"

/**
 * Central 3D-ready AvatarDisplay component supporting:
 * - Animated Roxy reference hologram preview synced to AI states (muted so live TTS stays clear)
 * - Swappable 3D Orbital Core / GLB-GLTF slot renderer
 * - Camera zoom/elevation, adjustable ambient & key lighting, idle breathing, and lip-sync visuals
 */
@Composable
fun AvatarDisplay(
    voiceState: VoiceState,
    lipSync: LipSyncFrame,
    config: AvatarConfig,
    modifier: Modifier = Modifier,
) {
    val accents = LocalRoxyAccents.current
    val activeExpression = AvatarExpression.fromVoiceState(voiceState)

    val stateColor = when (voiceState) {
        VoiceState.IDLE -> accents.primary
        VoiceState.LISTENING -> accents.primary
        VoiceState.PROCESSING -> accents.tertiary
        VoiceState.SPEAKING -> accents.secondary
        VoiceState.ERROR -> StatusError
    }

    val motion = rememberInfiniteTransition(label = "avatar_stage_motion")
    val ringRotation by motion.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (voiceState) {
                    VoiceState.PROCESSING -> 4600
                    VoiceState.SPEAKING -> 7600
                    VoiceState.LISTENING -> 9800
                    else -> 20000
                },
                easing = LinearEasing,
            ),
        ),
        label = "ring_rotation",
    )

    val breathe by motion.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(2900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "idle_breathe",
    )

    val smoothAmp by animateFloatAsState(
        targetValue = if (config.lipSyncEnabled) lipSync.amplitude.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 240f),
        label = "lip_sync_amp",
    )

    val portalScale = if (config.idleBreathingEnabled) breathe else 1f
    val glowAlpha = config.glowIntensity.coerceIn(0.25f, 1f)

    Box(
        modifier = modifier.testTag("avatar_display_stage"),
        contentAlignment = Alignment.Center,
    ) {
        // Outer Holographic Halo & Rotating HUD Reticle behind avatar
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        stateColor.copy(alpha = 0.26f * glowAlpha * config.keyLight),
                        accents.tertiary.copy(alpha = 0.14f * glowAlpha * config.ambientLight),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = minDim * 0.56f,
                ),
                radius = minDim * 0.56f,
                center = center,
            )

            val arcRadius = minDim * 0.47f + smoothAmp * 14f
            rotate(degrees = ringRotation, pivot = center) {
                val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
                val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
                drawArc(
                    color = stateColor.copy(alpha = 0.55f * glowAlpha),
                    startAngle = 15f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 3f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = accents.tertiary.copy(alpha = 0.48f * glowAlpha),
                    startAngle = 195f,
                    sweepAngle = 78f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 2.6f, cap = StrokeCap.Round),
                )
            }

            if (voiceState == VoiceState.LISTENING || voiceState == VoiceState.SPEAKING || voiceState == VoiceState.PROCESSING) {
                drawCircle(
                    color = stateColor.copy(alpha = (0.18f + smoothAmp * 0.35f).coerceAtMost(0.6f)),
                    radius = minDim * 0.43f + smoothAmp * 18f,
                    center = center,
                    style = Stroke(width = 2f + smoothAmp * 3f),
                )
            }
        }

        AnimatedContent(
            targetState = config.renderMode,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(220)) },
            label = "avatar_mode_switch",
        ) { mode ->
            when (mode) {
                AvatarRenderMode.ROXY_PREVIEW -> {
                    RoxyReferencePortal(
                        expression = activeExpression,
                        stateColor = stateColor,
                        portalScale = portalScale,
                        smoothAmp = smoothAmp,
                        config = config,
                    )
                }
                AvatarRenderMode.HOLOGRAPHIC_CORE -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize(0.86f)
                            .graphicsLayer {
                                scaleX = config.cameraZoom * portalScale
                                scaleY = config.cameraZoom * portalScale
                                translationY = config.cameraElevation * 24f
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        RoxyAvatarHost(
                            voiceState = voiceState,
                            audioLevel = smoothAmp,
                            density = config.density,
                            glowIntensity = config.glowIntensity,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }

        // Bottom Expression + Lip-Sync Telemetry Strip
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
            shape = RoundedCornerShape(50),
            color = VoidBackground.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, stateColor.copy(alpha = 0.42f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ViewInAr,
                    contentDescription = null,
                    tint = stateColor,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = if (config.customModelName != null) {
                        "${config.customModelFormat?.uppercase() ?: "3D"} · ${config.customModelName}"
                    } else if (config.renderMode == AvatarRenderMode.ROXY_PREVIEW) {
                        "ROXY · ${activeExpression.label.uppercase()}"
                    } else {
                        "GLB/GLTF READY · ${activeExpression.label.uppercase()}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                if (config.lipSyncEnabled && (lipSync.isActive || voiceState == VoiceState.SPEAKING || voiceState == VoiceState.LISTENING)) {
                    LipSyncMiniBars(amplitude = smoothAmp, color = stateColor)
                }
            }
        }

        // Subtle Online Readiness Dot
        if (config.customModelName != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                shape = RoundedCornerShape(50),
                color = VoidBackground.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, StatusOnline.copy(alpha = 0.5f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(StatusOnline),
                    )
                    Text(
                        text = "MODEL LINKED",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusOnline,
                    )
                }
            }
        }
    }
}

@Composable
private fun RoxyReferencePortal(
    expression: AvatarExpression,
    stateColor: Color,
    portalScale: Float,
    smoothAmp: Float,
    config: AvatarConfig,
) {
    val context = LocalContext.current
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    // Loop smoothly within the current expression segment of the uploaded Roxy reference video.
    LaunchedEffect(expression, mediaPlayerRef) {
        val player = mediaPlayerRef ?: return@LaunchedEffect
        try {
            if (player.isPlaying || player.duration > 0) {
                player.seekTo(expression.startMs)
                if (!player.isPlaying) player.start()
            }
        } catch (_: Exception) {
        }
        while (true) {
            delay(220L)
            try {
                if (player.isPlaying) {
                    val pos = player.currentPosition
                    if (pos >= expression.endMs || pos < expression.startMs - 400) {
                        player.seekTo(expression.startMs)
                    }
                }
            } catch (_: Exception) {
                break
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                mediaPlayerRef?.stop()
                mediaPlayerRef?.release()
            } catch (_: Exception) {
            }
            mediaPlayerRef = null
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize(0.84f)
            .graphicsLayer {
                scaleX = portalScale
                scaleY = portalScale
                translationY = config.cameraElevation * 16f
            },
        shape = RoundedCornerShape(percent = 46),
        color = VoidBackground,
        border = BorderStroke(
            width = 1.5.dp + (smoothAmp * 1.5f).dp,
            brush = Brush.sweepGradient(
                listOf(
                    stateColor.copy(alpha = 0.85f),
                    LocalRoxyAccents.current.tertiary.copy(alpha = 0.65f),
                    LocalRoxyAccents.current.secondary.copy(alpha = 0.8f),
                    stateColor.copy(alpha = 0.85f),
                ),
            ),
        ),
        shadowElevation = 12.dp,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        val textureView = this
                        var videoSurface: Surface? = null
                        isOpaque = false
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(
                                surface: SurfaceTexture,
                                width: Int,
                                height: Int,
                            ) {
                                try {
                                    val outputSurface = Surface(surface)
                                    videoSurface = outputSurface
                                    val player = MediaPlayer().apply {
                                        val uri = Uri.parse("android.resource://${context.packageName}/${R.raw.roxy_avatar_preview}")
                                        setDataSource(context, uri)
                                        setSurface(outputSurface)
                                        // Muted so ROXY's live always-on TTS voice is never obscured.
                                        setVolume(0f, 0f)
                                        isLooping = true
                                        setOnVideoSizeChangedListener { _, videoWidth, videoHeight ->
                                            applyCenterCropTransform(
                                                textureView,
                                                textureView.width.takeIf { it > 0 } ?: width,
                                                textureView.height.takeIf { it > 0 } ?: height,
                                                videoWidth,
                                                videoHeight,
                                            )
                                        }
                                        setOnPreparedListener { mp ->
                                            mp.seekTo(expression.startMs)
                                            mp.start()
                                        }
                                        prepareAsync()
                                    }
                                    mediaPlayerRef = player
                                } catch (e: Exception) {
                                    Log.e(AVATAR_TAG, "Failed to start Roxy preview video", e)
                                }
                            }

                            override fun onSurfaceTextureSizeChanged(
                                surface: SurfaceTexture,
                                width: Int,
                                height: Int,
                            ) {
                                mediaPlayerRef?.let { mp ->
                                    applyCenterCropTransform(textureView, width, height, mp.videoWidth, mp.videoHeight)
                                }
                            }

                            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                try {
                                    mediaPlayerRef?.stop()
                                    mediaPlayerRef?.release()
                                } catch (_: Exception) {
                                }
                                mediaPlayerRef = null
                                try {
                                    videoSurface?.release()
                                } catch (_: Exception) {
                                }
                                videoSurface = null
                                return true
                            }

                            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = config.cameraZoom
                        scaleY = config.cameraZoom
                    },
            )

            // Adjustable ambient lighting & deep navy holographic edge vignette so Roxy blends smoothly into the dark UI
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                stateColor.copy(alpha = 0.08f * config.keyLight),
                                VoidBackground.copy(alpha = (0.34f - config.ambientLight * 0.16f).coerceIn(0.10f, 0.36f)),
                                VoidBackground.copy(alpha = 0.88f),
                            ),
                        ),
                    ),
            )

            // Subtle lower gradient for crisp expression pill legibility
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, VoidBackground.copy(alpha = 0.90f)),
                        ),
                    ),
            )
        }
    }
}

private fun applyCenterCropTransform(
    textureView: TextureView,
    viewWidth: Int,
    viewHeight: Int,
    videoWidth: Int,
    videoHeight: Int,
) {
    if (viewWidth == 0 || viewHeight == 0 || videoWidth == 0 || videoHeight == 0) return
    val scaleX = viewWidth.toFloat() / videoWidth
    val scaleY = viewHeight.toFloat() / videoHeight
    val maxScale = maxOf(scaleX, scaleY)
    val scaledWidth = videoWidth * maxScale
    val scaledHeight = videoHeight * maxScale
    val dx = (viewWidth - scaledWidth) / 2f
    // Slightly favor upper framing so Roxy's hat and eyes remain centered nicely
    val dy = (viewHeight - scaledHeight) * 0.22f
    val matrix = Matrix().apply {
        setScale(scaledWidth / viewWidth, scaledHeight / viewHeight)
        postTranslate(dx, dy)
    }
    textureView.setTransform(matrix)
}

@Composable
private fun LipSyncMiniBars(
    amplitude: Float,
    color: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        listOf(0.55f, 1.0f, 0.72f, 0.45f).forEach { factor ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((4f + amplitude * 10f * factor).coerceIn(3f, 14f).dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}
