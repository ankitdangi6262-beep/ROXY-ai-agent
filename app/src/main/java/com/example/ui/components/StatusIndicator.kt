package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.VoiceState
import com.example.ui.theme.LocalRoxyAccents
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusOnline

@Composable
fun StatusIndicator(
    voiceState: VoiceState,
    modifier: Modifier = Modifier,
) {
    val accents = LocalRoxyAccents.current
    val targetColor: Color = when (voiceState) {
        VoiceState.IDLE -> StatusOnline
        VoiceState.LISTENING -> accents.primary
        VoiceState.PROCESSING -> accents.tertiary
        VoiceState.SPEAKING -> accents.secondary
        VoiceState.ERROR -> StatusError
    }
    val statusColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(250),
        label = "status_color",
    )

    val labelText = when (voiceState) {
        VoiceState.IDLE -> "IDLE"
        VoiceState.LISTENING -> "LISTENING"
        VoiceState.PROCESSING -> "THINKING"
        VoiceState.SPEAKING -> "SPEAKING"
        VoiceState.ERROR -> "ERROR"
    }

    val pulseTransition = rememberInfiniteTransition(label = "status_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (voiceState) {
                    VoiceState.PROCESSING -> 520
                    VoiceState.LISTENING, VoiceState.SPEAKING -> 760
                    else -> 1600
                },
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    Surface(
        modifier = modifier.testTag("status_indicator_${labelText.lowercase()}"),
        shape = RoundedCornerShape(50),
        color = statusColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.42f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (voiceState == VoiceState.SPEAKING || voiceState == VoiceState.LISTENING) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(0.55f, 1.0f, 0.7f).forEachIndexed { idx, factor ->
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height((6f + 8f * factor * (if (idx % 2 == 0) pulseAlpha else 1.4f - pulseAlpha)).coerceIn(4f, 14f).dp)
                                .clip(CircleShape)
                                .background(statusColor),
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .alpha(if (voiceState == VoiceState.IDLE) 0.9f else pulseAlpha)
                        .clip(CircleShape)
                        .background(statusColor),
                )
            }
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}
