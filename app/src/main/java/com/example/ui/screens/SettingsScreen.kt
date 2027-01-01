package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.model.AssistantSettings
import com.example.core.model.AvatarDensity
import com.example.core.model.BridgeConnectionState
import com.example.core.model.LanguageCatalog
import com.example.core.model.RoxyModelOption
import com.example.core.model.ThemeAccent
import com.example.ui.components.RoxyGlassCard
import com.example.ui.components.RoxyStatusPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelemetryMetaRow
import com.example.ui.theme.LocalRoxyAccents
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.VoidCardBorder
import com.example.ui.theme.VoidSurfaceElevated
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AssistantSettings,
    userEmail: String?,
    bridgeState: BridgeConnectionState,
    pairingToken: String,
    isTtsReady: Boolean,
    isSpeechAvailable: Boolean,
    onSelectModel: (RoxyModelOption) -> Unit,
    onUpdateSettings: ((AssistantSettings) -> AssistantSettings) -> Unit,
    onSelectAccent: (ThemeAccent) -> Unit,
    onSelectDensity: (AvatarDensity) -> Unit,
    onPairingTokenChange: (String) -> Unit,
    onTestBridge: (String) -> Unit,
    onDisconnectBridge: () -> Unit,
    onRequestClearHistory: () -> Unit,
    onRequestClearLogs: () -> Unit,
    onSignOut: () -> Unit,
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

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "MODULAR CONFIGURATION · CLOUD SYNCED",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. AI ENGINE & MODEL SELECTION
            item(key = "section_ai") {
                RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        title = "Gemini AI Service",
                        subtitle = "Powered by Firebase AI Logic with App Check — no API key stored in app.",
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    RoxyModelOption.entries.forEach { option ->
                        val selected = settings.modelEnum == option
                        Surface(
                            onClick = { onSelectModel(option) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) accents.primaryContainer else VoidSurfaceElevated,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) accents.primary else VoidCardBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .testTag("model_option_${option.modelId}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (selected) accents.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = option.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (selected) {
                                    RoxyStatusPill(label = "ACTIVE", dotColor = StatusOnline)
                                }
                            }
                        }
                    }
                }
            }

            // 2. DESKTOP COMPANION BRIDGE
            item(key = "section_bridge") {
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
                    BridgeConnectionState.Disconnected -> "DISCONNECTED"
                }

                RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LaptopMac,
                                contentDescription = null,
                                tint = accents.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "DESKTOP COMPANION BRIDGE",
                                style = MaterialTheme.typography.labelMedium,
                                color = accents.primary,
                            )
                        }
                        RoxyStatusPill(label = bridgeBadge, dotColor = bridgeColor)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Pair with a local ROXY Node.js backend exposing GET /health and POST /api/v1/assistant/message. Pairing tokens stay strictly in memory.",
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bridge_url_input"),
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bridge_token_input"),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                onUpdateSettings { it.copy(desktopBaseUrl = urlDraft.trim()) }
                                onTestBridge(urlDraft.trim())
                            },
                            enabled = bridgeState !is BridgeConnectionState.Connecting,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bridge_test_button"),
                        ) {
                            if (bridgeState is BridgeConnectionState.Connecting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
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
                        Text(
                            text = bridgeState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusError,
                        )
                    } else if (bridgeState is BridgeConnectionState.Connected) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Paired with ${bridgeState.serverName} v${bridgeState.version}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusOnline,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Route prompts to desktop when connected",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = settings.companionModeEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(companionModeEnabled = enabled) }
                            },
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
                            Text("WS   /ws/events (future live telemetry)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // 3. VOICE SETTINGS
            item(key = "section_voice") {
                RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        title = "Voice Architecture",
                        subtitle = "Real on-device speech recognition and Android Text-to-Speech.",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    TelemetryMetaRow(
                        label = "Speech Recognizer",
                        value = if (isSpeechAvailable) "AVAILABLE" else "UNAVAILABLE",
                        valueColor = if (isSpeechAvailable) StatusOnline else StatusWarning,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    TelemetryMetaRow(
                        label = "TTS Engine",
                        value = if (isTtsReady) "READY" else "INITIALIZING",
                        valueColor = if (isTtsReady) StatusOnline else StatusWarning,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Spoken responses", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Every ROXY AI reply is automatically spoken aloud",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        RoxyStatusPill(
                            label = "ALWAYS ON",
                            dotColor = StatusOnline,
                            modifier = Modifier.testTag("settings_spoken_always_on_pill"),
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Speech Rate: ${String.format(java.util.Locale.US, "%.2fx", settings.speechRate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Slider(
                        value = settings.speechRate.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(speechRate = v.toDouble()) } },
                        valueRange = 0.6f..1.8f,
                    )

                    Text(
                        text = "Speech Pitch: ${String.format(java.util.Locale.US, "%.2fx", settings.speechPitch)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Slider(
                        value = settings.speechPitch.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(speechPitch = v.toDouble()) } },
                        valueRange = 0.6f..1.6f,
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Language", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LanguageCatalog.supported.forEach { lang ->
                            val selected = settings.languageCode == lang.code
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateSettings { it.copy(languageCode = lang.code) } },
                                label = { Text(lang.label, style = MaterialTheme.typography.bodySmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accents.primary.copy(alpha = 0.2f),
                                    selectedLabelColor = accents.primary,
                                ),
                            )
                        }
                    }
                }
            }

            // 4. 3D-READY AVATAR & LIGHTING
            item(key = "section_avatar") {
                RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        title = "Avatar & Theme Lighting",
                        subtitle = "Custom holographic renderer behind a swappable 3D-ready interface.",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    TelemetryMetaRow(
                        label = "Avatar Slot",
                        value = "HOLOGRAPHIC ORB (3D READY)",
                        valueColor = accents.primary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("HUD Ring Density", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AvatarDensity.entries.forEach { density ->
                            val selected = settings.densityEnum == density
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectDensity(density) },
                                label = { Text(density.displayLabel, style = MaterialTheme.typography.bodySmall) },
                                modifier = Modifier.testTag("density_chip_${density.wireValue}"),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Glow Intensity: ${(settings.avatarGlowIntensity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Slider(
                        value = settings.avatarGlowIntensity.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(avatarGlowIntensity = v.toDouble()) } },
                        valueRange = 0.25f..1.0f,
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Lighting Accent", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeAccent.entries.forEach { accent ->
                            val selected = settings.accentEnum == accent
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectAccent(accent) },
                                label = { Text(accent.displayLabel, style = MaterialTheme.typography.bodySmall) },
                                modifier = Modifier.testTag("accent_chip_${accent.wireValue}"),
                            )
                        }
                    }
                }
            }

            // 5. MEMORY & PRIVACY
            item(key = "section_memory") {
                RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        title = "Memory & Privacy",
                        subtitle = "Manage synced context window, activity audit logging, and data deletion.",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Context Window: ${settings.contextWindowTurns} prior turns",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Slider(
                        value = settings.contextWindowTurns.toFloat(),
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(contextWindowTurns = v.roundToInt().toLong().coerceIn(2L, 30L)) }
                        },
                        valueRange = 2f..30f,
                        steps = 27,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Record activity audit logs", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.activityLoggingEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(activityLoggingEnabled = enabled) }
                            },
                            modifier = Modifier.testTag("settings_activity_logging_switch"),
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = VoidCardBorder)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onRequestClearHistory,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                            border = BorderStroke(1.dp, StatusError.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_clear_history_button"),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear Chat")
                        }
                        OutlinedButton(
                            onClick = onRequestClearLogs,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                            border = BorderStroke(1.dp, StatusError.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_clear_logs_button"),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear Logs")
                        }
                    }
                }
            }

            // 6. STAGE 2+ ROADMAP
            item(key = "section_roadmap") {
                RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        title = "Subsequent Development Stages",
                        subtitle = "Reserved modules intentionally excluded from Stage 1.",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val items = listOf(
                        "Custom 3D Roxy GLB/Filament character model & lip-sync",
                        "Full-duplex real-time Gemini Live voice streaming",
                        "Local desktop Node.js agent package with OS automation",
                        "Live web research & citation tool integration",
                        "Smart-home / IoT device adapters with OAuth scopes",
                        "Multi-step autonomous task planner with approval queues",
                    )
                    items.forEach { roadmapItem ->
                        Text(
                            text = "•  $roadmapItem",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 2.dp),
                        )
                    }
                }
            }

            // 7. ACCOUNT & SIGN OUT
            item(key = "section_account") {
                RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    TelemetryMetaRow(
                        label = "Signed-in account",
                        value = userEmail ?: "Google Account",
                        valueColor = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out")
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
