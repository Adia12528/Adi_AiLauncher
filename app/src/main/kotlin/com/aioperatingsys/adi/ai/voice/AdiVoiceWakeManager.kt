package com.aioperatingsys.adi.ai.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class WakeState {
  IDLE,
  LISTENING_FOR_WAKE,
  AWAKE_LISTENING_COMMAND,
}

data class WakeMatch(
  val wakeWord: String,
  val command: String?,
)

/**
 * Battery-conscious foreground SpeechRecognizer wake-word manager.
 * Listens passively for "Adi" (or "Hey Adi" / "Ok Adi") while the home screen
 * is visible, triggers a glowing wake-up state, and captures the follow-up command
 * (or runs it immediately if spoken in the same phrase, e.g. "Adi open YouTube").
 */
class AdiVoiceWakeManager(
  private val context: Context,
  private val onWakeTriggered: () -> Unit,
  private val onCommandCaptured: (String) -> Unit,
) {

  private val mainHandler = Handler(Looper.getMainLooper())
  private var recognizer: SpeechRecognizer? = null
  private var isEnabled: Boolean = false
  private var isDestroyed: Boolean = false
  private var consecutiveIdleErrors: Int = 0

  private val _state = MutableStateFlow(WakeState.IDLE)
  val state: StateFlow<WakeState> = _state.asStateFlow()

  private val _transcript = MutableStateFlow("")
  val transcript: StateFlow<String> = _transcript.asStateFlow()

  private val _rmsLevel = MutableStateFlow(0f)
  val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

  private val restartRunnable = Runnable {
    if (isEnabled && !isDestroyed) {
      startListeningInternal()
    }
  }

  fun start() {
    if (isDestroyed) return
    if (!SpeechRecognizer.isRecognitionAvailable(context)) return
    isEnabled = true
    mainHandler.post {
      if (_state.value == WakeState.IDLE) {
        _state.value = WakeState.LISTENING_FOR_WAKE
      }
      startListeningInternal()
    }
  }

  fun stop() {
    isEnabled = false
    mainHandler.removeCallbacks(restartRunnable)
    mainHandler.post {
      runCatching { recognizer?.cancel() }
      runCatching { recognizer?.destroy() }
      recognizer = null
      _state.value = WakeState.IDLE
      _transcript.value = ""
      _rmsLevel.value = 0f
    }
  }

  fun triggerManualWake() {
    if (!SpeechRecognizer.isRecognitionAvailable(context)) return
    isEnabled = true
    mainHandler.removeCallbacks(restartRunnable)
    mainHandler.post {
      _transcript.value = ""
      _state.value = WakeState.AWAKE_LISTENING_COMMAND
      onWakeTriggered()
      startListeningInternal()
    }
  }

  fun dismissWake() {
    _transcript.value = ""
    if (_state.value == WakeState.AWAKE_LISTENING_COMMAND) {
      _state.value = if (isEnabled) WakeState.LISTENING_FOR_WAKE else WakeState.IDLE
    }
  }

  fun destroy() {
    isDestroyed = true
    stop()
  }

  private fun startListeningInternal() {
    if (!isEnabled || isDestroyed) return
    mainHandler.removeCallbacks(restartRunnable)

    if (recognizer == null) {
      recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
        setRecognitionListener(listener)
      }
    }

    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(
        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
      )
      putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
      putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
      putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
      putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1400L)
      putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1100L)
    }

    runCatching {
      recognizer?.startListening(intent)
    }.onFailure {
      scheduleRestart(1500L)
    }
  }

  private fun scheduleRestart(delayMs: Long) {
    if (!isEnabled || isDestroyed) return
    mainHandler.removeCallbacks(restartRunnable)
    mainHandler.postDelayed(restartRunnable, delayMs)
  }

  private val listener = object : RecognitionListener {
    override fun onReadyForSpeech(params: Bundle?) = Unit
    override fun onBeginningOfSpeech() {
      consecutiveIdleErrors = 0
    }
    override fun onBufferReceived(buffer: ByteArray?) = Unit
    override fun onEndOfSpeech() = Unit
    override fun onEvent(eventType: Int, params: Bundle?) = Unit

    override fun onRmsChanged(rmsdB: Float) {
      // Normalize typical SpeechRecognizer rmsdB (-2..10) into 0f..1f for ring animations
      _rmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
    }

    override fun onPartialResults(partialResults: Bundle?) {
      val text = partialResults
        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        ?.firstOrNull()
        ?.trim()
        .orEmpty()
      if (text.isEmpty()) return

      if (_state.value == WakeState.AWAKE_LISTENING_COMMAND) {
        _transcript.value = text
      } else {
        val match = parseWakePhrase(text)
        if (match != null) {
          _state.value = WakeState.AWAKE_LISTENING_COMMAND
          _transcript.value = match.command.orEmpty()
          onWakeTriggered()
        }
      }
    }

    override fun onResults(results: Bundle?) {
      val candidates = results
        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        .orEmpty()
        .map { it.trim() }
        .filter { it.isNotEmpty() }

      if (_state.value == WakeState.AWAKE_LISTENING_COMMAND) {
        val spoken = candidates.firstOrNull().orEmpty()
        val stripped = parseWakePhrase(spoken)?.command ?: spoken
        _transcript.value = stripped
        _state.value = WakeState.LISTENING_FOR_WAKE
        if (stripped.isNotBlank()) {
          onCommandCaptured(stripped)
        }
        scheduleRestart(900L)
        return
      }

      val wakeMatch = candidates.firstNotNullOfOrNull { parseWakePhrase(it) }
      if (wakeMatch != null) {
        val immediateCmd = wakeMatch.command
        if (!immediateCmd.isNullOrBlank()) {
          _transcript.value = immediateCmd
          onWakeTriggered()
          _state.value = WakeState.LISTENING_FOR_WAKE
          onCommandCaptured(immediateCmd)
          scheduleRestart(1000L)
        } else {
          _transcript.value = ""
          _state.value = WakeState.AWAKE_LISTENING_COMMAND
          onWakeTriggered()
          scheduleRestart(250L)
        }
      } else {
        scheduleRestart(750L)
      }
    }

    override fun onError(error: Int) {
      _rmsLevel.value = 0f
      val delayMs = when (error) {
        SpeechRecognizer.ERROR_NO_MATCH,
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
        -> {
          consecutiveIdleErrors = (consecutiveIdleErrors + 1).coerceAtMost(4)
          when (consecutiveIdleErrors) {
            1 -> 900L
            2 -> 1500L
            3 -> 2500L
            else -> 3500L
          }
        }
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 2000L
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
          isEnabled = false
          _state.value = WakeState.IDLE
          return
        }
        else -> 1800L
      }
      if (_state.value == WakeState.AWAKE_LISTENING_COMMAND && error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
        _state.value = WakeState.LISTENING_FOR_WAKE
        _transcript.value = ""
      }
      scheduleRestart(delayMs)
    }
  }

  companion object {
    private val WAKE_PREFIX_REGEX = Regex(
      """^(?:hey|ok|okay|hi|hello)?\s*(?:adi|addie|addee|addy|aadi|add\s+e)\b[\s,.!?]*(.*)$""",
      RegexOption.IGNORE_CASE,
    )

    fun parseWakePhrase(spoken: String?): WakeMatch? {
      if (spoken.isNullOrBlank()) return null
      val trimmed = spoken.trim()
      val match = WAKE_PREFIX_REGEX.matchEntire(trimmed) ?: return null
      val remainder = match.groupValues[1].trim()
      return WakeMatch(
        wakeWord = "Adi",
        command = remainder.ifEmpty { null },
      )
    }
  }
}
