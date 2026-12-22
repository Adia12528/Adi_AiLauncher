package com.aioperatingsys.adi.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherPrefsTest {

  @Test
  fun customization_defaultsAreSensible() {
    val cfg = LauncherCustomization()
    assertTrue(cfg.showClockWidget)
    assertTrue(cfg.showSystemStatusWidget)
    assertTrue(cfg.showQuickSuggestionsWidget)
    assertTrue(cfg.showPinnedDockWidget)
    assertTrue(cfg.clock24Hour)
    assertEquals(AdiFontStyle.SANS, cfg.fontStyle)
    assertEquals(AdiTextScale.DEFAULT, cfg.textScale)
    assertFalse(cfg.highContrastMode)
    assertFalse(cfg.reduceMotion)
    assertFalse(cfg.largeTouchTargets)
    assertTrue(cfg.hapticFeedback)
    assertFalse(cfg.confirmAllActions)
    assertFalse(cfg.minimalistTextMode)
    assertTrue(cfg.doubleTapToLock)
    assertTrue(cfg.swipeDownNotifications)
    assertEquals(AdiGeminiModel.FLASH, cfg.geminiModel)
    assertEquals(AdiAiMode.MANAGED_PROXY, cfg.aiMode)
    assertEquals("", cfg.managedProxyUrl)
    assertTrue(cfg.isProxyConfigured)
    assertEquals("https://adi-ai-proxy.adia12528.workers.dev", cfg.effectiveProxyUrl)
    assertFalse(cfg.ultraLowPowerMode)
    assertTrue(cfg.autoBatterySaver)
    assertEquals(25, cfg.batterySaverThreshold)
    assertFalse(cfg.focusModeEnabled)
    assertFalse(cfg.voiceWakeEnabled)
    assertFalse(cfg.voiceRepliesEnabled)
    assertEquals(AdiIconShape.CIRCLE, cfg.iconShape)
    assertEquals(AdiLockClockStyle.STACKED_DEPTH, cfg.lockClockStyle)
    assertEquals(AdiLockWallpaperEffect.DEPTH_PARALLAX, cfg.lockWallpaperEffect)
    assertFalse(cfg.welcomeSeen)
  }

  @Test
  fun fontStyleAndScale_valuesAreDistinct() {
    assertEquals(3, AdiFontStyle.entries.size)
    assertEquals(4, AdiTextScale.entries.size)
    assertTrue(AdiTextScale.EXTRA_LARGE.multiplier > AdiTextScale.DEFAULT.multiplier)
    assertTrue(AdiTextScale.COMPACT.multiplier < AdiTextScale.DEFAULT.multiplier)
  }
}
