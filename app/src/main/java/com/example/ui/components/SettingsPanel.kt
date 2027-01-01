package com.example.ui.components

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.model.AssistantSettings
import com.example.core.model.AvatarDensity
import com.example.core.model.CapabilityCatalog
import com.example.core.model.CapabilityDescriptor
import com.example.core.model.CapabilityPermission
import com.example.core.model.LanguageCatalog
import com.example.core.model.RoxyModelOption
import com.example.core.model.ThemeAccent
import com.example.core.model.UiState
import com.example.ui.avatar.AvatarConfig
import com.example.ui.avatar.AvatarRenderMode
import com.example.ui.theme.LocalRoxyAccents
import com.example.ui.theme.StatusBlocked
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.VoidCardBorder
import com.example.ui.theme.VoidSurfaceElevated
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Complete 7-section futuristic SettingsPanel:
 * 1. AI Configuration
 * 2. Appearance
 * 3. Avatar Configuration (GLB/GLTF slot, camera & lighting, lip-sync)
 * 4. Voice Configuration (Spoken responses ALWAYS ON)
 * 5. Privacy
 * 6. Permissions (live zero-trust capability gates)
 * 7. Application Information
 */
@Composable
fun SettingsPanel(
    settings: AssistantSettings,
    avatarConfig: AvatarConfig,
    permissionsState: UiState<List<CapabilityPermission>>,
    userEmail: String?,
    isTtsReady: Boolean,
    isSpeechAvailable: Boolean,
    onSelectModel: (RoxyModelOption) -> Unit,
    onUpdateSettings: ((AssistantSettings) -> AssistantSettings) -> Unit,
    onUpdateAvatarConfig: ((AvatarConfig) -> AvatarConfig) -> Unit,
    onSelectAccent: (ThemeAccent) -> Unit,
    onSelectDensity: (AvatarDensity) -> Unit,
    onCustomModelSelected: (name: String, format: String, uri: String) -> Unit,
    onClearCustomModel: () -> Unit,
    onRequestTogglePermission: (key: String, title: String, currentlyEnabled: Boolean, requiresConfirmation: Boolean) -> Unit,
    onSetRequiresConfirmation: (key: String, currentlyEnabled: Boolean, requiresConfirmation: Boolean) -> Unit,
    onRequestClearHistory: () -> Unit,
    onRequestClearLogs: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val accents = LocalRoxyAccents.current

    val modelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            var fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "custom_avatar.glb"
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) fileName = cursor.getString(idx) ?: fileName
                }
            }
            val ext = fileName.substringAfterLast('.', "glb").lowercase(Locale.ROOT)
            val normalizedFormat = if (ext == "gltf") "gltf" else "glb"
            onCustomModelSelected(fileName, normalizedFormat, uri.toString())
        }
    }

    val permissionsByKey = (permissionsState as? UiState.Success)?.data
        ?.associateBy { it.capabilityKey }
        .orEmpty()

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. AI CONFIGURATION
            item(key = "sec_ai") {
                RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        title = "1 · AI Configuration",
                        subtitle = "Live Gemini streaming via Firebase AI Logic (zero client API keys).",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    RoxyModelOption.entries.forEach { option ->
                        val selected = settings.modelEnum == option
                        Surface(
                            onClick = { onSelectModel(option) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) accents.primaryContainer else VoidSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) accents.primary else VoidCardBorder),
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
                                    Text(option.label, style = MaterialTheme.typography.titleMedium)
                                    Text(option.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (selected) {
                                    RoxyStatusPill(label = "ACTIVE", dotColor = StatusOnline)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ComingSoonRow(label = "Custom system persona templates")
                    ComingSoonRow(label = "Local offline LLM fallback engine")
                }
            }

            // 2. APPEARANCE
            item(key = "sec_appearance") {
                RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        title = "2 · Appearance",
                        subtitle = "Customize ambient lighting accents and glass HUD density.",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Lighting Accent", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeAccent.entries.forEach { accent ->
                            FilterChip(
                                selected = settings.accentEnum == accent,
                                onClick = { onSelectAccent(accent) },
                                label = { Text(accent.displayLabel, style = MaterialTheme.typography.bodySmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accents.primary.copy(alpha = 0.2f),
                                    selectedLabelColor = accents.primary,
                                ),
                                modifier = Modifier.testTag("accent_chip_${accent.wireValue}"),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("HUD Ring Density", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AvatarDensity.entries.forEach { density ->
                            FilterChip(
                                selected = settings.densityEnum == density,
                                onClick = { onSelectDensity(density) },
                                label = { Text(density.displayLabel, style = MaterialTheme.typography.bodySmall) },
                                modifier = Modifier.testTag("density_chip_${density.wireValue}"),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    ComingSoonRow(label = "Custom wallpaper & light-mode theme")
                }
            }

            // 3. AVATAR CONFIGURATION
            item(key = "sec_avatar") {
                RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        title = "3 · Avatar Configuration",
                        subtitle = "GLB / GLTF ready stage with camera, lighting, facial animation, and lip-sync architecture.",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AvatarRenderMode.entries.forEach { mode ->
                            val selected = avatarConfig.renderMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateAvatarConfig { it.copy(renderMode = mode) } },
                                label = { Text(mode.label, style = MaterialTheme.typography.bodySmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accents.primary.copy(alpha = 0.2f),
                                    selectedLabelColor = accents.primary,
                                ),
                                modifier = Modifier.testTag("avatar_mode_${mode.name.lowercase(Locale.ROOT)}"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    TelemetryMetaRow(
                        label = "Custom 3D Model Slot",
                        value = avatarConfig.customModelName ?: "NONE LINKED",
                        valueColor = if (avatarConfig.customModelName != null) StatusOnline else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { modelPickerLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("avatar_pick_glb_button"),
                        ) {
                            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Link GLB / GLTF")
                        }
                        if (avatarConfig.customModelName != null) {
                            OutlinedButton(
                                onClick = onClearCustomModel,
                                modifier = Modifier.testTag("avatar_clear_glb_button"),
                            ) {
                                Text("Reset")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Selecting a local .glb/.gltf file prepares the model slot for the upcoming native Filament/SceneView renderer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    SliderRow(
                        label = "Camera Zoom",
                        valueText = String.format(Locale.US, "%.2fx", avatarConfig.cameraZoom),
                        value = avatarConfig.cameraZoom,
                        range = 0.85f..1.35f,
                        onValueChange = { v -> onUpdateAvatarConfig { it.copy(cameraZoom = v) } },
                    )
                    SliderRow(
                        label = "Ambient Light",
                        valueText = "${(avatarConfig.ambientLight * 100).roundToInt()}%",
                        value = avatarConfig.ambientLight,
                        range = 0.25f..1.0f,
                        onValueChange = { v -> onUpdateAvatarConfig { it.copy(ambientLight = v) } },
                    )
                    SliderRow(
                        label = "Key Light & Glow",
                        valueText = "${(avatarConfig.keyLight * 100).roundToInt()}%",
                        value = avatarConfig.keyLight,
                        range = 0.25f..1.0f,
                        onValueChange = { v ->
                            onUpdateAvatarConfig { it.copy(keyLight = v, glowIntensity = v) }
                            onUpdateSettings { it.copy(avatarGlowIntensity = v.toDouble()) }
                        },
                    )

                    SwitchRow(
                        label = "Idle breathing animation",
                        checked = avatarConfig.idleBreathingEnabled,
                        onCheckedChange = { c -> onUpdateAvatarConfig { it.copy(idleBreathingEnabled = c) } },
                    )
                    SwitchRow(
                        label = "Lip-sync waveform & viseme bridge",
                        checked = avatarConfig.lipSyncEnabled,
                        onCheckedChange = { c -> onUpdateAvatarConfig { it.copy(lipSyncEnabled = c) } },
                    )
                    ComingSoonRow(label = "Real-time rigged 3D mesh blendshapes")
                }
            }

            // 4. VOICE CONFIGURATION
            item(key = "sec_voice") {
                RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        title = "4 · Voice Configuration",
                        subtitle = "Real on-device speech recognition and always-on spoken replies.",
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

                    Spacer(modifier = Modifier.height(8.dp))
                    SliderRow(
                        label = "Speech Rate",
                        valueText = String.format(Locale.US, "%.2fx", settings.speechRate),
                        value = settings.speechRate.toFloat(),
                        range = 0.6f..1.8f,
                        onValueChange = { v -> onUpdateSettings { it.copy(speechRate = v.toDouble()) } },
                    )
                    SliderRow(
                        label = "Speech Pitch",
                        valueText = String.format(Locale.US, "%.2fx", settings.speechPitch),
                        value = settings.speechPitch.toFloat(),
                        range = 0.6f..1.6f,
                        onValueChange = { v -> onUpdateSettings { it.copy(speechPitch = v.toDouble()) } },
                    )

                    Text("Language", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LanguageCatalog.supported.forEach { lang ->
                            FilterChip(
                                selected = settings.languageCode == lang.code,
                                onClick = { onUpdateSettings { it.copy(languageCode = lang.code) } },
                                label = { Text(lang.label, style = MaterialTheme.typography.bodySmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accents.primary.copy(alpha = 0.2f),
                                    selectedLabelColor = accents.primary,
                                ),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    ComingSoonRow(label = "Custom wake-word detection ('Hey Roxy')")
                    ComingSoonRow(label = "Full-duplex real-time neural voice streaming")
                }
            }

            // 5. PRIVACY
            item(key = "sec_privacy") {
                RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        title = "5 · Privacy",
                        subtitle = "All data is isolated strictly per Google account with zero-trust rules.",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SliderRow(
                        label = "Context Window",
                        valueText = "${settings.contextWindowTurns} turns",
                        value = settings.contextWindowTurns.toFloat(),
                        range = 2f..30f,
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(contextWindowTurns = v.roundToInt().toLong().coerceIn(2L, 30L)) }
                        },
                    )
                    SwitchRow(
                        label = "Record activity audit logs",
                        checked = settings.activityLoggingEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(activityLoggingEnabled = c) } },
                    )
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
                            modifier = Modifier.weight(1f).testTag("settings_clear_history_button"),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear Chat")
                        }
                        OutlinedButton(
                            onClick = onRequestClearLogs,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                            border = BorderStroke(1.dp, StatusError.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f).testTag("settings_clear_logs_button"),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear Logs")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ComingSoonRow(label = "Export encrypted conversation archive")
                }
            }

            // 6. PERMISSIONS
            item(key = "sec_permissions") {
                RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = accents.primary, modifier = Modifier.size(18.dp))
                        SectionHeader(
                            title = "6 · Permissions",
                            subtitle = "All future desktop and device-control gates default to locked.",
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    CapabilityCatalog.all.forEach { descriptor ->
                        val stored = permissionsByKey[descriptor.key]
                        val enabled = stored?.enabled ?: false
                        val confirmReq = stored?.requiresConfirmation ?: true
                        CompactPermissionRow(
                            descriptor = descriptor,
                            enabled = enabled,
                            requiresConfirmation = confirmReq,
                            onToggleEnabled = {
                                onRequestTogglePermission(descriptor.key, descriptor.title, enabled, confirmReq)
                            },
                            onToggleConfirm = {
                                onSetRequiresConfirmation(descriptor.key, enabled, !confirmReq)
                            },
                        )
                        if (descriptor != CapabilityCatalog.all.last()) {
                            HorizontalDivider(color = VoidCardBorder, modifier = Modifier.padding(vertical = 8.dp))
                        }
                    }
                }
            }

            // 7. APPLICATION INFORMATION
            item(key = "sec_about") {
                RoxyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = accents.primary, modifier = Modifier.size(18.dp))
                        SectionHeader(
                            title = "7 · Application Information",
                            subtitle = "Version, account identity, and platform status.",
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    TelemetryMetaRow(label = "Application", value = "ROXY AI")
                    Spacer(modifier = Modifier.height(4.dp))
                    TelemetryMetaRow(label = "Version", value = "${BuildConfig.VERSION_NAME} (Stage 2 UI)")
                    Spacer(modifier = Modifier.height(4.dp))
                    TelemetryMetaRow(label = "AI Engine", value = "Firebase AI Logic · Gemini")
                    Spacer(modifier = Modifier.height(4.dp))
                    TelemetryMetaRow(label = "Signed-in Account", value = userEmail ?: "Google Account")
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out")
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ComingSoonRow(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        RoxyStatusPill(label = "COMING SOON", dotColor = LocalRoxyAccents.current.tertiary)
    }
}

@Composable
private fun CompactPermissionRow(
    descriptor: CapabilityDescriptor,
    enabled: Boolean,
    requiresConfirmation: Boolean,
    onToggleEnabled: () -> Unit,
    onToggleConfirm: () -> Unit,
) {
    val riskColor = when (descriptor.riskLevel) {
        "Critical" -> StatusError
        "High" -> StatusBlocked
        else -> StatusWarning
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(descriptor.title, style = MaterialTheme.typography.titleMedium)
                    RoxyStatusPill(label = descriptor.riskLevel.uppercase(), dotColor = riskColor)
                }
                Text(descriptor.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = enabled,
                onCheckedChange = { onToggleEnabled() },
                modifier = Modifier.testTag("permission_switch_${descriptor.key}"),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Require confirmation prompt", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = requiresConfirmation,
                onCheckedChange = { onToggleConfirm() },
                modifier = Modifier.testTag("confirm_policy_switch_${descriptor.key}"),
            )
        }
    }
}
