package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.core.model.VoiceState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "RoxyVoiceEngine"

/**
 * Modular voice processing layer backed by Android's on-device SpeechRecognizer
 * and TextToSpeech APIs. Designed behind a clear state machine so a future full-duplex
 * streaming audio engine can replace it without rewriting the HUD.
 */
class RoxyVoiceEngine(
    context: Context,
    private val onFinalTranscript: (String) -> Unit,
    private val onVoiceError: (String) -> Unit,
) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext

    private val _voiceState = MutableStateFlow(VoiceState.IDLE)
    val voiceState: StateFlow<VoiceState> = _voiceState.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _isSpeechAvailable = MutableStateFlow(SpeechRecognizer.isRecognitionAvailable(appContext))
    val isSpeechAvailable: StateFlow<Boolean> = _isSpeechAvailable.asStateFlow()

    private val _isTtsReady = MutableStateFlow(false)
    val isTtsReady: StateFlow<Boolean> = _isTtsReady.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var currentLanguageTag: String = "en-US"
    private var currentSpeechRate: Float = 1.0f
    private var currentSpeechPitch: Float = 1.0f
    private var pendingSpeechText: String? = null
    private var activeFinalUtteranceId: String? = null

    init {
        textToSpeech = TextToSpeech(appContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val tts = textToSpeech ?: return
            tts.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            applyVoiceConfig(currentLanguageTag, currentSpeechRate, currentSpeechPitch)
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _voiceState.value = VoiceState.SPEAKING
                    _audioLevel.value = 0.65f
                }

                override fun onDone(utteranceId: String?) {
                    if (utteranceId == null || utteranceId == activeFinalUtteranceId) {
                        _audioLevel.value = 0f
                        if (_voiceState.value == VoiceState.SPEAKING) {
                            _voiceState.value = VoiceState.IDLE
                        }
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _audioLevel.value = 0f
                    if (_voiceState.value == VoiceState.SPEAKING) {
                        _voiceState.value = VoiceState.IDLE
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    Log.w(TAG, "TTS utterance error code: $errorCode")
                    _audioLevel.value = 0f
                    if (_voiceState.value == VoiceState.SPEAKING) {
                        _voiceState.value = VoiceState.IDLE
                    }
                }
            })
            _isTtsReady.value = true
            pendingSpeechText?.let { queued ->
                pendingSpeechText = null
                speak(queued)
            }
        } else {
            Log.w(TAG, "TextToSpeech initialization failed with status: $status")
            _isTtsReady.value = false
            pendingSpeechText = null
        }
    }

    fun applyVoiceConfig(languageTag: String, rate: Float, pitch: Float) {
        currentLanguageTag = languageTag.ifBlank { "en-US" }
        currentSpeechRate = rate.coerceIn(0.5f, 2.0f)
        currentSpeechPitch = pitch.coerceIn(0.5f, 2.0f)
        textToSpeech?.let { tts ->
            val locale = Locale.forLanguageTag(currentLanguageTag)
            val result = tts.setLanguage(locale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setLanguage(Locale.US)
            }
            tts.setSpeechRate(currentSpeechRate)
            tts.setPitch(currentSpeechPitch)
        }
    }

    fun setProcessing() {
        _audioLevel.value = 0.35f
        _partialTranscript.value = ""
        _voiceState.value = VoiceState.PROCESSING
    }

    fun setIdle() {
        _audioLevel.value = 0f
        _partialTranscript.value = ""
        _voiceState.value = VoiceState.IDLE
    }

    fun setErrorState() {
        _audioLevel.value = 0f
        _voiceState.value = VoiceState.ERROR
    }

    fun startListening() {
        stopSpeaking()
        val available = SpeechRecognizer.isRecognitionAvailable(appContext)
        _isSpeechAvailable.value = available
        if (!available) {
            setErrorState()
            onVoiceError("On-device speech recognition service is unavailable on this device.")
            return
        }

        try {
            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                    setRecognitionListener(createRecognitionListener())
                }
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLanguageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            _partialTranscript.value = ""
            _voiceState.value = VoiceState.LISTENING
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
            setErrorState()
            onVoiceError(e.localizedMessage ?: "Unable to start microphone listening.")
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping SpeechRecognizer", e)
        }
        _audioLevel.value = 0f
        if (_voiceState.value == VoiceState.LISTENING) {
            _voiceState.value = VoiceState.IDLE
        }
    }

    fun speak(text: String) {
        val speakable = sanitizeForSpeech(text)
        if (speakable.isEmpty()) {
            setIdle()
            return
        }
        val tts = textToSpeech
        if (!_isTtsReady.value || tts == null) {
            // Buffer speech so responses arriving while TTS initializes are still spoken automatically.
            pendingSpeechText = speakable
            return
        }

        val maxLen = TextToSpeech.getMaxSpeechInputLength().coerceAtLeast(1000).coerceAtMost(3500)
        val chunks = splitIntoSpeechChunks(speakable, maxLen)
        _voiceState.value = VoiceState.SPEAKING
        _audioLevel.value = 0.6f

        chunks.forEachIndexed { index, chunk ->
            val utteranceId = UUID.randomUUID().toString()
            if (index == chunks.lastIndex) {
                activeFinalUtteranceId = utteranceId
            }
            val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts.speak(chunk, queueMode, null, utteranceId)
        }
    }

    private fun sanitizeForSpeech(raw: String): String = raw
        .replace(Regex("```[\\s\\S]*?```"), " Code block omitted. ")
        .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
        .replace(Regex("[*_`#~>]+"), " ")
        .replace(Regex("(?m)^\\s*[-•]\\s+"), "")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun splitIntoSpeechChunks(text: String, maxLength: Int): List<String> {
        if (text.length <= maxLength) return listOf(text)
        val chunks = mutableListOf<String>()
        var remaining = text
        while (remaining.length > maxLength) {
            val splitAt = remaining.lastIndexOf('.', maxLength)
                .takeIf { it > maxLength / 2 }
                ?: remaining.lastIndexOf(' ', maxLength).takeIf { it > 0 }
                ?: maxLength
            chunks.add(remaining.substring(0, splitAt).trim())
            remaining = remaining.substring(splitAt).trim()
        }
        if (remaining.isNotEmpty()) chunks.add(remaining)
        return chunks
    }

    fun stopSpeaking() {
        pendingSpeechText = null
        activeFinalUtteranceId = null
        try {
            textToSpeech?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping TTS", e)
        }
        _audioLevel.value = 0f
        if (_voiceState.value == VoiceState.SPEAKING) {
            _voiceState.value = VoiceState.IDLE
        }
    }

    private fun createRecognitionListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _voiceState.value = VoiceState.LISTENING
        }

        override fun onBeginningOfSpeech() {
            _voiceState.value = VoiceState.LISTENING
        }

        override fun onRmsChanged(rmsdB: Float) {
            // Normalize typical speech RMS range (-2 dB .. 10 dB) into 0f..1f
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _audioLevel.value = normalized
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _audioLevel.value = 0.15f
        }

        override fun onError(error: Int) {
            _audioLevel.value = 0f
            val message = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech service network unavailable."
                SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Try speaking again."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out. Tap the mic to retry."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Wait a moment."
                else -> "Speech recognition unavailable (code $error)."
            }
            if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                _voiceState.value = VoiceState.IDLE
            } else {
                _voiceState.value = VoiceState.ERROR
            }
            _partialTranscript.value = ""
            onVoiceError(message)
        }

        override fun onResults(results: Bundle?) {
            _audioLevel.value = 0f
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val finalText = matches?.firstOrNull()?.trim().orEmpty()
            _partialTranscript.value = ""
            if (finalText.isNotEmpty()) {
                _voiceState.value = VoiceState.PROCESSING
                onFinalTranscript(finalText)
            } else {
                _voiceState.value = VoiceState.IDLE
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull()?.trim().orEmpty()
            if (text.isNotEmpty()) {
                _partialTranscript.value = text
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    fun release() {
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        try {
            textToSpeech?.stop()
            textToSpeech?.shutdown()
        } catch (_: Exception) {
        }
        textToSpeech = null
    }
}
