package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.model.ActivityLogEntry
import com.example.core.model.AssistantSettings
import com.example.core.model.BridgeConnectionState
import com.example.core.model.ConversationMessage
import com.example.core.model.UiState
import com.example.ui.components.RoxyGlassCard
import com.example.ui.components.RoxyStatusPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelemetryMetaRow
import com.example.ui.theme.LocalRoxyAccents
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.VoidCardBorder

@Composable
fun ResearchScreen(modifier: Modifier = Modifier) {
    UpcomingModuleScreen(
        icon = Icons.Rounded.TravelExplore,
        title = "Autonomous Research",
        badge = "COMING SOON · STAGE 3",
        description = "Dedicated research workspace for multi-source web synthesis, verified citations, and structured briefing reports.",
        plannedItems = listOf(
            "Grounded web search & citation cards",
            "Source credibility checks & summary snapshots",
            "One-tap save to ROXY Memory vault",
            "Spoken audio briefing playback",
        ),
        modifier = modifier,
    )
}

@Composable
fun TasksScreen(modifier: Modifier = Modifier) {
    UpcomingModuleScreen(
        icon = Icons.Rounded.CheckCircle,
        title = "Task Automation",
        badge = "COMING SOON · STAGE 4",
        description = "Multi-step task planner and approval queue where ROXY proposes plans and pauses for your explicit confirmation before acting.",
        plannedItems = listOf(
            "Step-by-step execution previews",
            "Mandatory human approval for irreversible actions",
            "Desktop companion workflow triggers",
            "Scheduled reminders and daily briefings",
        ),
        modifier = modifier,
    )
}

@Composable
fun MemoryScreen(
    settings: AssistantSettings,
    messagesState: UiState<List<ConversationMessage>>,
    activityLogsState: UiState<List<ActivityLogEntry>>,
    onRequestClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accents = LocalRoxyAccents.current
    val messageCount = (messagesState as? UiState.Success)?.data?.size ?: 0
    val logCount = (activityLogsState as? UiState.Success)?.data?.size ?: 0

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            RoxyGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = accents.primary.copy(alpha = 0.4f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.Memory, contentDescription = null, tint = accents.primary, modifier = Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cloud Memory Core", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Isolated per-account Firestore memory feeding live Gemini multi-turn context.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                TelemetryMetaRow(label = "Synced Messages", value = messageCount.toString(), valueColor = accents.primary)
                Spacer(modifier = Modifier.height(6.dp))
                TelemetryMetaRow(label = "Active Context Window", value = "${settings.contextWindowTurns} turns")
                Spacer(modifier = Modifier.height(6.dp))
                TelemetryMetaRow(label = "Audit Log Entries", value = logCount.toString())
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onRequestClearHistory,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("memory_clear_button"),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear Synced Conversation Memory")
                }
            }
        }
        item {
            RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = "Semantic Long-Term Memory", subtitle = "Planned expansion")
                Spacer(modifier = Modifier.height(8.dp))
                listOf(
                    "Pin persistent user facts & preferences",
                    "Inspect & edit extracted memory cards",
                    "Vector search across past sessions",
                ).forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(item, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        RoxyStatusPill(label = "SOON", dotColor = accents.tertiary)
                    }
                }
            }
        }
    }
}

