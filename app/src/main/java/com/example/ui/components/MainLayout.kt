package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.BridgeConnectionState
import com.example.core.model.VoiceState
import com.example.ui.theme.LocalRoxyAccents
import com.example.ui.theme.VoidBackground
import kotlinx.coroutines.launch

/**
 * Responsive full-screen MainLayout shell:
 * - Compact/mobile: Modal drawer hosting the 8-section NavigationSidebar so the avatar & mic dominate the screen.
 * - Tablet/desktop: Persistent collapsible NavigationSidebar on the left.
 */
@Composable
fun MainLayout(
    selectedSection: RoxyNavSection,
    voiceState: VoiceState,
    bridgeState: BridgeConnectionState,
    companionModeEnabled: Boolean,
    notification: RoxyNotification?,
    onDismissNotification: () -> Unit,
    onSelectSection: (RoxyNavSection) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (isCompact: Boolean) -> Unit,
) {
    val accents = LocalRoxyAccents.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var sidebarExpanded by remember { mutableStateOf(true) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accents.primary.copy(alpha = 0.08f),
                        accents.tertiary.copy(alpha = 0.06f),
                        VoidBackground,
                    ),
                ),
            ),
    ) {
        val isCompact = maxWidth < 720.dp

        val mainContent: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                // Minimal futuristic top command bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isCompact) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("open_drawer_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = "Open navigation menu",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "ROXY AI",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = selectedSection.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = accents.primary,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ConnectionIndicator(
                            bridgeState = bridgeState,
                            companionModeEnabled = companionModeEnabled,
                            compact = isCompact,
                        )
                        if (selectedSection != RoxyNavSection.SETTINGS) {
                            IconButton(
                                onClick = { onSelectSection(RoxyNavSection.SETTINGS) },
                                modifier = Modifier.testTag("topbar_settings_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Open settings",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    content(isCompact)

                    NotificationSystem(
                        notification = notification,
                        onDismiss = onDismissNotification,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp),
                    )
                }
            }
        }

        if (isCompact) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                scrimColor = Color.Black.copy(alpha = 0.65f),
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = Color.Transparent,
                    ) {
                        NavigationSidebar(
                            selectedSection = selectedSection,
                            expanded = true,
                            showCollapseButton = true,
                            onToggleExpanded = { scope.launch { drawerState.close() } },
                            onSelectSection = { section ->
                                onSelectSection(section)
                                scope.launch { drawerState.close() }
                            },
                        )
                    }
                },
                content = mainContent,
            )
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationSidebar(
                    selectedSection = selectedSection,
                    expanded = sidebarExpanded,
                    showCollapseButton = true,
                    onToggleExpanded = { sidebarExpanded = !sidebarExpanded },
                    onSelectSection = onSelectSection,
                )
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    mainContent()
                }
            }
        }
    }
}
