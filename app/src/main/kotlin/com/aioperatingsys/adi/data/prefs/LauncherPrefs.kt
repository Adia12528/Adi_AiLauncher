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
  FLASH("Gemini 3.5 Flash Lite (Fast)", "gemini-3.5-flash-lite"),
  PRO("Gemini 3.5 Flash (Smart)", "gemini-3.5-flash"),
}

enum class AdiAiMode(val label: String, val subtitle: String) {
  MANAGED_PROXY("Managed AI", "Zero-Key Backend Proxy"),
  BYOK("Manual Key", "Bring Your Own Gemini API Key"),
}

enum class AdiIconShape(val label: String) {
  CIRCLE("Circle"),
  ROUNDED("Rounded"),
  SQUIRCLE("Soft Square"),
}

enum class AdiIconSize(val label: String, val dp: Int) {
  SMALL("Small", 40),
  MEDIUM("Medium", 48),
  LARGE("Large", 56),
  XL("XL", 64),
}

enum class AdiClockAlignment(val label: String) {
  LEFT("Left"),
  CENTER("Center"),
  RIGHT("Right"),
}

enum class AdiDrawerSort(val label: String) {
  A_Z("A–Z"),
  Z_A("Z–A"),
  CATEGORY("Category"),
}

enum class AdiAccentTheme(val label: String) {
  AURORA("Aurora"),
  EMERALD("Emerald"),
  SUNSET("Sunset"),
  OCEAN("Ocean"),
  MONO("Mono"),
}

enum class AdiBarStyle(val label: String, val cornerDp: Int) {
  PILL("Pill", 26),
  ROUNDED("Rounded", 16),
  SHARP("Minimal", 8),
}

enum class AdiHomeLayout(val label: String) {
  CLASSIC("Dock"),
  VERTICAL_LIST("Vertical List"),
}

enum class AdiAnimSpeed(val label: String, val factor: Float) {
  FAST("Fast", 0.5f),
  NORMAL("Normal", 1.0f),
  RELAXED("Relaxed", 1.5f),
  OFF("Off", 0f),
}

enum class AdiLockClockStyle(val label: String) {
  STACKED_DEPTH("Stacked Depth"),
  MINIMAL_LINE("Minimal"),
  ANALOG_GLASS("Analog Glass"),
  NEON_GLOW("Neon Glow"),
}

enum class AdiLockWallpaperEffect(val label: String) {
  DEPTH_PARALLAX("3D Tilt Parallax"),
  AMBIENT_AURORA("Aurora Glow"),
  GLASS_VIGNETTE("Glass Vignette"),
  OLED_AOD("OLED Black"),
}

