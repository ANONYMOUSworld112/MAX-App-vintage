package com.example.core.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

/**
 * Lightweight on-device SpeechRecognizer wrapper for one-tap voice command capture.
 * Uses Android's standard speech recognition service (zero extra libraries, zero hardcoded keys).
 */
class VoiceCommandRecognizer(
    private val context: Context,
    private val onPartialResult: (String) -> Unit,
    private val onFinalResult: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onStateChanged: (isListening: Boolean) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var listening: Boolean = false

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun isListening(): Boolean = listening

    fun startListening(languageTag: String = Locale.getDefault().toLanguageTag()) {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onError("Speech recognition is unavailable on this device.")
                onStateChanged(false)
                return@post
            }
            stopInternal(destroy = false)
            val sr = recognizer ?: SpeechRecognizer.createSpeechRecognizer(context.applicationContext).also {
                recognizer = it
                it.setRecognitionListener(listener)
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            }
            runCatching {
                listening = true
                onStateChanged(true)
                sr.startListening(intent)
            }.onFailure { err ->
                listening = false
                onStateChanged(false)
                onError(err.localizedMessage ?: "Could not start microphone listening.")
            }
        }
    }

    fun stopListening() {
        mainHandler.post { stopInternal(destroy = false) }
    }

    fun destroy() {
        mainHandler.post { stopInternal(destroy = true) }
    }

    private fun stopInternal(destroy: Boolean) {
        if (listening) {
            runCatching { recognizer?.stopListening() }
            runCatching { recognizer?.cancel() }
            listening = false
            onStateChanged(false)
        }
        if (destroy) {
            runCatching { recognizer?.destroy() }
            recognizer = null
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() {
            listening = false
            onStateChanged(false)
        }

        override fun onError(error: Int) {
            listening = false
            onStateChanged(false)
            val msg = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network unavailable for voice input."
                SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that — try again."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice recognizer is busy — retry."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard."
                else -> "Voice input stopped (code $error)."
            }
            onError(msg)
        }

        override fun onResults(results: Bundle?) {
            listening = false
            onStateChanged(false)
            val best = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (best.isNotEmpty()) {
                onFinalResult(best)
            } else {
                onError("Didn't catch that — try again.")
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotEmpty()) {
                onPartialResult(partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
