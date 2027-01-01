package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuOpen
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalRoxyAccents
import com.example.ui.theme.VoidCardBorder
import com.example.ui.theme.VoidSurface

enum class RoxyNavSection(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isPreview: Boolean = false,
) {
    HOME("home", "Home", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
    CONVERSATIONS("conversations", "Conversations", Icons.Rounded.Forum, Icons.Outlined.Forum),
    RESEARCH("research", "Research", Icons.Rounded.TravelExplore, Icons.Outlined.TravelExplore, isPreview = true),
    TASKS("tasks", "Tasks", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle, isPreview = true),
    MEMORY("memory", "Memory", Icons.Rounded.Memory, Icons.Outlined.Memory),
    CONNECTED_DEVICES("devices", "Connected Devices", Icons.Rounded.Devices, Icons.Outlined.Devices),
    ACTIVITY_HISTORY("activity", "Activity History", Icons.Rounded.History, Icons.Outlined.History),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
}

@Composable
fun NavigationSidebar(
    selectedSection: RoxyNavSection,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectSection: (RoxyNavSection) -> Unit,
    modifier: Modifier = Modifier,
    showCollapseButton: Boolean = true,
) {
    val accents = LocalRoxyAccents.current
    val sidebarWidth = if (expanded) 256.dp else 76.dp

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(sidebarWidth),
        color = VoidSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, VoidCardBorder.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp, vertical = 14.dp),
        ) {
            // Header row with ROXY AI branding & collapse trigger
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (expanded) Arrangement.SpaceBetween else Arrangement.Center,
            ) {
                if (expanded) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(accents.primary),
                        )
                        Column {
                            Text(
                                text = "ROXY AI",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "STAGE 2 HUD",
                                style = MaterialTheme.typography.labelSmall,
                                color = accents.primary,
                            )
                        }
                    }
                }
                if (showCollapseButton) {
                    IconButton(
                        onClick = onToggleExpanded,
                        modifier = Modifier.testTag("sidebar_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.AutoMirrored.Rounded.MenuOpen else Icons.Rounded.Menu,
                            contentDescription = if (expanded) "Collapse navigation" else "Expand navigation",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = VoidCardBorder.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                RoxyNavSection.entries.forEach { section ->
                    val isSelected = selectedSection == section
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectSection(section) }
                            .testTag("nav_item_${section.route}"),
                        color = if (isSelected) accents.primary.copy(alpha = 0.16f) else Color.Transparent,
                        border = if (isSelected) BorderStroke(1.dp, accents.primary.copy(alpha = 0.4f)) else null,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (expanded) 12.dp else 0.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (expanded) Arrangement.spacedBy(12.dp) else Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (isSelected) section.selectedIcon else section.unselectedIcon,
                                contentDescription = section.label,
                                tint = if (isSelected) accents.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                            AnimatedVisibility(visible = expanded) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = section.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                    if (section.isPreview) {
                                        Text(
                                            text = "SOON",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accents.tertiary.copy(alpha = 0.85f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
