package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.core.model.VoiceState
import com.example.ui.theme.LocalRoxyAccents
import com.example.ui.theme.VoidSurfaceElevated

@Composable
fun VoiceControl(
    voiceState: VoiceState,
    audioLevel: Float,
    isGenerating: Boolean,
    isCompactLayout: Boolean,
    onMicClick: () -> Unit,
    onSendPrompt: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accents = LocalRoxyAccents.current
    var promptText by remember { mutableStateOf("") }
    var textInputExpanded by remember(isCompactLayout) { mutableStateOf(!isCompactLayout) }

    val micScale by animateFloatAsState(
        targetValue = if (voiceState == VoiceState.LISTENING) 1.06f + audioLevel * 0.08f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 260f),
        label = "mic_scale",
    )

    val submit = {
        val trimmed = promptText.trim()
        if (trimmed.isNotEmpty() && !isGenerating) {
            onSendPrompt(trimmed)
            promptText = ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (isCompactLayout) {
            // Mobile-first layout: prominent glowing microphone centerpiece with expandable text input
            AnimatedVisibility(visible = textInputExpanded) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = VoidSurfaceElevated.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, accents.borderGlow.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = promptText,
                            onValueChange = { promptText = it },
                            placeholder = {
                                Text(
                                    text = "Type a command for ROXY AI…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { submit() }),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hub_prompt_input"),
                        )
                        IconButton(
                            onClick = submit,
                            enabled = promptText.isNotBlank() && !isGenerating,
                            colors = IconButtonDefaults.iconButtonColors(contentColor = accents.primary),
                            modifier = Modifier.testTag("hub_send_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send command",
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = VoidSurfaceElevated.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, accents.borderGlow.copy(alpha = 0.35f)),
                ) {
                    IconButton(
                        onClick = { textInputExpanded = !textInputExpanded },
                        modifier = Modifier.testTag("voice_toggle_keyboard_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Keyboard,
                            contentDescription = if (textInputExpanded) "Hide text input" else "Type a message",
                            tint = if (textInputExpanded) accents.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Primary Glowing Microphone Orb Button
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .scale(micScale)
                        .background(
                            brush = Brush.linearGradient(
                                colors = when (voiceState) {
                                    VoiceState.LISTENING -> listOf(accents.primary, accents.secondary)
                                    VoiceState.PROCESSING -> listOf(accents.tertiary, accents.secondary)
                                    VoiceState.SPEAKING -> listOf(accents.secondary, accents.tertiary)
                                    else -> listOf(accents.primary.copy(alpha = 0.28f), accents.tertiary.copy(alpha = 0.28f))
                                },
                            ),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier.size(68.dp),
                        shape = CircleShape,
                        color = if (voiceState == VoiceState.IDLE || voiceState == VoiceState.ERROR) {
                            VoidSurfaceElevated.copy(alpha = 0.92f)
                        } else {
                            Color.Transparent
                        },
                        border = BorderStroke(
                            width = 1.5.dp,
                            color = accents.primary.copy(alpha = if (voiceState == VoiceState.IDLE) 0.55f else 0.85f),
                        ),
                    ) {
                        IconButton(
                            onClick = onMicClick,
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("hub_mic_button"),
                        ) {
                            Icon(
                                imageVector = when (voiceState) {
                                    VoiceState.LISTENING, VoiceState.PROCESSING -> Icons.Rounded.Stop
                                    else -> Icons.Rounded.Mic
                                },
                                contentDescription = when (voiceState) {
                                    VoiceState.LISTENING -> "Stop listening"
                                    VoiceState.PROCESSING -> "Stop processing"
                                    else -> "Start voice input"
                                },
                                tint = if (voiceState == VoiceState.IDLE || voiceState == VoiceState.ERROR) {
                                    accents.primary
                                } else {
                                    Color.White
                                },
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                }

                // Spacer balancing keyboard toggle symmetrically around centered mic
                Box(modifier = Modifier.size(48.dp))
            }
            Spacer(modifier = Modifier.height(2.dp))
        } else {
            // Wide tablet/desktop dock layout: unified translucent bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = VoidSurfaceElevated.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, accents.borderGlow.copy(alpha = 0.5f)),
                tonalElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .scale(micScale)
                            .background(
                                brush = Brush.linearGradient(
                                    colors = when (voiceState) {
                                        VoiceState.LISTENING -> listOf(accents.primary, accents.secondary)
                                        VoiceState.PROCESSING -> listOf(accents.tertiary, accents.secondary)
                                        VoiceState.SPEAKING -> listOf(accents.secondary, accents.tertiary)
                                        else -> listOf(accents.primary.copy(alpha = 0.25f), accents.secondary.copy(alpha = 0.25f))
                                    },
                                ),
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        IconButton(
                            onClick = onMicClick,
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("hub_mic_button"),
                        ) {
                            Icon(
                                imageVector = when (voiceState) {
                                    VoiceState.LISTENING, VoiceState.PROCESSING -> Icons.Rounded.Stop
                                    else -> Icons.Rounded.Mic
                                },
                                contentDescription = when (voiceState) {
                                    VoiceState.LISTENING -> "Stop listening"
                                    VoiceState.PROCESSING -> "Stop processing"
                                    else -> "Start voice input"
                                },
                                tint = if (voiceState == VoiceState.IDLE || voiceState == VoiceState.ERROR) {
                                    accents.primary
                                } else {
                                    Color.White
                                },
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        placeholder = {
                            Text(
                                text = "Ask ROXY AI or tap the mic to speak…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submit() }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_prompt_input"),
                    )

                    IconButton(
                        onClick = submit,
                        enabled = promptText.isNotBlank() && !isGenerating,
                        colors = IconButtonDefaults.iconButtonColors(
                            contentColor = accents.primary,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        ),
                        modifier = Modifier.testTag("hub_send_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send command",
                        )
                    }
                }
            }
        }
    }
}
