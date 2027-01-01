package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.core.model.ConversationMessage
import com.example.core.model.UiState
import com.example.ui.theme.LocalRoxyAccents
import com.example.ui.theme.VoidCardBorder
import com.example.ui.theme.VoidSurfaceElevated
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatPanel(
    messagesState: UiState<List<ConversationMessage>>,
    streamingReply: String,
    isGenerating: Boolean,
    onSendPrompt: (String) -> Unit,
    onSpeakMessage: (String) -> Unit,
    onNewConversation: () -> Unit,
    onRequestClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val accents = LocalRoxyAccents.current
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(messages.size, streamingReply.isNotEmpty()) {
        val total = messages.size + if (isGenerating) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val submit = {
        val trimmed = inputText.trim()
        if (trimmed.isNotEmpty() && !isGenerating) {
            onSendPrompt(trimmed)
            inputText = ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Conversation action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 820.dp)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${messages.size} MESSAGES · GEMINI CONNECTED",
                style = MaterialTheme.typography.labelSmall,
                color = accents.primary,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onNewConversation,
                    modifier = Modifier.testTag("chat_new_conversation_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddComment,
                        contentDescription = "New conversation",
                        tint = accents.primary,
                    )
                }
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = onRequestClearHistory,
                        modifier = Modifier.testTag("chat_clear_history_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear conversation history",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        when (messagesState) {
            UiState.Loading -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accents.primary)
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    RoxyEmptyState(
                        icon = Icons.Rounded.Forum,
                        title = "Unable to load conversations",
                        description = messagesState.message,
                    )
                }
            }
            is UiState.Success -> {
                if (messages.isEmpty() && !isGenerating) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        RoxyEmptyState(
                            icon = Icons.Rounded.Forum,
                            title = "Start a conversation",
                            description = "Ask ROXY AI anything below — replies stream live from Gemini and are spoken aloud automatically.",
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 820.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(
                            items = messages,
                            key = { it.id.ifBlank { "${it.role}_${it.hashCode()}" } },
                        ) { msg ->
                            if (msg.role == ConversationMessage.ROLE_SYSTEM) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    HorizontalDivider(modifier = Modifier.weight(1f), color = VoidCardBorder)
                                    Text(
                                        text = msg.content.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    HorizontalDivider(modifier = Modifier.weight(1f), color = VoidCardBorder)
                                }
                            } else {
                                ChatMessageCard(
                                    message = msg,
                                    onCopy = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("ROXY message", msg.content))
                                        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                                    },
                                    onSpeak = { onSpeakMessage(msg.content) },
                                )
                            }
                        }

                        if (isGenerating) {
                            item(key = "streaming_turn") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(0.92f),
                                    shape = RoundedCornerShape(
                                        topStart = 6.dp,
                                        topEnd = 20.dp,
                                        bottomEnd = 20.dp,
                                        bottomStart = 20.dp,
                                    ),
                                    color = VoidSurfaceElevated,
                                    border = BorderStroke(1.dp, accents.borderGlow),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = "ROXY THINKING…",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accents.primary,
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = streamingReply.ifBlank { "Synthesizing response…" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer input bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 820.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = RoundedCornerShape(24.dp),
            color = VoidSurfaceElevated.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, accents.borderGlow.copy(alpha = 0.4f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = "Message ROXY AI…",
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
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submit() }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_panel_input"),
                )
                IconButton(
                    onClick = submit,
                    enabled = inputText.isNotBlank() && !isGenerating,
                    colors = IconButtonDefaults.iconButtonColors(contentColor = accents.primary),
                    modifier = Modifier.testTag("chat_panel_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send message",
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatMessageCard(
    message: ConversationMessage,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
) {
    val isUser = message.role == ConversationMessage.ROLE_USER
    val accents = LocalRoxyAccents.current
    val timeLabel = message.createdAt?.toDate()?.let {
        SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(it)
    } ?: "Syncing…"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(if (isUser) 0.85f else 0.92f),
            shape = if (isUser) {
                RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
            } else {
                RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
            },
            color = if (isUser) accents.primaryContainer else VoidSurfaceElevated,
            border = BorderStroke(
                width = 1.dp,
                color = if (isUser) accents.primary.copy(alpha = 0.45f) else VoidCardBorder,
            ),
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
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
                            imageVector = when {
                                isUser -> Icons.Rounded.Person
                                message.sourceMode == ConversationMessage.SOURCE_DESKTOP_BRIDGE -> Icons.Rounded.LaptopMac
                                else -> Icons.Rounded.AutoAwesome
                            },
                            contentDescription = null,
                            tint = if (isUser) accents.primary else accents.tertiary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (isUser) "YOU" else "ROXY · ${message.modelUsed.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUser) accents.primary else accents.tertiary,
                        )
                    }
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                if (!isUser) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        IconButton(onClick = onSpeak, modifier = Modifier.testTag("message_speak_button")) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Speak message aloud",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onCopy, modifier = Modifier.testTag("message_copy_button")) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy message text",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
