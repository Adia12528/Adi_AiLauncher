package com.aioperatingsys.adi.diagnostics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdiErrorGuardTest {

  @Test
  fun sanitize_redactsGeminiKeysAndBearerTokens() {
    val raw = "Failed with AIzaSyD1234567890abcdefghijklmnopqrstuvwx and AQ.Ab8RN6JKyD_ByQbzk39wc0T3ewSJ_ZeeYhY6 and Bearer super_secret_token_12345"
    val sanitized = AdiErrorGuard.sanitize(raw)

    assertFalse(sanitized.contains("AIzaSyD1234567890"))
    assertFalse(sanitized.contains("AQ.Ab8RN6JKyD"))
    assertFalse(sanitized.contains("super_secret_token_12345"))
    assertTrue(sanitized.contains("[REDACTED]"))
  }
}
