package com.aioperatingsys.adi.ui.main

import android.Manifest
import android.app.Application
import android.content.BroadcastReceiver
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aioperatingsys.adi.agent.accessibility.AdiAccessibilityService
import com.aioperatingsys.adi.agent.intent.ActionExecutionResult
import com.aioperatingsys.adi.agent.intent.IntentExecutor
import com.aioperatingsys.adi.agent.notifications.AdiNotificationListenerService
import com.aioperatingsys.adi.agent.notifications.NotificationPeek
import com.aioperatingsys.adi.agent.orchestrator.AgentOrchestrator
import com.aioperatingsys.adi.agent.orchestrator.OrchestratorState
import com.aioperatingsys.adi.ai.cloud.GeminiClient
import com.aioperatingsys.adi.ai.local.LocalIntentRouter
import com.aioperatingsys.adi.ai.local.LocalRouteResult
import com.aioperatingsys.adi.ai.voice.AdiTtsManager
import com.aioperatingsys.adi.data.apps.AppInfo
import com.aioperatingsys.adi.data.apps.AppRepository
import com.aioperatingsys.adi.data.contacts.ContactInfo
import com.aioperatingsys.adi.data.contacts.ContactRepository
import com.aioperatingsys.adi.data.memory.AdiMemoryStore
import com.aioperatingsys.adi.data.prefs.AdiAiMode
import com.aioperatingsys.adi.data.prefs.LauncherCustomization
import com.aioperatingsys.adi.data.prefs.LauncherPrefsStore
import com.aioperatingsys.adi.data.prefs.SecureKeyStore
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LauncherUiState(
  val prompt: String = "",
  val drawerQuery: String = "",
  val installedApps: List<AppInfo> = emptyList(),
  val pinnedPackages: Set<String> = emptySet(),
  val hiddenPackages: Set<String> = emptySet(),
  val localMatches: List<AppInfo> = emptyList(),
  val contactMatches: List<ContactInfo> = emptyList(),
  val statusMessage: String? = null,
  val orchestratorState: OrchestratorState = OrchestratorState.Idle,
  val isAccessibilityEnabled: Boolean = false,
  val isOverlayGranted: Boolean = false,
  val isDefaultLauncher: Boolean = false,
  val isNotificationAccessGranted: Boolean = false,
  val isContactsGranted: Boolean = false,
  val isVoiceGranted: Boolean = false,
  val hasGeminiKey: Boolean = false,
  val geminiApiKeyDraft: String = "",
  val detectedClipboardKey: String? = null,
  val hasProxyToken: Boolean = false,
  val proxyTokenDraft: String = "",
  val quickCalcPreview: String? = null,
  val quickNotes: List<String> = emptyList(),
  val todayLaunchCount: Int = 0,
  val batteryPercent: Int = 100,
  val isCharging: Boolean = false,
  val notifications: List<NotificationPeek> = emptyList(),
  val recentPrompts: List<String> = emptyList(),
  val customization: LauncherCustomization = LauncherCustomization(),
) {
  val visibleApps: List<AppInfo>
    get() = installedApps.filterNot { it.packageName in hiddenPackages }

  val quickApps: List<AppInfo>
    get() {
      val maxCount = customization.maxDockApps.coerceIn(3, 6)
      val pinned = visibleApps.filter { it.packageName in pinnedPackages }.take(maxCount)
      return pinned.ifEmpty { visibleApps.take(maxCount) }
    }

  val isLowPowerActive: Boolean
    get() = customization.ultraLowPowerMode ||
      (customization.autoBatterySaver && !isCharging && batteryPercent <= customization.batterySaverThreshold)

  val isAiReady: Boolean
    get() = when (customization.aiMode) {
      AdiAiMode.MANAGED_PROXY -> customization.isProxyConfigured
      AdiAiMode.BYOK -> hasGeminiKey
    }
}

class MainScreenViewModel(application: Application) : AndroidViewModel(application) {

  private val appRepository = AppRepository(application)
  private val contactRepository = ContactRepository(application)
  private val localRouter = LocalIntentRouter()
  private val intentExecutor = IntentExecutor(application, appRepository)
  private val orchestrator = AgentOrchestrator(application, GeminiClient(), intentExecutor)
  private val ttsManager = AdiTtsManager(application)
  private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val memoryStore = AdiMemoryStore(prefs)
  private val prefsStore = LauncherPrefsStore(prefs)
  private val secureKeyStore = SecureKeyStore(prefs)