data class LauncherCustomization(
  // Widget & Home controls
  val showClockWidget: Boolean = true,
  val showSystemStatusWidget: Boolean = true,
  val showQuickSuggestionsWidget: Boolean = true,
  val showPinnedDockWidget: Boolean = true,
  val showNotificationsWidget: Boolean = true,
  val showCommandBar: Boolean = true,
  val showHeaderBadge: Boolean = true,
  val showQuickNotesWidget: Boolean = true,
  val showSwipeHandle: Boolean = true,
  val showDockLabels: Boolean = true,
  val showGreetingWidget: Boolean = true,
  val showGlanceWidget: Boolean = false,
  val showWeatherWidget: Boolean = true,
  val weatherCity: String = "New Delhi",
  val weatherCelsius: Boolean = true,
  val showQuickControls: Boolean = false,
  val showHabitSuggestions: Boolean = false,
  val pinchToSettings: Boolean = true,
  val useSystemWallpaper: Boolean = true,
  val multiPageHome: Boolean = true,
  val showHomeFolders: Boolean = true,
  val customWidgetText: String = "",
  val userDisplayName: String = "",
  val clock24Hour: Boolean = true,
  val showClockSeconds: Boolean = false,
  val clockAlignment: AdiClockAlignment = AdiClockAlignment.LEFT,
  val homeLayoutMode: AdiHomeLayout = AdiHomeLayout.CLASSIC,
  val layoutLocked: Boolean = false,
  val maxDockApps: Int = 4,
  val showNotificationBadge: Boolean = true,
  val dailyLaunchLimit: Int = 0, // 0 = off
  val accentTheme: AdiAccentTheme = AdiAccentTheme.AURORA,
  val commandBarStyle: AdiBarStyle = AdiBarStyle.PILL,
  val animationSpeed: AdiAnimSpeed = AdiAnimSpeed.NORMAL,
  val simpleMode: Boolean = false,
  // Lock Screen customization
  val lockClockStyle: AdiLockClockStyle = AdiLockClockStyle.STACKED_DEPTH,
  val lockWallpaperEffect: AdiLockWallpaperEffect = AdiLockWallpaperEffect.DEPTH_PARALLAX,
  val lockShowWeather: Boolean = true,
  val lockShowBattery: Boolean = true,
  val lockShowNotifications: Boolean = true,
  val lockShowShortcuts: Boolean = true,
  val lockShowSeconds: Boolean = false,
  val lockDepthShadow: Boolean = true,
  // Drawer controls
  val showDrawerCategories: Boolean = true,
  val showDrawerScrubber: Boolean = true,
  val showDrawerLabels: Boolean = true,
  val showDrawerSearch: Boolean = true,
  val drawerAutoLaunch: Boolean = false,
  val drawerColumns: Int = 0, // 0 = Auto
  val drawerSortOrder: AdiDrawerSort = AdiDrawerSort.A_Z,
  // Text, font & icon controls
  val fontStyle: AdiFontStyle = AdiFontStyle.SANS,
  val textScale: AdiTextScale = AdiTextScale.DEFAULT,
  val boldClock: Boolean = false,
  val iconShape: AdiIconShape = AdiIconShape.CIRCLE,
  val iconSize: AdiIconSize = AdiIconSize.MEDIUM,
  val monochromeIcons: Boolean = false,
  // Accessibility controls
  val highContrastMode: Boolean = false,
  val reduceMotion: Boolean = false,
  val largeTouchTargets: Boolean = false,
  val hapticFeedback: Boolean = true,
  val confirmAllActions: Boolean = false,
  val minimalistTextMode: Boolean = false,
  // Gestures & AI
  val doubleTapToLock: Boolean = true,
  val swipeDownNotifications: Boolean = true,
  val geminiModel: AdiGeminiModel = AdiGeminiModel.FLASH,
  val aiMode: AdiAiMode = AdiAiMode.MANAGED_PROXY,
  val managedProxyUrl: String = "",
  // Battery & Ultra-Low Power
  val ultraLowPowerMode: Boolean = false,
  val autoBatterySaver: Boolean = true,
  val batterySaverThreshold: Int = 25,
  // Unique Features
  val focusModeEnabled: Boolean = false,
  val voiceWakeEnabled: Boolean = false,
  val voiceRepliesEnabled: Boolean = false,
  // Tutorial & Onboarding
  val welcomeSeen: Boolean = false,
  val tutorialCompleted: Boolean = false,
) {
  val effectiveProxyUrl: String
    get() = managedProxyUrl.trim().ifEmpty { DEFAULT_MANAGED_PROXY_URL }

  val isProxyConfigured: Boolean
    get() = effectiveProxyUrl.startsWith("https://") || effectiveProxyUrl.startsWith("http://")

  companion object {
    /**
     * Pre-configured Managed Backend Proxy URL (Zero-Key Experience).
     * After deploying proxy/worker.js to Cloudflare Workers, paste your
     * https://adi-ai-proxy.<name>.workers.dev URL here.
     */
    const val DEFAULT_MANAGED_PROXY_URL = "https://adi-ai-proxy.adia12528.workers.dev"
  }
}

