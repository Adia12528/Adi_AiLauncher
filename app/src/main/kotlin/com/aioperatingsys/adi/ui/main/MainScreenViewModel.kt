package com.aioperatingsys.adi.ui.main

import android.Manifest
import android.app.Application
import android.content.BroadcastReceiver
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
import com.aioperatingsys.adi.data.apps.AppInfo
import com.aioperatingsys.adi.data.apps.AppRepository
import com.aioperatingsys.adi.data.contacts.ContactInfo
import com.aioperatingsys.adi.data.contacts.ContactRepository
import com.aioperatingsys.adi.data.prefs.LauncherCustomization
import com.aioperatingsys.adi.data.prefs.LauncherPrefsStore
import com.aioperatingsys.adi.data.prefs.SecureKeyStore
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
      val pinned = visibleApps.filter { it.packageName in pinnedPackages }.take(4)
      return pinned.ifEmpty { visibleApps.take(4) }
    }
}

class MainScreenViewModel(application: Application) : AndroidViewModel(application) {

  private val appRepository = AppRepository(application)
  private val contactRepository = ContactRepository(application)
  private val localRouter = LocalIntentRouter()
  private val intentExecutor = IntentExecutor(application, appRepository)
  private val orchestrator = AgentOrchestrator(application, GeminiClient(), intentExecutor)
  private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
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
  private val _statusMessage = MutableStateFlow<String?>(null)
  private val _permissionsState = MutableStateFlow(readPermissionsState())
  private val _geminiKeyDraft = MutableStateFlow(secureKeyStore.loadApiKey())
  private val _batteryState = MutableStateFlow(readBatteryState())
  private val _customization = MutableStateFlow(prefsStore.load())
  private val _recentPrompts = MutableStateFlow(loadRecentPrompts())

  private val baseFlows = combine(
    _prompt,
    _drawerQuery,
    _apps,
    _pinnedPackages,
    _statusMessage,
    AdiAccessibilityService.isConnected,
    _permissionsState,
    _geminiKeyDraft,
  ) { values ->
    @Suppress("UNCHECKED_CAST")
    BaseSnapshot(
      prompt = values[0] as String,
      drawerQuery = values[1] as String,
      apps = values[2] as List<AppInfo>,
      pinned = values[3] as Set<String>,
      status = values[4] as String?,
      a11yConnected = values[5] as Boolean,
      perms = values[6] as PermissionsSnapshot,
      keyDraft = values[7] as String,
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
    _hiddenPackages,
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
    val hidden = values[8] as Set<String>

    val visible = base.apps.filterNot { it.packageName in hidden }

    LauncherUiState(
      prompt = base.prompt,
      drawerQuery = base.drawerQuery,
      installedApps = base.apps,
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
      refreshApps()
    }
  }

  init {
    val pkgFilter = IntentFilter().apply {
      addAction(Intent.ACTION_PACKAGE_ADDED)
      addAction(Intent.ACTION_PACKAGE_REMOVED)
      addAction(Intent.ACTION_PACKAGE_CHANGED)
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
    val current = _pinnedPackages.value.toMutableSet()
    val added = if (app.packageName in current) {
      current.remove(app.packageName)
      false
    } else {
      if (current.size >= 4) {
        _statusMessage.value = "Up to 4 apps can be pinned. Long-press a pinned app to unpin."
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
    _statusMessage.value = when {
      trimmed.isNotEmpty() -> "Gemini API key encrypted & saved."
      hadKey -> "Gemini API key cleared."
      else -> null
    }
  }

  fun toggleHideApp(app: AppInfo) {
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

  fun lockScreenWithGesture() {
    if (!_customization.value.doubleTapToLock) return
    val locked = AdiAccessibilityService.instance?.lockScreen() ?: false
    if (!locked) {
      _statusMessage.value = "Enable Accessibility Agent in Setup to use double-tap lock."
    }
  }

  fun openNotificationsWithGesture() {
    if (!_customization.value.swipeDownNotifications) return
    AdiAccessibilityService.instance?.openNotificationShade()
  }

  fun dismissNotification(key: String) {
    AdiNotificationListenerService.dismissNotification(key)
  }

  fun launchApp(app: AppInfo) {
    val launched = appRepository.launchApp(app.packageName)
    _statusMessage.value = if (launched) {
      "Launched ${app.label}"
    } else {
      "Could not launch ${app.label}"
    }
    _prompt.value = ""
  }

  fun submitPrompt(overridePrompt: String? = null) {
    val current = (overridePrompt ?: _prompt.value).trim()
    if (current.isEmpty()) return
    _statusMessage.value = null
    recordRecentPrompt(current)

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
      is LocalRouteResult.EscalateToCloud -> {
        val apiKey = secureKeyStore.loadApiKey()
        if (apiKey.isEmpty()) {
          _statusMessage.value = "Add your Gemini API key in Settings to run multi-step AI tasks."
          return
        }
        _prompt.value = ""
        viewModelScope.launch {
          orchestrator.runPrompt(
            apiKey = apiKey,
            prompt = result.prompt,
            installedApps = _apps.value,
            confirmAllActions = _customization.value.confirmAllActions,
            modelId = _customization.value.geminiModel.modelId,
          )
        }
      }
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

  private data class BaseSnapshot(
    val prompt: String,
    val drawerQuery: String,
    val apps: List<AppInfo>,
    val pinned: Set<String>,
    val status: String?,
    val a11yConnected: Boolean,
    val perms: PermissionsSnapshot,
    val keyDraft: String,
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
  }
}
