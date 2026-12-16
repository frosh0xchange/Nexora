package com.example.ui.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

private val CODE_FENCE_REGEX = Regex("```[\\s\\S]*?```")
private val INLINE_CODE_REGEX = Regex("`([^`]+)`")
private val MARKDOWN_LINK_REGEX = Regex("\\[([^\\]]+)]\\([^)]+\\)")
private val SENTENCE_SPLIT_REGEX = Regex("(?<=[.!?\\n])\\s+")

fun stripMarkdownForSpeech(raw: String): String {
    if (raw.isBlank()) return ""
    return raw
        .replace(CODE_FENCE_REGEX, " Code block omitted. ")
        .replace(INLINE_CODE_REGEX, "$1")
        .replace(MARKDOWN_LINK_REGEX, "$1")
        .replace(Regex("[#>*_`~]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}

fun splitSentencesForSpeech(text: String): List<String> {
    val clean = stripMarkdownForSpeech(text)
    if (clean.isEmpty()) return emptyList()
    return clean
        .split(SENTENCE_SPLIT_REGEX)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
}

@Stable
class NexoraVoiceController(
    private val context: Context,
    initialSpeechRate: Float = 1.0f
) {
    var isListening by mutableStateOf(false)
        private set
    var partialTranscript by mutableStateOf("")
        private set
    var statusMessage by mutableStateOf<String?>(null)
        private set
    var speechAvailable by mutableStateOf(
        runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
    )
        private set
    var isSpeaking by mutableStateOf(false)
        private set
    var isPaused by mutableStateOf(false)
        private set
    var speakingMessageId by mutableStateOf<String?>(null)
        private set
    var speechRate by mutableFloatStateOf(initialSpeechRate.coerceIn(0.5f, 2.0f))
        private set

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private var queuedSentences: List<String> = emptyList()
    private var currentSentenceIndex = 0

    init {
        initTts()
    }

    private fun initTts() {
        runCatching {
            textToSpeech = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = textToSpeech
                    engine?.language = Locale.getDefault()
                    engine?.setSpeechRate(speechRate)
                    engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit

                        override fun onDone(utteranceId: String?) {
                            if (isPaused) return
                            val nextIdx = currentSentenceIndex + 1
                            if (nextIdx < queuedSentences.size) {
                                currentSentenceIndex = nextIdx
                                speakCurrentSentence()
                            } else {
                                isSpeaking = false
                                isPaused = false
                                speakingMessageId = null
                                queuedSentences = emptyList()
                                currentSentenceIndex = 0
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            isSpeaking = false
                            isPaused = false
                            speakingMessageId = null
                        }
                    })
                    ttsReady = true
                } else {
                    ttsReady = false
                }
            }
        }.onFailure {
            ttsReady = false
        }
    }

    fun updateSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.5f, 2.0f)
        speechRate = clamped
        textToSpeech?.setSpeechRate(clamped)
        if (isSpeaking && !isPaused && queuedSentences.isNotEmpty()) {
            textToSpeech?.stop()
            speakCurrentSentence()
        }
    }

    fun clearStatus() {
        statusMessage = null
    }

    fun startListening(onFinalResult: (String) -> Unit) {
        if (isSpeaking) {
            stopSpeaking()
        }
        val available = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
        speechAvailable = available
        if (!available) {
            statusMessage = "Speech recognition service is unavailable on this device. Use the text composer below."
            isListening = false
            return
        }

        statusMessage = null
        partialTranscript = ""
        runCatching {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                }

                override fun onBeginningOfSpeech() {
                    isListening = true
                }

                override fun onRmsChanged(rmsdB: Float) = Unit

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    isListening = false
                }

                override fun onError(error: Int) {
                    isListening = false
                    statusMessage = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Speak clearly or use text input."
                        SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error. Check device audio input."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice input."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Speech service network unavailable. Use text input fallback."
                        else -> "Voice capture stopped (code $error). Try again or type your message."
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    partialTranscript = ""
                    if (text.isNotEmpty()) {
                        onFinalResult(text)
                    } else {
                        statusMessage = "Did not catch that. Please try again or type instead."
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        partialTranscript = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            }
            speechRecognizer = recognizer
            recognizer.startListening(intent)
            isListening = true
        }.onFailure {
            isListening = false
            statusMessage = "Unable to start microphone capture. Use text input fallback."
        }
    }

    fun stopListening() {
        runCatching { speechRecognizer?.stopListening() }
        isListening = false
    }

    fun speak(messageId: String, rawText: String) {
        val sentences = splitSentencesForSpeech(rawText)
        if (sentences.isEmpty()) return
        if (!ttsReady || textToSpeech == null) {
            statusMessage = "Device Text-to-Speech engine is unavailable."
            return
        }
        // Interrupt any prior spoken response cleanly
        textToSpeech?.stop()
        queuedSentences = sentences
        currentSentenceIndex = 0
        speakingMessageId = messageId
        isPaused = false
        isSpeaking = true
        speakCurrentSentence()
    }

    fun pauseSpeaking() {
        if (!isSpeaking || isPaused) return
        isPaused = true
        textToSpeech?.stop()
    }

    fun resumeSpeaking() {
        if (!isPaused || queuedSentences.isEmpty()) return
        isPaused = false
        isSpeaking = true
        speakCurrentSentence()
    }

    fun stopSpeaking() {
        textToSpeech?.stop()
        isSpeaking = false
        isPaused = false
        speakingMessageId = null
        queuedSentences = emptyList()
        currentSentenceIndex = 0
    }

    private fun speakCurrentSentence() {
        val sentence = queuedSentences.getOrNull(currentSentenceIndex) ?: run {
            stopSpeaking()
            return
        }
        textToSpeech?.setSpeechRate(speechRate)
        textToSpeech?.speak(
            sentence,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "nexora_tts_${speakingMessageId}_$currentSentenceIndex"
        )
    }

    fun release() {
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
        runCatching {
            textToSpeech?.stop()
            textToSpeech?.shutdown()
        }
        textToSpeech = null
    }
}

@Composable
fun rememberNexoraVoiceController(initialSpeechRate: Float = 1.0f): NexoraVoiceController {
    val context = LocalContext.current
    val controller = remember(context) { NexoraVoiceController(context, initialSpeechRate) }
    DisposableEffect(controller) {
        onDispose {
            controller.release()
        }
    }
    return controller
}