@Composable
fun ConnectedDevicesScreen(
    settings: AssistantSettings,
    bridgeState: BridgeConnectionState,
    pairingToken: String,
    onPairingTokenChange: (String) -> Unit,
    onUpdateSettings: ((AssistantSettings) -> AssistantSettings) -> Unit,
    onTestBridge: (String) -> Unit,
    onDisconnectBridge: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accents = LocalRoxyAccents.current
    var urlDraft by remember { mutableStateOf(settings.desktopBaseUrl) }
    var showToken by remember { mutableStateOf(false) }

    LaunchedEffect(settings.desktopBaseUrl) {
        if (urlDraft.isBlank() && settings.desktopBaseUrl.isNotBlank()) {
            urlDraft = settings.desktopBaseUrl
        }
    }

    val bridgeColor = when (bridgeState) {
        is BridgeConnectionState.Connected -> StatusOnline
        BridgeConnectionState.Connecting -> StatusWarning
        is BridgeConnectionState.Error -> StatusError
        BridgeConnectionState.Disconnected -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val bridgeBadge = when (bridgeState) {
        is BridgeConnectionState.Connected -> "CONNECTED · ${bridgeState.latencyMs}ms"
        BridgeConnectionState.Connecting -> "CONNECTING…"
        is BridgeConnectionState.Error -> "UNREACHABLE"
        BridgeConnectionState.Disconnected -> "STANDBY"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.LaptopMac, contentDescription = null, tint = accents.primary, modifier = Modifier.size(22.dp))
                        Text("Desktop Companion Bridge", style = MaterialTheme.typography.titleMedium)
                    }
                    RoxyStatusPill(label = bridgeBadge, dotColor = bridgeColor)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Pair with a local ROXY Node.js backend exposing GET /health and POST /api/v1/assistant/message. Pairing tokens stay strictly in memory.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    label = { Text("Companion Backend URL") },
                    placeholder = { Text("https://my-desktop.local:8443") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("bridge_url_input"),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = pairingToken,
                    onValueChange = onPairingTokenChange,
                    label = { Text("Session Pairing Token (optional)") },
                    placeholder = { Text("Kept in memory only") },
                    singleLine = true,
                    visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showToken = !showToken }) {
                            Icon(
                                imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showToken) "Hide token" else "Show token",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("bridge_token_input"),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onUpdateSettings { it.copy(desktopBaseUrl = urlDraft.trim()) }
                            onTestBridge(urlDraft.trim())
                        },
                        enabled = bridgeState !is BridgeConnectionState.Connecting,
                        modifier = Modifier.weight(1f).testTag("bridge_test_button"),
                    ) {
                        if (bridgeState is BridgeConnectionState.Connecting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Health")
                        }
                    }
                    if (bridgeState is BridgeConnectionState.Connected) {
                        OutlinedButton(
                            onClick = onDisconnectBridge,
                            modifier = Modifier.testTag("bridge_disconnect_button"),
                        ) {
                            Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Disconnect")
                        }
                    }
                }
                if (bridgeState is BridgeConnectionState.Error) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(bridgeState.message, style = MaterialTheme.typography.bodySmall, color = StatusError)
                } else if (bridgeState is BridgeConnectionState.Connected) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Paired with ${bridgeState.serverName} v${bridgeState.version}", style = MaterialTheme.typography.bodySmall, color = StatusOnline)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Route prompts to desktop when connected", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.companionModeEnabled,
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(companionModeEnabled = enabled) } },
                        modifier = Modifier.testTag("bridge_routing_switch"),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, VoidCardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("PROTOCOL CONTRACT", style = MaterialTheme.typography.labelSmall, color = accents.primary)
                        Text("GET  /health", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("POST /api/v1/assistant/message", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("WS   /ws/events (live telemetry)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Devices, contentDescription = null, tint = accents.tertiary, modifier = Modifier.size(20.dp))
                    Text("Smart Home & Peripheral Adapters", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                listOf(
                    "Home Assistant / Matter bridge",
                    "Authorized smart lights & sensors",
                    "Multi-device handoff (PC, tablet, phone)",
                ).forEach { label ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        RoxyStatusPill(label = "COMING SOON", dotColor = accents.tertiary)
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingModuleScreen(
    icon: ImageVector,
    title: String,
    badge: String,
    description: String,
    plannedItems: List<String>,
    modifier: Modifier = Modifier,
) {
    val accents = LocalRoxyAccents.current
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            RoxyGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = accents.tertiary.copy(alpha = 0.4f)) {
                RoxyStatusPill(label = badge, dotColor = accents.tertiary)
                Spacer(modifier = Modifier.height(14.dp))
                Icon(icon, contentDescription = null, tint = accents.primary, modifier = Modifier.size(40.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text(title, style = MaterialTheme.typography.headlineLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = "Planned Capabilities", subtitle = "Reserved for subsequent development stages.")
                Spacer(modifier = Modifier.height(8.dp))
                plannedItems.forEach { line ->
                    Text(
                        text = "•  $line",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
}
