package com.aioperatingsys.adi.ai.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AdiVoiceWakeTest {

  @Test
  fun parseWakePhrase_matchesBareWakeWords() {
    listOf("Adi", "adi", "Hey Adi", "ok adi", "Hi Addie", "add e").forEach { phrase ->
      val match = AdiVoiceWakeManager.parseWakePhrase(phrase)
      assertNotNull("Expected wake match for '$phrase'", match)
      assertNull("Expected null follow-up command for '$phrase'", match?.command)
    }
  }

  @Test
  fun parseWakePhrase_extractsInlineCommand() {
    val match1 = AdiVoiceWakeManager.parseWakePhrase("Adi open YouTube")
    assertNotNull(match1)
    assertEquals("open YouTube", match1?.command)

    val match2 = AdiVoiceWakeManager.parseWakePhrase("Hey Adi, set 7 AM alarm")
    assertNotNull(match2)
    assertEquals("set 7 AM alarm", match2?.command)

    val match3 = AdiVoiceWakeManager.parseWakePhrase("ok addie focus mode")
    assertNotNull(match3)
    assertEquals("focus mode", match3?.command)
  }

  @Test
  fun parseWakePhrase_ignoresNonWakeSpeech() {
    assertNull(AdiVoiceWakeManager.parseWakePhrase("open youtube"))
    assertNull(AdiVoiceWakeManager.parseWakePhrase("what is the weather"))
    assertNull(AdiVoiceWakeManager.parseWakePhrase("addition is easy"))
    assertNull(AdiVoiceWakeManager.parseWakePhrase("   "))
    assertNull(AdiVoiceWakeManager.parseWakePhrase(null))
  }
}
