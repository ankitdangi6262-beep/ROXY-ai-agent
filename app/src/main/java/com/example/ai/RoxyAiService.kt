package com.example.ai

import android.util.Log
import com.example.core.model.ConversationMessage
import com.example.core.model.RoxyModelOption
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "RoxyAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val ROXY_SYSTEM_PROMPT = """
You are ROXY AI, a calm, sharp, futuristic personal AI assistant inspired by JARVIS and FRIDAY.
You are currently running inside the Stage 1 Android companion app.
Core honesty & security rules:
- Speak clearly, concisely, and intelligently with subtle warmth and precision.
- Be transparent about Stage 1 boundaries: you can converse, brainstorm, summarize, plan, and draft code or instructions.
- You CANNOT currently execute local OS commands, inspect personal files, launch desktop apps, or control hardware directly unless the user pairs a real desktop companion backend and grants explicit permissions.
- Never pretend you completed a device, file, or web action you did not actually execute.
- For sensitive or irreversible tasks, recommend explicit user confirmation.
"""

data class AiStreamResult(
    val text: String,
    val modelUsed: String,
    val usedFallback: Boolean,
)

/**
 * Modular AI inference interface so cloud Gemini models or future companion desktop
 * model routers can be swapped cleanly without changing ViewModels or Compose UI.
 */
interface RoxyAiService {
    suspend fun streamReply(
        prompt: String,
        history: List<ConversationMessage>,
        preferredModel: RoxyModelOption,
        contextWindowTurns: Int,
        enabledCapabilities: Set<String>,
        onPartialText: (String) -> Unit,
    ): AiStreamResult
}

class FirebaseGeminiAiService : RoxyAiService {

    private fun buildSystemInstruction(enabledCapabilities: Set<String>): Content {
        val capSummary = if (enabledCapabilities.isEmpty()) {
            "Currently authorized capability gates: none (all future device/file/control modules are locked)."
        } else {
            "User-authorized policy flags (note: Stage 1 Android executes chat only; desktop bridge required for local execution): ${enabledCapabilities.joinToString(", ")}."
        }
        return content {
            text("$ROXY_SYSTEM_PROMPT\n$capSummary")
        }
    }

    private fun createModel(
        modelName: String,
        thinkingLevel: ThinkingLevel,
        systemInstruction: Content,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemInstruction,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                this.thinkingLevel = thinkingLevel
            }
        },
    )

    private val defaultSystemInstruction by lazy { buildSystemInstruction(emptySet()) }

    private val hydrogenModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL returns HTTP 400).
        createModel(
            modelName = RoxyModelOption.HYDROGEN.modelId,
            thinkingLevel = ThinkingLevel.LOW,
            systemInstruction = defaultSystemInstruction,
        )
    }

    private val flashLiteModel by lazy {
        createModel(
            modelName = RoxyModelOption.FLASH_LITE.modelId,
            thinkingLevel = ThinkingLevel.MINIMAL,
            systemInstruction = defaultSystemInstruction,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun toChatHistory(
        messages: List<ConversationMessage>,
        contextWindowTurns: Int,
    ): List<Content> {
        val windowSize = (contextWindowTurns.coerceIn(2, 30)) * 2
        return messages
            .filter {
                (it.role == ConversationMessage.ROLE_USER || it.role == ConversationMessage.ROLE_ASSISTANT) &&
                    it.content.isNotBlank()
            }
            .takeLast(windowSize)
            .map { msg ->
                val geminiRole = if (msg.role == ConversationMessage.ROLE_USER) "user" else "model"
                content(geminiRole) { text(msg.content) }
            }
    }

    private suspend fun collectStream(
        model: GenerativeModel,
        prompt: String,
        history: List<Content>,
        onPartialText: (String) -> Unit,
    ): String {
        val buffer = StringBuilder()
        val chat = model.startChat(history = history)
        chat.sendMessageStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onPartialText(buffer.toString())
            }
        }
        return buffer.toString()
    }

    override suspend fun streamReply(
        prompt: String,
        history: List<ConversationMessage>,
        preferredModel: RoxyModelOption,
        contextWindowTurns: Int,
        enabledCapabilities: Set<String>,
        onPartialText: (String) -> Unit,
    ): AiStreamResult {
        val chatHistory = toChatHistory(history, contextWindowTurns)
        val systemInstruction = if (enabledCapabilities.isEmpty()) {
            defaultSystemInstruction
        } else {
            buildSystemInstruction(enabledCapabilities)
        }

        if (preferredModel == RoxyModelOption.FLASH_LITE) {
            val activeFlash = if (enabledCapabilities.isEmpty()) {
                flashLiteModel
            } else {
                createModel(
                    modelName = RoxyModelOption.FLASH_LITE.modelId,
                    thinkingLevel = ThinkingLevel.MINIMAL,
                    systemInstruction = systemInstruction,
                )
            }
            val text = withTimeout(FALLBACK_TIMEOUT_MS) {
                collectStream(activeFlash, prompt, chatHistory, onPartialText)
            }
            return AiStreamResult(
                text = text,
                modelUsed = RoxyModelOption.FLASH_LITE.modelId,
                usedFallback = false,
            )
        }

        val activePrimary = if (enabledCapabilities.isEmpty()) {
            hydrogenModel
        } else {
            createModel(
                modelName = RoxyModelOption.HYDROGEN.modelId,
                thinkingLevel = ThinkingLevel.LOW,
                systemInstruction = systemInstruction,
            )
        }

        val activeFallback = if (enabledCapabilities.isEmpty()) {
            flashLiteModel
        } else {
            createModel(
                modelName = RoxyModelOption.FLASH_LITE.modelId,
                thinkingLevel = ThinkingLevel.MINIMAL,
                systemInstruction = systemInstruction,
            )
        }

        try {
            val text = withTimeout(PRIMARY_TIMEOUT_MS) {
                collectStream(activePrimary, prompt, chatHistory, onPartialText)
            }
            return AiStreamResult(
                text = text,
                modelUsed = RoxyModelOption.HYDROGEN.modelId,
                usedFallback = false,
            )
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to Flash-Lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over to Flash-Lite", e)
        }

        val fallbackText = withTimeout(FALLBACK_TIMEOUT_MS) {
            collectStream(activeFallback, prompt, chatHistory, onPartialText)
        }
        return AiStreamResult(
            text = fallbackText,
            modelUsed = RoxyModelOption.FLASH_LITE.modelId,
            usedFallback = true,
        )
    }
}
