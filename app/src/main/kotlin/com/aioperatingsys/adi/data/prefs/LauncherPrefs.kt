package com.aioperatingsys.adi.data.prefs

import android.content.SharedPreferences
import androidx.compose.ui.text.font.FontFamily

enum class AdiFontStyle(val label: String, val family: FontFamily) {
  SANS("Modern Sans", FontFamily.SansSerif),
  SERIF("Editorial Serif", FontFamily.Serif),
  MONO("Terminal Mono", FontFamily.Monospace),
}

enum class AdiTextScale(val label: String, val multiplier: Float) {
  COMPACT("Compact", 0.88f),
  DEFAULT("Default", 1.0f),
  LARGE("Large", 1.15f),
  EXTRA_LARGE("XL", 1.30f),
}

enum class AdiGeminiModel(val label: String, val modelId: String) {
  FLASH("Gemini 2.5 Flash (Fast)", "gemini-2.5-flash"),
  PRO("Gemini 2.5 Pro (Smart)", "gemini-2.5-pro"),
}

enum class AdiIconShape(val label: String) {
  CIRCLE("Circle"),
  ROUNDED("Rounded"),
  SQUIRCLE("Soft Square"),
}

data class LauncherCustomization(
  // Widget controls
  val showClockWidget: Boolean = true,
  val showSystemStatusWidget: Boolean = true,
  val showQuickSuggestionsWidget: Boolean = true,
  val showPinnedDockWidget: Boolean = true,
  val showNotificationsWidget: Boolean = true,
  val clock24Hour: Boolean = true,
  // Text & font controls
  val fontStyle: AdiFontStyle = AdiFontStyle.SANS,
  val textScale: AdiTextScale = AdiTextScale.DEFAULT,
  val boldClock: Boolean = false,
  // Accessibility controls
  val highContrastMode: Boolean = false,
  val reduceMotion: Boolean = false,
  val largeTouchTargets: Boolean = false,
  val hapticFeedback: Boolean = true,
  val confirmAllActions: Boolean = false,
  val minimalistTextMode: Boolean = false,
  val iconShape: AdiIconShape = AdiIconShape.CIRCLE,
  // Gestures & AI
  val doubleTapToLock: Boolean = true,
  val swipeDownNotifications: Boolean = true,
  val geminiModel: AdiGeminiModel = AdiGeminiModel.FLASH,
  // Tutorial & Onboarding
  val welcomeSeen: Boolean = false,
  val tutorialCompleted: Boolean = false,
)

class LauncherPrefsStore(private val prefs: SharedPreferences) {

  fun load(): LauncherCustomization {
    val fontName = prefs.getString(KEY_FONT_STYLE, AdiFontStyle.SANS.name)
    val scaleName = prefs.getString(KEY_TEXT_SCALE, AdiTextScale.DEFAULT.name)
    val modelName = prefs.getString(KEY_GEMINI_MODEL, AdiGeminiModel.FLASH.name)
    val shapeName = prefs.getString(KEY_ICON_SHAPE, AdiIconShape.CIRCLE.name)
    return LauncherCustomization(
      showClockWidget = prefs.getBoolean(KEY_WIDGET_CLOCK, true),
      showSystemStatusWidget = prefs.getBoolean(KEY_WIDGET_SYSTEM_STATUS, true),
      showQuickSuggestionsWidget = prefs.getBoolean(KEY_WIDGET_SUGGESTIONS, true),
      showPinnedDockWidget = prefs.getBoolean(KEY_WIDGET_DOCK, true),
      showNotificationsWidget = prefs.getBoolean(KEY_WIDGET_NOTIFICATIONS, true),
      clock24Hour = prefs.getBoolean(KEY_CLOCK_24H, true),
      fontStyle = AdiFontStyle.entries.firstOrNull { it.name == fontName } ?: AdiFontStyle.SANS,
      textScale = AdiTextScale.entries.firstOrNull { it.name == scaleName } ?: AdiTextScale.DEFAULT,
      boldClock = prefs.getBoolean(KEY_BOLD_CLOCK, false),
      highContrastMode = prefs.getBoolean(KEY_A11Y_HIGH_CONTRAST, false),
      reduceMotion = prefs.getBoolean(KEY_A11Y_REDUCE_MOTION, false),
      largeTouchTargets = prefs.getBoolean(KEY_A11Y_LARGE_TARGETS, false),
      hapticFeedback = prefs.getBoolean(KEY_A11Y_HAPTICS, true),
      confirmAllActions = prefs.getBoolean(KEY_A11Y_CONFIRM_ALL, false),
      minimalistTextMode = prefs.getBoolean(KEY_MINIMALIST_TEXT, false),
      iconShape = AdiIconShape.entries.firstOrNull { it.name == shapeName } ?: AdiIconShape.CIRCLE,
      doubleTapToLock = prefs.getBoolean(KEY_GESTURE_DOUBLE_TAP_LOCK, true),
      swipeDownNotifications = prefs.getBoolean(KEY_GESTURE_SWIPE_DOWN_NOTIF, true),
      geminiModel = AdiGeminiModel.entries.firstOrNull { it.name == modelName } ?: AdiGeminiModel.FLASH,
      welcomeSeen = prefs.getBoolean(KEY_WELCOME_SEEN, false),
      tutorialCompleted = prefs.getBoolean(KEY_TUTORIAL_DONE, false),
    )
  }

