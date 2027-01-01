package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.ActivityLogEntry
import com.example.core.model.CapabilityCatalog
import com.example.core.model.CapabilityDescriptor
import com.example.core.model.CapabilityPermission
import com.example.core.model.UiState
import com.example.ui.components.RoxyEmptyState
import com.example.ui.components.RoxyGlassCard
import com.example.ui.components.RoxyStatusPill
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalRoxyAccents
import com.example.ui.theme.StatusBlocked
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.VoidCardBorder
import com.example.ui.theme.VoidSurfaceElevated
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val LOG_FILTERS = listOf("all", "ai", "voice", "bridge", "permission", "security")

@Composable
fun SecurityScreen(
    permissionsState: UiState<List<CapabilityPermission>>,
    activityLogsState: UiState<List<ActivityLogEntry>>,
    onRequestTogglePermission: (key: String, title: String, currentlyEnabled: Boolean, requiresConfirmation: Boolean) -> Unit,
    onSetRequiresConfirmation: (key: String, currentlyEnabled: Boolean, requiresConfirmation: Boolean) -> Unit,
    onRequestClearLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accents = LocalRoxyAccents.current
    var selectedFilter by remember { mutableStateOf("all") }

    val permissionsByKey = (permissionsState as? UiState.Success)?.data
        ?.associateBy { it.capabilityKey }
        .orEmpty()

    val allLogs = (activityLogsState as? UiState.Success)?.data.orEmpty()
    val filteredLogs = if (selectedFilter == "all") {
        allLogs
    } else {
        allLogs.filter { it.category == selectedFilter }
    }

    val authorizedCount = CapabilityCatalog.all.count { permissionsByKey[it.key]?.enabled == true }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Security & Logs",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "ZERO-TRUST · $authorizedCount/${CapabilityCatalog.all.size} GATES AUTHORIZED",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (allLogs.isNotEmpty()) {
                IconButton(
                    onClick = onRequestClearLogs,
                    modifier = Modifier.testTag("security_clear_logs_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Clear activity logs",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Security Posture Summary Card
            item(key = "security_banner") {
                RoxyGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = accents.primary.copy(alpha = 0.4f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = accents.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hardened Stage 1 Foundation",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "No arbitrary OS commands, no exposed API keys, and all future control modules default to locked until explicitly confirmed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "permissions_header") {
                SectionHeader(
                    title = "Capability Permission Gates",
                    subtitle = "Enabling any gate triggers an explicit confirmation dialog.",
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            items(
                items = CapabilityCatalog.all,
                key = { it.key },
            ) { descriptor ->
                val stored = permissionsByKey[descriptor.key]
                val isEnabled = stored?.enabled ?: false
                val requiresConfirm = stored?.requiresConfirmation ?: true
                PermissionGateCard(
                    descriptor = descriptor,
                    enabled = isEnabled,
                    requiresConfirmation = requiresConfirm,
                    onToggleEnabled = {
                        onRequestTogglePermission(descriptor.key, descriptor.title, isEnabled, requiresConfirm)
                    },
                    onToggleConfirmation = {
                        onSetRequiresConfirmation(descriptor.key, isEnabled, !requiresConfirm)
                    },
                )
            }

            item(key = "logs_header") {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    SectionHeader(
                        title = "Activity Audit Log",
                        subtitle = "Immutable cloud-synced record of assistant, voice, bridge, and security events.",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LOG_FILTERS.forEach { filter ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = {
                                    Text(
                                        text = filter.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accents.primary.copy(alpha = 0.2f),
                                    selectedLabelColor = accents.primary,
                                    containerColor = VoidSurfaceElevated,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selectedFilter == filter,
                                    borderColor = VoidCardBorder,
                                    selectedBorderColor = accents.primary.copy(alpha = 0.6f),
                                ),
                                modifier = Modifier.testTag("log_filter_$filter"),
                            )
                        }
                    }
                }
            }

            when (activityLogsState) {
                UiState.Loading -> {
                    item(key = "logs_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = accents.primary)
                        }
                    }
                }
                is UiState.Error -> {
                    item(key = "logs_error") {
                        Text(
                            text = activityLogsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusError,
                        )
                    }
                }
                is UiState.Success -> {
                    if (filteredLogs.isEmpty()) {
                        item(key = "logs_empty") {
                            RoxyEmptyState(
                                icon = Icons.Rounded.HistoryEdu,
                                title = "No activity entries",
                                description = "Events from voice, Gemini requests, desktop pairing, and permission updates appear here.",
                            )
                        }
                    } else {
                        items(
                            items = filteredLogs,
                            key = { it.id.ifBlank { "${it.action}_${it.hashCode()}" } },
                        ) { entry ->
                            ActivityLogRow(entry = entry)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PermissionGateCard(
    descriptor: CapabilityDescriptor,
    enabled: Boolean,
    requiresConfirmation: Boolean,
    onToggleEnabled: () -> Unit,
    onToggleConfirmation: () -> Unit,
) {
    val riskColor = when (descriptor.riskLevel) {
        "Critical" -> StatusError
        "High" -> StatusBlocked
        else -> StatusWarning
    }

    RoxyGlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (enabled) riskColor.copy(alpha = 0.5f) else VoidCardBorder,
    ) {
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
                    Text(
                        text = descriptor.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    RoxyStatusPill(label = descriptor.riskLevel.uppercase(), dotColor = riskColor)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = descriptor.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = { onToggleEnabled() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.testTag("permission_switch_${descriptor.key}"),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = VoidCardBorder)
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "Require confirmation prompt",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = requiresConfirmation,
                onCheckedChange = { onToggleConfirmation() },
                modifier = Modifier.testTag("confirm_policy_switch_${descriptor.key}"),
            )
        }
        Text(
            text = descriptor.stageNote,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        )
    }
}

@Composable
private fun ActivityLogRow(entry: ActivityLogEntry) {
    val statusColor = when (entry.status) {
        "success" -> StatusOnline
        "warning" -> StatusWarning
        "blocked" -> StatusBlocked
        "error" -> StatusError
        else -> StatusInfo
    }
    val timeLabel = entry.createdAt?.toDate()?.let {
        SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(it)
    } ?: "Now"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = VoidSurfaceElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, VoidCardBorder),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoxyStatusPill(
                    label = "${entry.category.uppercase()} · ${entry.status.uppercase()}",
                    dotColor = statusColor,
                )
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = entry.action,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (entry.details.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = entry.details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