  private val _prompt = MutableStateFlow("")
  private val _drawerQuery = MutableStateFlow("")
  private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
  private val _contacts = MutableStateFlow<List<ContactInfo>>(emptyList())
  private val _pinnedPackages = MutableStateFlow(
    prefs.getStringSet(KEY_PINNED_PACKAGES, emptySet()).orEmpty().toSet(),
  )
  private val _hiddenPackages = MutableStateFlow(
    prefs.getStringSet(KEY_HIDDEN_PACKAGES, emptySet()).orEmpty().toSet(),
  )
  private val _appAliases = MutableStateFlow(loadAppAliases())
  private val _statusMessage = MutableStateFlow<String?>(null)
  private val _permissionsState = MutableStateFlow(readPermissionsState())
  private val _geminiKeyDraft = MutableStateFlow(secureKeyStore.loadApiKey())
  private val _detectedClipboardKey = MutableStateFlow<String?>(null)
  private val _proxyTokenDraft = MutableStateFlow(secureKeyStore.loadProxyToken())
  private val _batteryState = MutableStateFlow(readBatteryState())
  private val _customization = MutableStateFlow(prefsStore.load())
  private val _recentPrompts = MutableStateFlow(loadRecentPrompts())
  private val _quickNotes = MutableStateFlow(loadQuickNotes())
  private val _todayLaunchCount = MutableStateFlow(loadTodayLaunchCount())
  private val _openSettingsEvent = MutableStateFlow(false)
  val openSettingsEvent: StateFlow<Boolean> = _openSettingsEvent
  private val _openLockScreenEvent = MutableStateFlow(false)
  val openLockScreenEvent: StateFlow<Boolean> = _openLockScreenEvent

  private val geminiKeyFlow = combine(_geminiKeyDraft, _detectedClipboardKey, _proxyTokenDraft) { draft, detected, token ->
    Triple(draft, detected, token)
  }

  private val extrasFlow = combine(_quickNotes, _todayLaunchCount, _appAliases) { notes, launches, aliases ->
    Triple(notes, launches, aliases)
  }

  private val baseFlows = combine(
    _prompt,
    _drawerQuery,
    _apps,
    _pinnedPackages,
    _statusMessage,
    AdiAccessibilityService.isConnected,
    _permissionsState,
    geminiKeyFlow,
  ) { values ->
    @Suppress("UNCHECKED_CAST")
    val keyTriple = values[7] as Triple<String, String?, String>
    @Suppress("UNCHECKED_CAST")
    BaseSnapshot(
      prompt = values[0] as String,
      drawerQuery = values[1] as String,
      apps = values[2] as List<AppInfo>,
      pinned = values[3] as Set<String>,
      status = values[4] as String?,
      a11yConnected = values[5] as Boolean,
      perms = values[6] as PermissionsSnapshot,
      keyDraft = keyTriple.first,
      detectedClipboardKey = keyTriple.second,
      proxyTokenDraft = keyTriple.third,
    )
  }