  fun save(config: LauncherCustomization) {
    prefs.edit()
      .putBoolean(KEY_WIDGET_CLOCK, config.showClockWidget)
      .putBoolean(KEY_WIDGET_SYSTEM_STATUS, config.showSystemStatusWidget)
      .putBoolean(KEY_WIDGET_SUGGESTIONS, config.showQuickSuggestionsWidget)
      .putBoolean(KEY_WIDGET_DOCK, config.showPinnedDockWidget)
      .putBoolean(KEY_WIDGET_NOTIFICATIONS, config.showNotificationsWidget)
      .putBoolean(KEY_CLOCK_24H, config.clock24Hour)
      .putString(KEY_FONT_STYLE, config.fontStyle.name)
      .putString(KEY_TEXT_SCALE, config.textScale.name)
      .putBoolean(KEY_BOLD_CLOCK, config.boldClock)
      .putBoolean(KEY_A11Y_HIGH_CONTRAST, config.highContrastMode)
      .putBoolean(KEY_A11Y_REDUCE_MOTION, config.reduceMotion)
      .putBoolean(KEY_A11Y_LARGE_TARGETS, config.largeTouchTargets)
      .putBoolean(KEY_A11Y_HAPTICS, config.hapticFeedback)
      .putBoolean(KEY_A11Y_CONFIRM_ALL, config.confirmAllActions)
      .putBoolean(KEY_MINIMALIST_TEXT, config.minimalistTextMode)
      .putString(KEY_ICON_SHAPE, config.iconShape.name)
      .putBoolean(KEY_GESTURE_DOUBLE_TAP_LOCK, config.doubleTapToLock)
      .putBoolean(KEY_GESTURE_SWIPE_DOWN_NOTIF, config.swipeDownNotifications)
      .putString(KEY_GEMINI_MODEL, config.geminiModel.name)
      .putBoolean(KEY_WELCOME_SEEN, config.welcomeSeen)
      .putBoolean(KEY_TUTORIAL_DONE, config.tutorialCompleted)
      .apply()
  }

  companion object {
    private const val KEY_WIDGET_CLOCK = "widget_clock"
    private const val KEY_WIDGET_SYSTEM_STATUS = "widget_system_status"
    private const val KEY_WIDGET_SUGGESTIONS = "widget_suggestions"
    private const val KEY_WIDGET_DOCK = "widget_dock"
    private const val KEY_WIDGET_NOTIFICATIONS = "widget_notifications"
    private const val KEY_CLOCK_24H = "clock_24h"
    private const val KEY_FONT_STYLE = "font_style"
    private const val KEY_TEXT_SCALE = "text_scale"
    private const val KEY_BOLD_CLOCK = "bold_clock"
    private const val KEY_A11Y_HIGH_CONTRAST = "a11y_high_contrast"
    private const val KEY_A11Y_REDUCE_MOTION = "a11y_reduce_motion"
    private const val KEY_A11Y_LARGE_TARGETS = "a11y_large_targets"
    private const val KEY_A11Y_HAPTICS = "a11y_haptics"
    private const val KEY_A11Y_CONFIRM_ALL = "a11y_confirm_all"
    private const val KEY_MINIMALIST_TEXT = "minimalist_text_mode"
    private const val KEY_ICON_SHAPE = "icon_shape"
    private const val KEY_GESTURE_DOUBLE_TAP_LOCK = "gesture_double_tap_lock"
    private const val KEY_GESTURE_SWIPE_DOWN_NOTIF = "gesture_swipe_down_notif"
    private const val KEY_GEMINI_MODEL = "gemini_model"
    private const val KEY_WELCOME_SEEN = "welcome_seen"
    private const val KEY_TUTORIAL_DONE = "tutorial_completed"
  }
}
