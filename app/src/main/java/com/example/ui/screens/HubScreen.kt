package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.model.ConversationMessage
import com.example.core.model.VoiceState
import com.example.ui.avatar.AvatarConfig
import com.example.ui.avatar.AvatarDisplay
import com.example.ui.avatar.LipSyncFrame
import com.example.ui.components.RoxyGlassCard
import com.example.ui.components.StatusIndicator
import com.example.ui.components.VoiceControl
import com.example.ui.theme.LocalRoxyAccents
import com.example.ui.theme.VoidCardBorder
import com.example.ui.theme.VoidSurfaceElevated

private val QUICK_PROMPTS = listOf(
    "Brief me on what you can do",
    "Plan my day with focus blocks",
    "Summarize a futuristic AI workflow",
    "Check my active security gates",
)

@Composable
fun HubScreen(
    avatarConfig: AvatarConfig,
    voiceState: VoiceState,
    lipSync: LipSyncFrame,
    partialTranscript: String,
    streamingReply: String,
    isGenerating: Boolean,
    latestAssistantMessage: ConversationMessage?,
    isSpeechAvailable: Boolean,
    isCompactLayout: Boolean,
    onToggleMic: () -> Unit,
    onMicPermissionDenied: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSubmitPrompt: (String) -> Unit,
    onOpenConversations: () -> Unit,
    onSpeakLatest: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val accents = LocalRoxyAccents.current

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onToggleMic() else onMicPermissionDenied()
    }

    val handleMicClick = {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission || voiceState == VoiceState.LISTENING || voiceState == VoiceState.PROCESSING) {
            onToggleMic()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val statusCaption = when {
        voiceState == VoiceState.LISTENING && partialTranscript.isNotBlank() -> "\"$partialTranscript\""
        voiceState == VoiceState.LISTENING -> "Listening… speak naturally"
        voiceState == VoiceState.PROCESSING -> "Thinking… synthesizing response"
        voiceState == VoiceState.SPEAKING -> "Speaking reply aloud"
        voiceState == VoiceState.ERROR -> "Check status notice above and retry"
        !isSpeechAvailable -> "Speech service unavailable · text ready"
        else -> "Spoken responses always on"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            StatusIndicator(voiceState = voiceState)

            Spacer(modifier = Modifier.height(10.dp))

            // Hero Central 3D-Ready Roxy Avatar Display
            Box(
                modifier = Modifier
                    .widthIn(max = if (isCompactLayout) 330.dp else 390.dp)
                    .fillMaxWidth(if (isCompactLayout) 0.88f else 0.65f)
                    .aspectRatio(0.86f),
                contentAlignment = Alignment.Center,
            ) {
                AvatarDisplay(
                    voiceState = voiceState,
                    lipSync = lipSync,
                    config = avatarConfig,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = statusCaption,
                style = if (voiceState == VoiceState.LISTENING && partialTranscript.isNotBlank()) {
                    MaterialTheme.typography.bodyLarge
                } else {
                    MaterialTheme.typography.labelMedium
                },
                color = if (voiceState == VoiceState.IDLE) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    accents.primary
                },
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 560.dp),
            )

            Spacer(modifier = Modifier.height(14.dp))

            val displayedReply = when {
                streamingReply.isNotBlank() -> streamingReply
                isGenerating -> "Thinking…"
                latestAssistantMessage != null -> latestAssistantMessage.content
                else -> null
            }

            if (displayedReply != null) {
                RoxyGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    borderColor = if (isGenerating) accents.borderGlow else VoidCardBorder,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = accents.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (isGenerating) "ROXY STREAMING" else "LATEST REPLY",
                                style = MaterialTheme.typography.labelSmall,
                                color = accents.primary,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!isGenerating && latestAssistantMessage != null) {
                                IconButton(
                                    onClick = {
                                        if (voiceState == VoiceState.SPEAKING) {
                                            onStopSpeaking()
                                        } else {
                                            onSpeakLatest(latestAssistantMessage.content)
                                        }
                                    },
                                    modifier = Modifier.testTag("hub_speak_latest_button"),
                                ) {
                                    Icon(
                                        imageVector = if (voiceState == VoiceState.SPEAKING) {
                                            Icons.Rounded.Stop
                                        } else {
                                            Icons.AutoMirrored.Rounded.VolumeUp
                                        },
                                        contentDescription = if (voiceState == VoiceState.SPEAKING) "Stop speech" else "Replay spoken reply",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                            IconButton(
                                onClick = onOpenConversations,
                                modifier = Modifier.testTag("hub_history_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Forum,
                                    contentDescription = "Open conversations",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = displayedReply,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QUICK_PROMPTS.forEachIndexed { idx, prompt ->
                        AssistChip(
                            onClick = { onSubmitPrompt(prompt) },
                            label = { Text(prompt, style = MaterialTheme.typography.bodySmall) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = VoidSurfaceElevated,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            border = BorderStroke(1.dp, VoidCardBorder),
                            modifier = Modifier.testTag("quick_prompt_chip_$idx"),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        VoiceControl(
            voiceState = voiceState,
            audioLevel = lipSync.amplitude,
            isGenerating = isGenerating,
            isCompactLayout = isCompactLayout,
            onMicClick = handleMicClick,
            onSendPrompt = onSubmitPrompt,
        )
    }
}