  val uiState: StateFlow<LauncherUiState> = combine(
    baseFlows,
    orchestrator.state,
    _batteryState,
    _customization,
    AdiNotificationListenerService.isConnected,
    AdiNotificationListenerService.notifications,
    _recentPrompts,
    _contacts,
    combine(_hiddenPackages, extrasFlow) { hidden, extras -> hidden to extras },
  ) { values ->
    val base = values[0] as BaseSnapshot
    val orchState = values[1] as OrchestratorState
    val battery = values[2] as BatterySnapshot
    val customization = values[3] as LauncherCustomization
    val notifConnected = values[4] as Boolean
    @Suppress("UNCHECKED_CAST")
    val notifs = values[5] as List<NotificationPeek>
    @Suppress("UNCHECKED_CAST")
    val recents = values[6] as List<String>
    @Suppress("UNCHECKED_CAST")
    val contacts = values[7] as List<ContactInfo>
    @Suppress("UNCHECKED_CAST")
    val hiddenAndExtras = values[8] as Pair<Set<String>, Triple<List<String>, Int, Map<String, String>>>
    val hidden = hiddenAndExtras.first
    val quickNotes = hiddenAndExtras.second.first
    val todayLaunches = hiddenAndExtras.second.second
    val aliases = hiddenAndExtras.second.third

    val aliasedApps = base.apps.map { app ->
      val alias = aliases[app.packageName]
      if (!alias.isNullOrBlank()) app.copy(label = alias) else app
    }
    val visible = aliasedApps.filterNot { it.packageName in hidden }
    val calcPreview = localRouter.evaluateQuickMath(base.prompt)
      ?: localRouter.evaluateUnitConversion(base.prompt)

    LauncherUiState(
      prompt = base.prompt,
      drawerQuery = base.drawerQuery,
      installedApps = aliasedApps,
      pinnedPackages = base.pinned,
      hiddenPackages = hidden,
      localMatches = localRouter.matchSuggestions(base.prompt, visible, limit = 5),
      contactMatches = localRouter.matchContacts(base.prompt, contacts, limit = 3),
      statusMessage = base.status,
      orchestratorState = orchState,
      isAccessibilityEnabled = base.a11yConnected,
      isOverlayGranted = base.perms.overlayGranted,
      isDefaultLauncher = base.perms.isDefaultLauncher,
      isNotificationAccessGranted = notifConnected,
      isContactsGranted = contactRepository.hasPermission(),
      isVoiceGranted = hasVoicePermission(),
      hasGeminiKey = base.keyDraft.isNotBlank(),
      geminiApiKeyDraft = base.keyDraft,
      detectedClipboardKey = base.detectedClipboardKey,
      hasProxyToken = base.proxyTokenDraft.isNotBlank(),
      proxyTokenDraft = base.proxyTokenDraft,
      quickCalcPreview = calcPreview,
      quickNotes = quickNotes,
      todayLaunchCount = todayLaunches,
      batteryPercent = battery.percent,
      isCharging = battery.isCharging,
      notifications = notifs,
      recentPrompts = recents,
      customization = customization,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = LauncherUiState(),
  )

  private val packageReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
      if (intent?.action == Intent.ACTION_PACKAGE_ADDED || intent?.action == Intent.ACTION_PACKAGE_REMOVED) {
        refreshApps()
      }
    }
  }

  init {
    val pkgFilter = IntentFilter().apply {
      addAction(Intent.ACTION_PACKAGE_ADDED)
      addAction(Intent.ACTION_PACKAGE_REMOVED)
      addDataScheme("package")
    }
    application.registerReceiver(packageReceiver, pkgFilter)
    refreshApps()
    refreshContacts()
    refreshPermissions()
    refreshBattery()
  }

  override fun onCleared() {
    super.onCleared()
    ttsManager.shutdown()
    runCatching { getApplication<Application>().unregisterReceiver(packageReceiver) }
  }

  fun refreshApps() {
    viewModelScope.launch {
      _apps.value = appRepository.loadInstalledApps()
    }
  }

  fun refreshContacts() {
    viewModelScope.launch {
      _contacts.value = contactRepository.loadContacts()
    }
  }

  fun refreshPermissions() {
    _permissionsState.value = readPermissionsState()
  }

  fun refreshBattery() {
    _batteryState.value = readBatteryState()
  }

  fun updateCustomization(transform: (LauncherCustomization) -> LauncherCustomization) {
    val updated = transform(_customization.value)
    _customization.value = updated
    prefsStore.save(updated)
  }

  fun reloadFromPrefs() {
    _customization.value = prefsStore.load()
    _geminiKeyDraft.value = secureKeyStore.loadApiKey()
    _proxyTokenDraft.value = secureKeyStore.loadProxyToken()
    _hiddenPackages.value = prefs.getStringSet(KEY_HIDDEN_PACKAGES, emptySet()).orEmpty().toSet()
    _quickNotes.value = loadQuickNotes()
    _recentPrompts.value = loadRecentPrompts()
    _todayLaunchCount.value = loadTodayLaunchCount()
  }

  fun consumeOpenSettingsEvent() {
    _openSettingsEvent.value = false
  }

  fun consumeOpenLockScreenEvent() {
    _openLockScreenEvent.value = false
  }

  fun onProxyTokenDraftChange(value: String) {
    _proxyTokenDraft.value = value
  }

  fun saveProxyToken() {
    val trimmed = _proxyTokenDraft.value.trim()
    secureKeyStore.saveProxyToken(trimmed)
    _proxyTokenDraft.value = trimmed
    _statusMessage.value = if (trimmed.isNotEmpty()) {
      "Managed proxy token encrypted & saved."
    } else {
      "Managed proxy token cleared."
    }
  }

  fun addQuickNote(text: String) {
    val cleaned = text.trim()
    if (cleaned.isEmpty()) return
    val updated = (listOf(cleaned) + _quickNotes.value).take(10)
    _quickNotes.value = updated
    prefs.edit().putString(KEY_QUICK_NOTES, updated.joinToString("\n")).apply()
    _statusMessage.value = "Saved note: $cleaned"
  }

  fun deleteQuickNote(note: String) {
    val updated = _quickNotes.value.filterNot { it == note }
    _quickNotes.value = updated
    prefs.edit().putString(KEY_QUICK_NOTES, updated.joinToString("\n")).apply()
  }

  fun clearQuickNotes() {
    _quickNotes.value = emptyList()
    prefs.edit().remove(KEY_QUICK_NOTES).apply()
  }

  fun onPromptChange(value: String) {
    _prompt.value = value
  }

  fun onDrawerQueryChange(value: String) {
    _drawerQuery.value = value
  }

  fun onGeminiKeyDraftChange(value: String) {
    _geminiKeyDraft.value = value
  }

  fun togglePinApp(app: AppInfo) {
    if (_customization.value.layoutLocked) {
      _statusMessage.value = "Home layout is locked. Unlock it in Adi Settings → Home."
      return
    }
    val maxPins = _customization.value.maxDockApps.coerceIn(3, 6)
    val current = _pinnedPackages.value.toMutableSet()
    val added = if (app.packageName in current) {
      current.remove(app.packageName)
      false
    } else {
      if (current.size >= maxPins) {
        _statusMessage.value = "Up to $maxPins apps can be pinned. Increase Dock Size in Adi Settings."
        return
      }
      current.add(app.packageName)
      true
    }
    _pinnedPackages.value = current
    prefs.edit().putStringSet(KEY_PINNED_PACKAGES, current).apply()
    _statusMessage.value = if (added) "Pinned ${app.label}" else "Unpinned ${app.label}"
  }

  fun saveGeminiKey() {
    val hadKey = secureKeyStore.loadApiKey().isNotBlank()
    val trimmed = _geminiKeyDraft.value.trim()
    secureKeyStore.saveApiKey(trimmed)
    _geminiKeyDraft.value = trimmed
    if (trimmed.isNotEmpty()) {
      _detectedClipboardKey.value = null
    }
    _statusMessage.value = when {
      trimmed.isNotEmpty() -> "Gemini API key encrypted & saved."
      hadKey -> "Gemini API key cleared."
      else -> null
    }
  }

  fun checkClipboardForGeminiKey() {
    val savedKey = secureKeyStore.loadApiKey()
    if (savedKey.isNotBlank()) {
      _detectedClipboardKey.value = null
      return
    }
    val clipboard = getApplication<Application>()
      .getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
      ?: return
    val clipText = runCatching {
      clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(getApplication())?.toString()
    }.getOrNull()
    val candidate = extractGeminiKey(clipText)
    if (candidate != null && candidate != savedKey) {
      _detectedClipboardKey.value = candidate
    }
  }

  fun applyDetectedClipboardKey() {
    val candidate = _detectedClipboardKey.value ?: return
    secureKeyStore.saveApiKey(candidate)
    _geminiKeyDraft.value = candidate
    _detectedClipboardKey.value = null
    _statusMessage.value = "Gemini API key auto-detected, encrypted & saved."
  }

  fun dismissDetectedClipboardKey() {
    _detectedClipboardKey.value = null
  }

  fun toggleHideApp(app: AppInfo) {
    if (_customization.value.layoutLocked) {
      _statusMessage.value = "Home layout is locked. Unlock it in Adi Settings → Home."
      return
    }
    val current = _hiddenPackages.value.toMutableSet()
    val hidden = if (app.packageName in current) {
      current.remove(app.packageName)
      false
    } else {
      current.add(app.packageName)
      true
    }
    _hiddenPackages.value = current
    prefs.edit().putStringSet(KEY_HIDDEN_PACKAGES, current).apply()
    _statusMessage.value = if (hidden) "Hid ${app.label} from drawer" else "Unhid ${app.label}"
  }

  fun unhideAllApps() {
    _hiddenPackages.value = emptySet()
    prefs.edit().remove(KEY_HIDDEN_PACKAGES).apply()
    _statusMessage.value = "All hidden apps restored."
  }

  fun openAppInfo(packageName: String) {
    val intent = Intent(
      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
      Uri.parse("package:$packageName"),
    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    intentExecutor.launchIntent(intent)
  }

  fun uninstallApp(packageName: String) {
    val intent = Intent(
      Intent.ACTION_DELETE,
      Uri.parse("package:$packageName"),
    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    intentExecutor.launchIntent(intent)
  }

  fun openWallpaperPicker() {
    val intent = Intent(Intent.ACTION_SET_WALLPAPER).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    intentExecutor.launchIntent(Intent.createChooser(intent, "Choose Wallpaper").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    })
  }

  fun lockScreenWithGesture(): Boolean {
    if (!_customization.value.doubleTapToLock) return true
    val locked = AdiAccessibilityService.instance?.lockScreen() ?: false
    return locked
  }

  fun openNotificationsWithGesture() {
    if (!_customization.value.swipeDownNotifications) return
    AdiAccessibilityService.instance?.openNotificationShade()
  }

  fun dismissNotification(key: String) {
    AdiNotificationListenerService.dismissNotification(key)
  }

  fun launchApp(app: AppInfo) {
    val launched = appRepository.launchApp(app.packageName, app.activityName)
    if (launched) {
      incrementTodayLaunchCount()
    }
    val limit = _customization.value.dailyLaunchLimit
    val countNow = _todayLaunchCount.value
    _statusMessage.value = when {
      !launched -> "Could not launch ${app.label}"
      limit > 0 && countNow > limit -> "Launched ${app.label} • Daily limit reached ($countNow/$limit)"
      else -> "Launched ${app.label}"
    }
    _prompt.value = ""
  }

  fun submitPrompt(overridePrompt: String? = null) {
    val rawInput = (overridePrompt ?: _prompt.value).trim()
    if (rawInput.isEmpty()) return
    // Expand user-controlled on-device memory shortcuts before routing/cloud calls
    val savedShortcut = memoryStore.get(rawInput)?.value
    val current = savedShortcut ?: rawInput
    _statusMessage.value = null
    recordRecentPrompt(rawInput)

    when (val result = localRouter.route(current, _apps.value, _contacts.value)) {
      is LocalRouteResult.LaunchApp -> {
        launchApp(result.app)
      }
      is LocalRouteResult.SystemIntent -> {
        val intent = Intent(result.action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        val started = intentExecutor.launchIntent(intent)
        _statusMessage.value = if (started) {
          "Opened ${result.title}"
        } else {
          "Could not open ${result.title}"
        }
        _prompt.value = ""
      }
      is LocalRouteResult.SetAlarm -> applyLocalResult(intentExecutor.setAlarm(result.hour, result.minute))
      is LocalRouteResult.SearchYouTube -> applyLocalResult(intentExecutor.searchYouTube(result.query))
      is LocalRouteResult.NavigateMaps -> applyLocalResult(intentExecutor.navigateMaps(result.destination))
      is LocalRouteResult.WebSearch -> applyLocalResult(intentExecutor.searchWeb(result.query))
      is LocalRouteResult.DialContact -> applyLocalResult(intentExecutor.dialNumber(result.contact.phoneNumber))
      is LocalRouteResult.SaveNote -> {
        addQuickNote(result.text)
        _prompt.value = ""
      }
      is LocalRouteResult.QuickCalc -> {
        _statusMessage.value = "${result.expression} = ${result.result}"
        _prompt.value = ""
      }
      is LocalRouteResult.ToggleFocusMode -> {
        updateCustomization { it.copy(focusModeEnabled = result.enabled) }
        _statusMessage.value = if (result.enabled) "Focus Mode enabled" else "Focus Mode disabled"
        _prompt.value = ""
      }
      is LocalRouteResult.ToggleBatterySaver -> {
        updateCustomization { it.copy(ultraLowPowerMode = result.enabled) }
        val msg = if (result.enabled) "Ultra-Low Power Mode enabled" else "Normal power restored"
        _statusMessage.value = msg
        maybeSpeak(msg)
        _prompt.value = ""
      }
      is LocalRouteResult.RunRoutine -> {
        when (result.name) {
          "good_night" -> {
            updateCustomization { it.copy(focusModeEnabled = true, ultraLowPowerMode = true) }
            val msg = "Good night routine: Focus & OLED Eco mode on."
            _statusMessage.value = msg
            maybeSpeak(msg)
          }
          "work_mode" -> {
            updateCustomization { it.copy(focusModeEnabled = true) }
            val msg = "Work mode: Focus enabled."
            _statusMessage.value = msg
            maybeSpeak(msg)
          }
          else -> {
            updateCustomization { it.copy(focusModeEnabled = false, ultraLowPowerMode = false) }
            val msg = "Normal mode restored."
            _statusMessage.value = msg
            maybeSpeak(msg)
          }
        }
        _prompt.value = ""
      }
      is LocalRouteResult.SetAccentTheme -> {
        val theme = com.aioperatingsys.adi.data.prefs.AdiAccentTheme.entries
          .firstOrNull { it.name == result.themeName } ?: com.aioperatingsys.adi.data.prefs.AdiAccentTheme.AURORA
        updateCustomization { it.copy(accentTheme = theme) }
        val msg = "Theme switched to ${theme.label}"
        _statusMessage.value = msg
        maybeSpeak(msg)
        _prompt.value = ""
      }
      is LocalRouteResult.ToggleFlashlight -> {
        val ok = toggleDeviceFlashlight(result.enabled)
        val msg = when {
          ok && result.enabled -> "Flashlight turned on"
          ok -> "Flashlight turned off"
          else -> "Flashlight unavailable on this device"
        }
        _statusMessage.value = msg
        maybeSpeak(msg)
        _prompt.value = ""
      }
      is LocalRouteResult.AdjustVolume -> {
        val msg = adjustDeviceVolume(result.action)
        _statusMessage.value = msg
        _prompt.value = ""
      }
      is LocalRouteResult.Compound -> {
        val summaries = result.steps.map { step -> executeCompoundSubStep(step) }
        val msg = "Done: ${summaries.joinToString(" → ")}"
        _statusMessage.value = msg
        maybeSpeak(msg)
        _prompt.value = ""
      }
      LocalRouteResult.OpenAdiLockScreen -> {
        _prompt.value = ""
        _openLockScreenEvent.value = true
      }
      LocalRouteResult.OpenAdiSettings -> {
        _prompt.value = ""
        _openSettingsEvent.value = true
      }
      is LocalRouteResult.EscalateToCloud -> {
        val cfg = _customization.value
        val useProxy = cfg.aiMode == AdiAiMode.MANAGED_PROXY
        val proxyUrl = cfg.effectiveProxyUrl
        val apiKey = secureKeyStore.loadApiKey()
        val proxyToken = secureKeyStore.loadProxyToken()

        if (useProxy && !cfg.isProxyConfigured) {
          _statusMessage.value = "Managed AI server isn't linked yet. Add proxy URL in Adi Settings or switch to Manual Key."
          return
        }
        if (!useProxy && apiKey.isEmpty()) {
          _statusMessage.value = "Add your Gemini API key or enable Managed AI (Zero-Key) in Adi Settings."
          return
        }
        _prompt.value = ""
        viewModelScope.launch {
          orchestrator.runPrompt(
            apiKey = apiKey,
            prompt = result.prompt,
            installedApps = _apps.value,
            confirmAllActions = cfg.confirmAllActions,
            modelId = cfg.geminiModel.modelId,
            proxyUrl = proxyUrl,
            proxyToken = proxyToken,
            useProxy = useProxy,
          )
        }
      }
    }
  }

  private fun maybeSpeak(text: String) {
    if (_customization.value.voiceRepliesEnabled) {
      ttsManager.speak(text)
    }
  }

  private fun applyLocalResult(result: ActionExecutionResult) {
    _statusMessage.value = when (result) {
      is ActionExecutionResult.Success -> result.message
      is ActionExecutionResult.Failure -> result.message
      is ActionExecutionResult.NeedsPermission -> {
        intentExecutor.launchIntent(result.settingsIntent)
        result.message
      }
    }
    _prompt.value = ""
  }

  fun confirmPendingStep() {
    viewModelScope.launch {
      orchestrator.confirmPendingStep()
    }
  }

  fun cancelExecution() {
    orchestrator.cancelExecution()
  }

  fun clearStatus() {
    _statusMessage.value = null
    orchestrator.resetToIdle()
  }

  fun setStatus(message: String) {
    _statusMessage.value = message
  }

  fun renameApp(app: AppInfo, newLabel: String) {
    val cleaned = newLabel.trim()
    val updated = _appAliases.value.toMutableMap()
    if (cleaned.isEmpty()) {
      updated.remove(app.packageName)
    } else {
      updated[app.packageName] = cleaned.take(30)
    }
    _appAliases.value = updated
    saveAppAliases(updated)
    _statusMessage.value = if (cleaned.isEmpty()) "Reset app name" else "Renamed to $cleaned"
  }

  private fun loadAppAliases(): Map<String, String> {
    val raw = prefs.getString(KEY_APP_ALIASES, null) ?: return emptyMap()
    return runCatching {
      val obj = org.json.JSONObject(raw)
      buildMap {
        val keys = obj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val v = obj.optString(k, "").trim()
          if (v.isNotEmpty()) put(k, v)
        }
      }
    }.getOrDefault(emptyMap())
  }

  private fun saveAppAliases(map: Map<String, String>) {
    val obj = org.json.JSONObject()
    map.forEach { (k, v) -> obj.put(k, v) }
    prefs.edit().putString(KEY_APP_ALIASES, obj.toString()).apply()
  }

  private fun hasVoicePermission(): Boolean {
    return ContextCompat.checkSelfPermission(
      getApplication(),
      Manifest.permission.RECORD_AUDIO,
    ) == PackageManager.PERMISSION_GRANTED
  }

  private fun readPermissionsState(): PermissionsSnapshot {
    val context = getApplication<Application>()
    val overlayGranted = Settings.canDrawOverlays(context)
    val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val defaultHomePkg = context.packageManager
      .resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
      ?.activityInfo
      ?.packageName
    return PermissionsSnapshot(
      overlayGranted = overlayGranted,
      isDefaultLauncher = defaultHomePkg == context.packageName,
    )
  }

  private fun readBatteryState(): BatterySnapshot {
    val context = getApplication<Application>()
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val percent = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 100
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
      status == BatteryManager.BATTERY_STATUS_FULL
    return BatterySnapshot(percent = percent, isCharging = charging)
  }

  fun dialContact(contact: ContactInfo) {
    applyLocalResult(intentExecutor.dialNumber(contact.phoneNumber))
  }

  fun openNotificationApp(packageName: String) {
    appRepository.launchApp(packageName)
  }

  private fun recordRecentPrompt(prompt: String) {
    val updated = (listOf(prompt) + _recentPrompts.value.filterNot { it.equals(prompt, ignoreCase = true) })
      .take(6)
    _recentPrompts.value = updated
    prefs.edit().putString(KEY_RECENT_PROMPTS, updated.joinToString("\n")).apply()
  }

  private fun loadRecentPrompts(): List<String> {
    return prefs.getString(KEY_RECENT_PROMPTS, "")
      .orEmpty()
      .split("\n")
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .take(6)
  }

  private fun loadQuickNotes(): List<String> {
    return prefs.getString(KEY_QUICK_NOTES, "")
      .orEmpty()
      .split("\n")
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .take(10)
  }

  private fun todayKey(): String = "${KEY_LAUNCH_COUNT_PREFIX}_${LocalDate.now()}"

  private fun toggleDeviceFlashlight(enabled: Boolean): Boolean {
    return runCatching {
      val camMgr = getApplication<Application>().getSystemService(Context.CAMERA_SERVICE) as? android.hardware.camera2.CameraManager
        ?: return false
      val camId = camMgr.cameraIdList.firstOrNull { id ->
        val chars = camMgr.getCameraCharacteristics(id)
        chars.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
          chars.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING) ==
          android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK
      } ?: return false
      camMgr.setTorchMode(camId, enabled)
      true
    }.getOrDefault(false)
  }

  private fun adjustDeviceVolume(action: String): String {
    return runCatching {
      val audio = getApplication<Application>().getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
        ?: return "Audio controls unavailable"
      when (action) {
        "up" -> {
          audio.adjustStreamVolume(
            android.media.AudioManager.STREAM_MUSIC,
            android.media.AudioManager.ADJUST_RAISE,
            android.media.AudioManager.FLAG_SHOW_UI,
          )
          "Volume raised"
        }
        "down" -> {
          audio.adjustStreamVolume(
            android.media.AudioManager.STREAM_MUSIC,
            android.media.AudioManager.ADJUST_LOWER,
            android.media.AudioManager.FLAG_SHOW_UI,
          )
          "Volume lowered"
        }
        "mute" -> {
          audio.adjustStreamVolume(
            android.media.AudioManager.STREAM_MUSIC,
            android.media.AudioManager.ADJUST_MUTE,
            android.media.AudioManager.FLAG_SHOW_UI,
          )
          "Media muted"
        }
        "max" -> {
          val max = audio.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
          audio.setStreamVolume(
            android.media.AudioManager.STREAM_MUSIC,
            max,
            android.media.AudioManager.FLAG_SHOW_UI,
          )
          "Volume set to max"
        }
        else -> "Volume updated"
      }
    }.getOrDefault("Could not adjust volume")
  }

  private fun executeCompoundSubStep(step: LocalRouteResult): String = when (step) {
    is LocalRouteResult.LaunchApp -> {
      launchApp(step.app)
      "Opened ${step.app.label}"
    }
    is LocalRouteResult.SystemIntent -> {
      intentExecutor.launchIntent(Intent(step.action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
      "Opened ${step.title}"
    }
    is LocalRouteResult.SetAlarm -> {
      intentExecutor.setAlarm(step.hour, step.minute)
      "Alarm ${step.hour}:${step.minute.toString().padStart(2, '0')}"
    }
    is LocalRouteResult.SearchYouTube -> {
      intentExecutor.searchYouTube(step.query)
      "YouTube '${step.query}'"
    }
    is LocalRouteResult.NavigateMaps -> {
      intentExecutor.navigateMaps(step.destination)
      "Maps to ${step.destination}"
    }
    is LocalRouteResult.WebSearch -> {
      intentExecutor.searchWeb(step.query)
      "Searched '${step.query}'"
    }
    is LocalRouteResult.DialContact -> {
      intentExecutor.dialNumber(step.contact.phoneNumber)
      "Called ${step.contact.name}"
    }
    is LocalRouteResult.SaveNote -> {
      addQuickNote(step.text)
      "Saved note"
    }
    is LocalRouteResult.QuickCalc -> "${step.expression} = ${step.result}"
    is LocalRouteResult.ToggleFocusMode -> {
      updateCustomization { it.copy(focusModeEnabled = step.enabled) }
      if (step.enabled) "Focus On" else "Focus Off"
    }
    is LocalRouteResult.ToggleBatterySaver -> {
      updateCustomization { it.copy(ultraLowPowerMode = step.enabled) }
      if (step.enabled) "Eco On" else "Eco Off"
    }
    is LocalRouteResult.ToggleFlashlight -> {
      if (toggleDeviceFlashlight(step.enabled)) {
        if (step.enabled) "Flashlight On" else "Flashlight Off"
      } else {
        "Flashlight unavailable"
      }
    }
    is LocalRouteResult.AdjustVolume -> adjustDeviceVolume(step.action)
    is LocalRouteResult.SetAccentTheme -> {
      val theme = com.aioperatingsys.adi.data.prefs.AdiAccentTheme.entries
        .firstOrNull { it.name == step.themeName } ?: com.aioperatingsys.adi.data.prefs.AdiAccentTheme.AURORA
      updateCustomization { it.copy(accentTheme = theme) }
      "Theme ${theme.label}"
    }
    is LocalRouteResult.RunRoutine -> {
      when (step.name) {
        "good_night" -> updateCustomization { it.copy(focusModeEnabled = true, ultraLowPowerMode = true) }
        "work_mode" -> updateCustomization { it.copy(focusModeEnabled = true) }
        else -> updateCustomization { it.copy(focusModeEnabled = false, ultraLowPowerMode = false) }
      }
      step.name.replace("_", " ")
    }
    LocalRouteResult.OpenAdiLockScreen -> {
      _openLockScreenEvent.value = true
      "Lock Screen"
    }
    LocalRouteResult.OpenAdiSettings -> {
      _openSettingsEvent.value = true
      "Adi Settings"
    }
    else -> "Done"
  }

  private fun loadTodayLaunchCount(): Int = prefs.getInt(todayKey(), 0)

  private fun incrementTodayLaunchCount() {
    val next = loadTodayLaunchCount() + 1
    _todayLaunchCount.value = next
    prefs.edit().putInt(todayKey(), next).apply()
  }

  private data class BaseSnapshot(
    val prompt: String,
    val drawerQuery: String,
    val apps: List<AppInfo>,
    val pinned: Set<String>,
    val status: String?,
    val a11yConnected: Boolean,
    val perms: PermissionsSnapshot,
    val keyDraft: String,
    val detectedClipboardKey: String?,
    val proxyTokenDraft: String,
  )

  private data class PermissionsSnapshot(
    val overlayGranted: Boolean,
    val isDefaultLauncher: Boolean,
  )

  private data class BatterySnapshot(
    val percent: Int,
    val isCharging: Boolean,
  )

  companion object {
    private const val PREFS_NAME = "adi_secure_prefs"
    private const val KEY_PINNED_PACKAGES = "pinned_packages"
    private const val KEY_HIDDEN_PACKAGES = "hidden_packages"
    private const val KEY_RECENT_PROMPTS = "recent_prompts"
    private const val KEY_QUICK_NOTES = "quick_notes"
    private const val KEY_APP_ALIASES = "app_aliases_json"
    private const val KEY_LAUNCH_COUNT_PREFIX = "daily_launch_count"
    const val GEMINI_API_KEY_URL = "https://aistudio.google.com/apikey"
    private val GEMINI_KEY_REGEX = Regex("""\bAIza[0-9A-Za-z\-_]{30,}\b""")

    fun extractGeminiKey(text: String?): String? {
      if (text.isNullOrBlank()) return null
      return GEMINI_KEY_REGEX.find(text.trim())?.value
    }
  }
}
