package com.example.myapplication.speech

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat

/**
 * Manages continuous, resilient Android SpeechRecognizer audio listening for trigger keywords,
 * providing live RMS audio decibel level measurement for volume metering.
 */
class SpeechListenerManager(
    private val context: Context,
    private val onSpeechResult: (String) -> Unit,
    private val onPartialResult: (String) -> Unit,
    private val onRmsChanged: (Float) -> Unit,
    private val onError: (String) -> Unit,
    private val onListeningStateChanged: (Boolean) -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListeningDesired = false
    private var recognitionIntent: Intent? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val restartRunnable = Runnable {
        if (isListeningDesired) {
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.startListening(recognitionIntent)
            } catch (e: Exception) {
                initRecognizer()
                try {
                    speechRecognizer?.startListening(recognitionIntent)
                } catch (ex: Exception) {
                    onError("Failed to restart speech listener: ${ex.message}")
                }
            }
        }
    }

    init {
        initRecognizer()
    }

    private fun initRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition service is not available on this device.")
            return
        }

        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        mainHandler.post { onListeningStateChanged(true) }
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        mainHandler.post { onRmsChanged(rmsdB) }
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        if (isListeningDesired) {
                            scheduleRestart(250L)
                        }
                    }

                    override fun onError(error: Int) {
                        mainHandler.post {
                            if (error == SpeechRecognizer.ERROR_NO_MATCH ||
                                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                                error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                            ) {
                                if (isListeningDesired) {
                                    scheduleRestart(350L)
                                }
                            } else {
                                val message = getErrorMessage(error)
                                onError(message)
                                if (isListeningDesired && error != SpeechRecognizer.ERROR_CLIENT) {
                                    scheduleRestart(500L)
                                }
                            }
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val match = matches?.firstOrNull()
                        if (!match.isNullOrEmpty()) {
                            mainHandler.post { onSpeechResult(match) }
                        }
                        if (isListeningDesired) {
                            scheduleRestart(250L)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val match = matches?.firstOrNull()
                        if (!match.isNullOrEmpty()) {
                            mainHandler.post { onPartialResult(match) }
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            recognitionIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            }
        } catch (e: Exception) {
            onError("Failed to initialize speech recognizer: ${e.message}")
        }
    }

    fun startListening() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            onListeningStateChanged(false)
            onError("Microphone permission required.")
            return
        }

        isListeningDesired = true
        mainHandler.removeCallbacks(restartRunnable)
        if (speechRecognizer == null) {
            initRecognizer()
        }
        try {
            speechRecognizer?.startListening(recognitionIntent)
            onListeningStateChanged(true)
        } catch (e: Exception) {
            scheduleRestart(300L)
        }
    }

    fun stopListening() {
        isListeningDesired = false
        mainHandler.removeCallbacks(restartRunnable)
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            onListeningStateChanged(false)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        if (!isListeningDesired) return
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.postDelayed(restartRunnable, delayMs)
    }

    fun destroy() {
        isListeningDesired = false
        mainHandler.removeCallbacks(restartRunnable)
        try {
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        speechRecognizer = null
    }

    private fun getErrorMessage(errorCode: Int): String {
        return when (errorCode) {
            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
            SpeechRecognizer.ERROR_CLIENT -> "Client error"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Audio permission required"
            SpeechRecognizer.ERROR_NETWORK -> "Network connection error"
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
            SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized"
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech service busy"
            SpeechRecognizer.ERROR_SERVER -> "Server error"
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
            else -> "Speech recognizer error ($errorCode)"
        }
    }
}
