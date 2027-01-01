package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassSurfaceStrong
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning
import kotlinx.coroutines.delay

enum class NotificationSeverity {
    INFO,
    SUCCESS,
    WARNING,
    ERROR,
}

data class RoxyNotification(
    val message: String,
    val severity: NotificationSeverity = NotificationSeverity.WARNING,
    val id: Long = System.currentTimeMillis(),
)

@Composable
fun NotificationSystem(
    notification: RoxyNotification?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(notification?.id) {
        if (notification != null && notification.severity != NotificationSeverity.ERROR) {
            delay(4500L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = notification != null,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier,
    ) {
        if (notification != null) {
            val accent = when (notification.severity) {
                NotificationSeverity.SUCCESS -> StatusOnline
                NotificationSeverity.WARNING -> StatusWarning
                NotificationSeverity.ERROR -> StatusError
                NotificationSeverity.INFO -> StatusInfo
            }
            val icon = when (notification.severity) {
                NotificationSeverity.SUCCESS -> Icons.Rounded.CheckCircle
                NotificationSeverity.WARNING -> Icons.Rounded.WarningAmber
                NotificationSeverity.ERROR -> Icons.Rounded.ErrorOutline
                NotificationSeverity.INFO -> Icons.Rounded.Info
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 16.dp)
                    .testTag("notification_toast"),
                shape = RoundedCornerShape(16.dp),
                color = GlassSurfaceStrong,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                tonalElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = notification.severity.name,
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = notification.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("notification_dismiss_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss notification",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