class LauncherPrefsStore(private val prefs: SharedPreferences) {

  fun load(): LauncherCustomization {
    val fontName = prefs.getString(KEY_FONT_STYLE, AdiFontStyle.SANS.name)
    val scaleName = prefs.getString(KEY_TEXT_SCALE, AdiTextScale.DEFAULT.name)
    val modelName = prefs.getString(KEY_GEMINI_MODEL, AdiGeminiModel.FLASH.name)
    val aiModeName = prefs.getString(KEY_AI_MODE, AdiAiMode.MANAGED_PROXY.name)
    val shapeName = prefs.getString(KEY_ICON_SHAPE, AdiIconShape.CIRCLE.name)
    val iconSizeName = prefs.getString(KEY_ICON_SIZE, AdiIconSize.MEDIUM.name)
    val clockAlignName = prefs.getString(KEY_CLOCK_ALIGN, AdiClockAlignment.LEFT.name)
    val drawerSortName = prefs.getString(KEY_DRAWER_SORT, AdiDrawerSort.A_Z.name)
    val accentThemeName = prefs.getString(KEY_ACCENT_THEME, AdiAccentTheme.AURORA.name)
    val barStyleName = prefs.getString(KEY_BAR_STYLE, AdiBarStyle.PILL.name)
    val homeLayoutName = prefs.getString(KEY_HOME_LAYOUT, AdiHomeLayout.CLASSIC.name)
    val animSpeedName = prefs.getString(KEY_ANIM_SPEED, AdiAnimSpeed.NORMAL.name)
    val lockClockName = prefs.getString(KEY_LOCK_CLOCK_STYLE, AdiLockClockStyle.STACKED_DEPTH.name)
    val lockEffectName = prefs.getString(KEY_LOCK_WALLPAPER_EFFECT, AdiLockWallpaperEffect.DEPTH_PARALLAX.name)
    return LauncherCustomization(
      showClockWidget = prefs.getBoolean(KEY_WIDGET_CLOCK, true),
      showSystemStatusWidget = prefs.getBoolean(KEY_WIDGET_SYSTEM_STATUS, true),
      showQuickSuggestionsWidget = prefs.getBoolean(KEY_WIDGET_SUGGESTIONS, true),
      showPinnedDockWidget = prefs.getBoolean(KEY_WIDGET_DOCK, true),
      showNotificationsWidget = prefs.getBoolean(KEY_WIDGET_NOTIFICATIONS, true),
      showCommandBar = prefs.getBoolean(KEY_SHOW_COMMAND_BAR, true),
      showHeaderBadge = prefs.getBoolean(KEY_SHOW_HEADER_BADGE, true),
      showQuickNotesWidget = prefs.getBoolean(KEY_SHOW_QUICK_NOTES, true),
      showSwipeHandle = prefs.getBoolean(KEY_SHOW_SWIPE_HANDLE, true),
      showDockLabels = prefs.getBoolean(KEY_SHOW_DOCK_LABELS, true),
      showGreetingWidget = prefs.getBoolean(KEY_SHOW_GREETING, true),
      showGlanceWidget = prefs.getBoolean(KEY_SHOW_GLANCE, false),
      showWeatherWidget = prefs.getBoolean(KEY_SHOW_WEATHER, true),
      weatherCity = prefs.getString(KEY_WEATHER_CITY, "New Delhi").orEmpty(),
      weatherCelsius = prefs.getBoolean(KEY_WEATHER_CELSIUS, true),
      showQuickControls = prefs.getBoolean(KEY_SHOW_QUICK_CONTROLS, false),
      showHabitSuggestions = prefs.getBoolean(KEY_SHOW_HABIT_SUGGESTIONS, false),
      pinchToSettings = prefs.getBoolean(KEY_PINCH_TO_SETTINGS, true),
      useSystemWallpaper = prefs.getBoolean(KEY_USE_SYSTEM_WALLPAPER, true),
      multiPageHome = prefs.getBoolean(KEY_MULTI_PAGE_HOME, true),
      showHomeFolders = prefs.getBoolean(KEY_SHOW_HOME_FOLDERS, true),
      customWidgetText = prefs.getString(KEY_CUSTOM_WIDGET_TEXT, "").orEmpty(),
      userDisplayName = prefs.getString(KEY_USER_DISPLAY_NAME, "").orEmpty(),
      clock24Hour = prefs.getBoolean(KEY_CLOCK_24H, true),
      showClockSeconds = prefs.getBoolean(KEY_CLOCK_SECONDS, false),
      clockAlignment = AdiClockAlignment.entries.firstOrNull { it.name == clockAlignName } ?: AdiClockAlignment.LEFT,
      homeLayoutMode = AdiHomeLayout.entries.firstOrNull { it.name == homeLayoutName } ?: AdiHomeLayout.CLASSIC,
      layoutLocked = prefs.getBoolean(KEY_LAYOUT_LOCKED, false),
      maxDockApps = prefs.getInt(KEY_MAX_DOCK_APPS, 4).coerceIn(3, 6),
      showNotificationBadge = prefs.getBoolean(KEY_SHOW_NOTIF_BADGE, true),
      dailyLaunchLimit = prefs.getInt(KEY_DAILY_LAUNCH_LIMIT, 0).coerceIn(0, 500),
      accentTheme = AdiAccentTheme.entries.firstOrNull { it.name == accentThemeName } ?: AdiAccentTheme.AURORA,
      commandBarStyle = AdiBarStyle.entries.firstOrNull { it.name == barStyleName } ?: AdiBarStyle.PILL,
      animationSpeed = AdiAnimSpeed.entries.firstOrNull { it.name == animSpeedName } ?: AdiAnimSpeed.NORMAL,
      simpleMode = prefs.getBoolean(KEY_SIMPLE_MODE, false),
      lockClockStyle = AdiLockClockStyle.entries.firstOrNull { it.name == lockClockName } ?: AdiLockClockStyle.STACKED_DEPTH,
      lockWallpaperEffect = AdiLockWallpaperEffect.entries.firstOrNull { it.name == lockEffectName } ?: AdiLockWallpaperEffect.DEPTH_PARALLAX,
      lockShowWeather = prefs.getBoolean(KEY_LOCK_SHOW_WEATHER, true),
      lockShowBattery = prefs.getBoolean(KEY_LOCK_SHOW_BATTERY, true),
      lockShowNotifications = prefs.getBoolean(KEY_LOCK_SHOW_NOTIFS, true),
      lockShowShortcuts = prefs.getBoolean(KEY_LOCK_SHOW_SHORTCUTS, true),
      lockShowSeconds = prefs.getBoolean(KEY_LOCK_SHOW_SECONDS, false),
      lockDepthShadow = prefs.getBoolean(KEY_LOCK_DEPTH_SHADOW, true),
      showDrawerCategories = prefs.getBoolean(KEY_DRAWER_CATEGORIES, true),
      showDrawerScrubber = prefs.getBoolean(KEY_DRAWER_SCRUBBER, true),
      showDrawerLabels = prefs.getBoolean(KEY_DRAWER_LABELS, true),
      showDrawerSearch = prefs.getBoolean(KEY_DRAWER_SEARCH, true),
      drawerAutoLaunch = prefs.getBoolean(KEY_DRAWER_AUTO_LAUNCH, false),
      drawerColumns = prefs.getInt(KEY_DRAWER_COLUMNS, 0).coerceIn(0, 6),
      drawerSortOrder = AdiDrawerSort.entries.firstOrNull { it.name == drawerSortName } ?: AdiDrawerSort.A_Z,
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
      iconSize = AdiIconSize.entries.firstOrNull { it.name == iconSizeName } ?: AdiIconSize.MEDIUM,
      monochromeIcons = prefs.getBoolean(KEY_MONOCHROME_ICONS, false),
      doubleTapToLock = prefs.getBoolean(KEY_GESTURE_DOUBLE_TAP_LOCK, true),
      swipeDownNotifications = prefs.getBoolean(KEY_GESTURE_SWIPE_DOWN_NOTIF, true),
      geminiModel = AdiGeminiModel.entries.firstOrNull { it.name == modelName } ?: AdiGeminiModel.FLASH,
      aiMode = AdiAiMode.entries.firstOrNull { it.name == aiModeName } ?: AdiAiMode.MANAGED_PROXY,
      managedProxyUrl = prefs.getString(KEY_MANAGED_PROXY_URL, "").orEmpty(),
      ultraLowPowerMode = prefs.getBoolean(KEY_ULTRA_LOW_POWER, false),
      autoBatterySaver = prefs.getBoolean(KEY_AUTO_BATTERY_SAVER, true),
      batterySaverThreshold = prefs.getInt(KEY_BATTERY_SAVER_THRESHOLD, 25).coerceIn(10, 50),
      focusModeEnabled = prefs.getBoolean(KEY_FOCUS_MODE, false),
      voiceWakeEnabled = prefs.getBoolean(KEY_VOICE_WAKE, false),
      voiceRepliesEnabled = prefs.getBoolean(KEY_VOICE_REPLIES, false),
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
      .putBoolean(KEY_SHOW_COMMAND_BAR, config.showCommandBar)
      .putBoolean(KEY_SHOW_HEADER_BADGE, config.showHeaderBadge)
      .putBoolean(KEY_SHOW_QUICK_NOTES, config.showQuickNotesWidget)
      .putBoolean(KEY_SHOW_SWIPE_HANDLE, config.showSwipeHandle)
      .putBoolean(KEY_SHOW_DOCK_LABELS, config.showDockLabels)
      .putBoolean(KEY_SHOW_GREETING, config.showGreetingWidget)
      .putBoolean(KEY_SHOW_GLANCE, config.showGlanceWidget)
      .putBoolean(KEY_SHOW_WEATHER, config.showWeatherWidget)
      .putString(KEY_WEATHER_CITY, config.weatherCity.trim())
      .putBoolean(KEY_WEATHER_CELSIUS, config.weatherCelsius)
      .putBoolean(KEY_SHOW_QUICK_CONTROLS, config.showQuickControls)
      .putBoolean(KEY_SHOW_HABIT_SUGGESTIONS, config.showHabitSuggestions)
      .putBoolean(KEY_PINCH_TO_SETTINGS, config.pinchToSettings)
      .putBoolean(KEY_USE_SYSTEM_WALLPAPER, config.useSystemWallpaper)
      .putBoolean(KEY_MULTI_PAGE_HOME, config.multiPageHome)
      .putBoolean(KEY_SHOW_HOME_FOLDERS, config.showHomeFolders)
      .putString(KEY_CUSTOM_WIDGET_TEXT, config.customWidgetText.trim())
      .putString(KEY_USER_DISPLAY_NAME, config.userDisplayName.trim())
      .putBoolean(KEY_CLOCK_24H, config.clock24Hour)
      .putBoolean(KEY_CLOCK_SECONDS, config.showClockSeconds)
      .putString(KEY_CLOCK_ALIGN, config.clockAlignment.name)
      .putString(KEY_HOME_LAYOUT, config.homeLayoutMode.name)
      .putBoolean(KEY_LAYOUT_LOCKED, config.layoutLocked)
      .putInt(KEY_MAX_DOCK_APPS, config.maxDockApps.coerceIn(3, 6))
      .putBoolean(KEY_SHOW_NOTIF_BADGE, config.showNotificationBadge)
      .putInt(KEY_DAILY_LAUNCH_LIMIT, config.dailyLaunchLimit.coerceIn(0, 500))
      .putString(KEY_ACCENT_THEME, config.accentTheme.name)
      .putString(KEY_BAR_STYLE, config.commandBarStyle.name)
      .putString(KEY_ANIM_SPEED, config.animationSpeed.name)
      .putBoolean(KEY_SIMPLE_MODE, config.simpleMode)
      .putString(KEY_LOCK_CLOCK_STYLE, config.lockClockStyle.name)
      .putString(KEY_LOCK_WALLPAPER_EFFECT, config.lockWallpaperEffect.name)
      .putBoolean(KEY_LOCK_SHOW_WEATHER, config.lockShowWeather)
      .putBoolean(KEY_LOCK_SHOW_BATTERY, config.lockShowBattery)
      .putBoolean(KEY_LOCK_SHOW_NOTIFS, config.lockShowNotifications)
      .putBoolean(KEY_LOCK_SHOW_SHORTCUTS, config.lockShowShortcuts)
      .putBoolean(KEY_LOCK_SHOW_SECONDS, config.lockShowSeconds)
      .putBoolean(KEY_LOCK_DEPTH_SHADOW, config.lockDepthShadow)
      .putBoolean(KEY_DRAWER_CATEGORIES, config.showDrawerCategories)
      .putBoolean(KEY_DRAWER_SCRUBBER, config.showDrawerScrubber)
      .putBoolean(KEY_DRAWER_LABELS, config.showDrawerLabels)
      .putBoolean(KEY_DRAWER_SEARCH, config.showDrawerSearch)
      .putBoolean(KEY_DRAWER_AUTO_LAUNCH, config.drawerAutoLaunch)
      .putInt(KEY_DRAWER_COLUMNS, config.drawerColumns.coerceIn(0, 6))
      .putString(KEY_DRAWER_SORT, config.drawerSortOrder.name)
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
      .putString(KEY_ICON_SIZE, config.iconSize.name)
      .putBoolean(KEY_MONOCHROME_ICONS, config.monochromeIcons)
      .putBoolean(KEY_GESTURE_DOUBLE_TAP_LOCK, config.doubleTapToLock)
      .putBoolean(KEY_GESTURE_SWIPE_DOWN_NOTIF, config.swipeDownNotifications)
      .putString(KEY_GEMINI_MODEL, config.geminiModel.name)
      .putString(KEY_AI_MODE, config.aiMode.name)
      .putString(KEY_MANAGED_PROXY_URL, config.managedProxyUrl.trim())
      .putBoolean(KEY_ULTRA_LOW_POWER, config.ultraLowPowerMode)
      .putBoolean(KEY_AUTO_BATTERY_SAVER, config.autoBatterySaver)
      .putInt(KEY_BATTERY_SAVER_THRESHOLD, config.batterySaverThreshold.coerceIn(10, 50))
      .putBoolean(KEY_FOCUS_MODE, config.focusModeEnabled)
      .putBoolean(KEY_VOICE_WAKE, config.voiceWakeEnabled)
      .putBoolean(KEY_VOICE_REPLIES, config.voiceRepliesEnabled)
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
    private const val KEY_SHOW_COMMAND_BAR = "show_command_bar"
    private const val KEY_SHOW_HEADER_BADGE = "show_header_badge"
    private const val KEY_SHOW_QUICK_NOTES = "show_quick_notes"
    private const val KEY_SHOW_SWIPE_HANDLE = "show_swipe_handle"
    private const val KEY_SHOW_DOCK_LABELS = "show_dock_labels"
    private const val KEY_SHOW_GREETING = "show_greeting"
    private const val KEY_SHOW_GLANCE = "show_glance"
    private const val KEY_SHOW_WEATHER = "show_weather"
    private const val KEY_WEATHER_CITY = "weather_city"
    private const val KEY_WEATHER_CELSIUS = "weather_celsius"
    private const val KEY_SHOW_QUICK_CONTROLS = "show_quick_controls"
    private const val KEY_SHOW_HABIT_SUGGESTIONS = "show_habit_suggestions"
    private const val KEY_PINCH_TO_SETTINGS = "pinch_to_settings"
    private const val KEY_USE_SYSTEM_WALLPAPER = "use_system_wallpaper"
    private const val KEY_MULTI_PAGE_HOME = "multi_page_home"
    private const val KEY_SHOW_HOME_FOLDERS = "show_home_folders"
    private const val KEY_CUSTOM_WIDGET_TEXT = "custom_widget_text"
    private const val KEY_USER_DISPLAY_NAME = "user_display_name"
    private const val KEY_CLOCK_24H = "clock_24h"
    private const val KEY_CLOCK_SECONDS = "clock_seconds"
    private const val KEY_CLOCK_ALIGN = "clock_alignment"
    private const val KEY_HOME_LAYOUT = "home_layout"
    private const val KEY_LAYOUT_LOCKED = "layout_locked"
    private const val KEY_MAX_DOCK_APPS = "max_dock_apps"
    private const val KEY_SHOW_NOTIF_BADGE = "show_notif_badge"
    private const val KEY_DAILY_LAUNCH_LIMIT = "daily_launch_limit"
    private const val KEY_ACCENT_THEME = "accent_theme"
    private const val KEY_BAR_STYLE = "command_bar_style"
    private const val KEY_ANIM_SPEED = "animation_speed"
    private const val KEY_SIMPLE_MODE = "simple_mode"
    private const val KEY_LOCK_CLOCK_STYLE = "lock_clock_style"
    private const val KEY_LOCK_WALLPAPER_EFFECT = "lock_wallpaper_effect"
    private const val KEY_LOCK_SHOW_WEATHER = "lock_show_weather"
    private const val KEY_LOCK_SHOW_BATTERY = "lock_show_battery"
    private const val KEY_LOCK_SHOW_NOTIFS = "lock_show_notifs"
    private const val KEY_LOCK_SHOW_SHORTCUTS = "lock_show_shortcuts"
    private const val KEY_LOCK_SHOW_SECONDS = "lock_show_seconds"
    private const val KEY_LOCK_DEPTH_SHADOW = "lock_depth_shadow"
    private const val KEY_DRAWER_CATEGORIES = "drawer_categories"
    private const val KEY_DRAWER_SCRUBBER = "drawer_scrubber"
    private const val KEY_DRAWER_LABELS = "drawer_labels"
    private const val KEY_DRAWER_SEARCH = "drawer_search"
    private const val KEY_DRAWER_AUTO_LAUNCH = "drawer_auto_launch"
    private const val KEY_DRAWER_COLUMNS = "drawer_columns"
    private const val KEY_DRAWER_SORT = "drawer_sort"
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
    private const val KEY_ICON_SIZE = "icon_size"
    private const val KEY_MONOCHROME_ICONS = "monochrome_icons"
    private const val KEY_GESTURE_DOUBLE_TAP_LOCK = "gesture_double_tap_lock"
    private const val KEY_GESTURE_SWIPE_DOWN_NOTIF = "gesture_swipe_down_notif"
    private const val KEY_GEMINI_MODEL = "gemini_model"
    private const val KEY_AI_MODE = "ai_mode"
    private const val KEY_MANAGED_PROXY_URL = "managed_proxy_url"
    private const val KEY_ULTRA_LOW_POWER = "ultra_low_power"
    private const val KEY_AUTO_BATTERY_SAVER = "auto_battery_saver"
    private const val KEY_BATTERY_SAVER_THRESHOLD = "battery_saver_threshold"
    private const val KEY_FOCUS_MODE = "focus_mode"
    private const val KEY_VOICE_WAKE = "voice_wake_enabled"
    private const val KEY_VOICE_REPLIES = "voice_replies_enabled"
    private const val KEY_WELCOME_SEEN = "welcome_seen"
    private const val KEY_TUTORIAL_DONE = "tutorial_completed"
  }
}
