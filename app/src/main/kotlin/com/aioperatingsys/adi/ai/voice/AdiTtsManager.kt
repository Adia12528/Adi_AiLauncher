package com.aioperatingsys.adi.ai.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Lightweight on-device Text-to-Speech helper for spoken AI replies.
 * Zero battery overhead when idle; initializes lazily on first spoken reply.
 */
class AdiTtsManager(private val context: Context) {

  private var tts: TextToSpeech? = null
  private var ready: Boolean = false
  private var pendingText: String? = null

  fun speak(text: String) {
    val cleaned = text.trim().take(280)
    if (cleaned.isEmpty()) return

    if (tts == null) {
      pendingText = cleaned
      tts = TextToSpeech(context.applicationContext) { status ->
        ready = status == TextToSpeech.SUCCESS
        if (ready) {
          tts?.language = Locale.getDefault()
          pendingText?.let { pending ->
            pendingText = null
            tts?.speak(pending, TextToSpeech.QUEUE_FLUSH, null, "adi_reply")
          }
        }
      }
      return
    }

    if (ready) {
      tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "adi_reply")
    } else {
      pendingText = cleaned
    }
  }

  fun stop() {
    runCatching { tts?.stop() }
  }

  fun shutdown() {
    pendingText = null
    runCatching { tts?.stop() }
    runCatching { tts?.shutdown() }
    tts = null
    ready = false
  }
}
