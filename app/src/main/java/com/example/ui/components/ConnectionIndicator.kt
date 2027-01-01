package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.BridgeConnectionState
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning

@Composable
fun ConnectionIndicator(
    bridgeState: BridgeConnectionState,
    companionModeEnabled: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val bridgeLabel = when (bridgeState) {
        is BridgeConnectionState.Connected -> {
            if (companionModeEnabled) "PC ${bridgeState.latencyMs}ms" else "PC READY"
        }
        BridgeConnectionState.Connecting -> "PC LINKING"
        is BridgeConnectionState.Error -> "PC ERROR"
        BridgeConnectionState.Disconnected -> "PC STANDBY"
    }
    val bridgeColor = when (bridgeState) {
        is BridgeConnectionState.Connected -> StatusOnline
        BridgeConnectionState.Connecting -> StatusWarning
        is BridgeConnectionState.Error -> StatusError
        BridgeConnectionState.Disconnected -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier.testTag("connection_indicator"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoxyStatusPill(
            label = if (compact) "AI" else "GEMINI LIVE",
            dotColor = StatusOnline,
        )
        RoxyStatusPill(
            label = bridgeLabel,
            dotColor = bridgeColor,
        )
    }
}
