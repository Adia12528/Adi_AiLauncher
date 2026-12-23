package com.aioperatingsys.adi.ui.main

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.aioperatingsys.adi.agent.notifications.NotificationPeek
import com.aioperatingsys.adi.agent.orchestrator.OrchestratorState
import com.aioperatingsys.adi.ai.voice.AdiVoiceWakeManager
import com.aioperatingsys.adi.ai.voice.WakeState
import com.aioperatingsys.adi.data.apps.AppCategory
import com.aioperatingsys.adi.data.apps.AppInfo
import com.aioperatingsys.adi.data.prefs.AdiAccentTheme
import com.aioperatingsys.adi.data.prefs.AdiAnimSpeed
import com.aioperatingsys.adi.data.prefs.AdiBarStyle
import com.aioperatingsys.adi.data.prefs.AdiClockAlignment
import com.aioperatingsys.adi.data.prefs.AdiDrawerSort
import com.aioperatingsys.adi.data.prefs.AdiHomeLayout
import com.aioperatingsys.adi.data.prefs.AdiIconShape
import com.aioperatingsys.adi.data.prefs.LauncherCustomization
import com.aioperatingsys.adi.data.weather.AdiWeatherRepository
import com.aioperatingsys.adi.data.weather.WeatherSnapshot
import com.aioperatingsys.adi.agent.notifications.AdiNotificationListenerService
import com.aioperatingsys.adi.ui.island.AdiDynamicIsland
import com.aioperatingsys.adi.ui.lock.AdiLockScreenActivity
import com.aioperatingsys.adi.ui.settings.AdiSettingsActivity
import com.aioperatingsys.adi.ui.settings.AdiSettingsSheet
import com.aioperatingsys.adi.ui.settings.SettingsTab
import com.aioperatingsys.adi.update.AdiUpdater
import com.aioperatingsys.adi.update.AppUpdateInfo
import com.aioperatingsys.adi.update.UpdateCheckResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val QUICK_SUGGESTIONS = listOf(
  "Wi-Fi",
  "Alarm",
  "Music",
  "Focus",
)

private val DeepBgTop = Color(0xFF060911)
private val DeepBgBottom = Color(0xFF0C1222)
private val GlassFill = Color(0x990B1120)
private val GlassBorder = Color(0x40FFFFFF)
private val HighContrastFill = Color(0xFF0E1526)
private val HighContrastBorder = Color(0xB3FFFFFF)
private val SubtleText = Color(0xFFE2E8F0)
private val AccentCyan = Color(0xFF5EEAD4)
private val AccentBlue = Color(0xFF7C9EFF)
private val AccentViolet = Color(0xFFB388FF)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
  onItemClick: (NavKey) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: MainScreenViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val openSettingsEvent by viewModel.openSettingsEvent.collectAsStateWithLifecycle()
  val openLockScreenEvent by viewModel.openLockScreenEvent.collectAsStateWithLifecycle()
  val cfg = uiState.customization
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val haptics = LocalHapticFeedback.current
  val baseDensity = LocalDensity.current

  LaunchedEffect(openSettingsEvent) {
    if (openSettingsEvent) {
      viewModel.consumeOpenSettingsEvent()
      context.startActivity(Intent(context, AdiSettingsActivity::class.java))
    }
  }

  LaunchedEffect(openLockScreenEvent) {
    if (openLockScreenEvent) {
      viewModel.consumeOpenLockScreenEvent()
      context.startActivity(Intent(context, AdiLockScreenActivity::class.java))
    }
  }

  var showDrawer by remember { mutableStateOf(false) }
  var showHomeHoldMenu by remember { mutableStateOf(false) }
  var settingsSheetTab by remember { mutableStateOf<SettingsTab?>(null) }
  var contextMenuApp by remember { mutableStateOf<AppInfo?>(null) }
  var renameTargetApp by remember { mutableStateOf<AppInfo?>(null) }
  var renameDraft by remember { mutableStateOf("") }
  var expandedFolder by remember { mutableStateOf<Pair<AppCategory, List<AppInfo>>?>(null) }
  val uiScope = rememberCoroutineScope()
  var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
  var weather by remember { mutableStateOf<WeatherSnapshot?>(AdiWeatherRepository.loadCached(context)) }

  LaunchedEffect(cfg.showWeatherWidget, cfg.weatherCity) {
    if (cfg.showWeatherWidget) {
      weather = AdiWeatherRepository.fetchIfStale(context, cfg.weatherCity)
    }
  }

  LaunchedEffect(cfg.welcomeSeen) {
    if (cfg.welcomeSeen && AdiUpdater.shouldRunAutoCheck(context)) {
      val result = AdiUpdater.checkForUpdate(context)
      if (result is UpdateCheckResult.Available) {
        availableUpdate = result.info
      }
    }
  }

  val voiceWakeManager = remember(context) {
    AdiVoiceWakeManager(
      context = context.applicationContext,
      onWakeTriggered = {
        if (cfg.hapticFeedback) {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
      },
      onCommandCaptured = { spoken ->
        viewModel.onPromptChange(spoken)
        viewModel.submitPrompt(spoken)
      },
    )
  }
  val wakeState by voiceWakeManager.state.collectAsStateWithLifecycle()
  val wakeTranscript by voiceWakeManager.transcript.collectAsStateWithLifecycle()
  val wakeRms by voiceWakeManager.rmsLevel.collectAsStateWithLifecycle()

  val shouldListenForWake = cfg.welcomeSeen &&
    cfg.voiceWakeEnabled &&
    uiState.isVoiceGranted &&
    !uiState.isLowPowerActive &&
    !showDrawer &&
    settingsSheetTab == null

  DisposableEffect(lifecycleOwner, shouldListenForWake) {
    val obs = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> if (shouldListenForWake) voiceWakeManager.start()
        Lifecycle.Event.ON_PAUSE -> voiceWakeManager.stop()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(obs)
    if (shouldListenForWake && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
      voiceWakeManager.start()
    } else if (!shouldListenForWake && wakeState != WakeState.AWAKE_LISTENING_COMMAND) {
      voiceWakeManager.stop()
    }
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(obs)
    }
  }

  DisposableEffect(voiceWakeManager) {
    onDispose { voiceWakeManager.destroy() }
  }

  fun triggerHaptic() {
    if (cfg.hapticFeedback) {
      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
  }

  BackHandler(enabled = showDrawer) {
    showDrawer = false
  }
  BackHandler(enabled = !showDrawer) {
    // Launcher root stays on home screen when Back is pressed.
  }

  val runtimePermissionsLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { results ->
    if (results[Manifest.permission.READ_CONTACTS] == true) {
      viewModel.refreshContacts()
    }
    viewModel.refreshPermissions()
  }

  val contactsPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      viewModel.refreshContacts()
    }
  }

  val voiceLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
      val spoken = result.data
        ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        ?.firstOrNull()
        ?.trim()
      if (!spoken.isNullOrEmpty()) {
        viewModel.onPromptChange(spoken)
        viewModel.submitPrompt(spoken)
      }
    }
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.reloadFromPrefs()
        viewModel.refreshPermissions()
        if (uiState.installedApps.isEmpty()) {
          viewModel.refreshApps()
        }
        viewModel.refreshBattery()
        viewModel.checkClipboardForGeminiKey()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  // Battery-optimal event-driven clock tick (updates once/minute instead of polling every 15s)
  var now by remember { mutableStateOf(LocalDateTime.now()) }
  DisposableEffect(context, lifecycleOwner) {
    val tickReceiver = object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        now = LocalDateTime.now()
      }
    }
    val filter = IntentFilter(Intent.ACTION_TIME_TICK)
    val obs = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> {
          now = LocalDateTime.now()
          runCatching { context.registerReceiver(tickReceiver, filter) }
        }
        Lifecycle.Event.ON_PAUSE -> {
          runCatching { context.unregisterReceiver(tickReceiver) }
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(obs)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(obs)
      runCatching { context.unregisterReceiver(tickReceiver) }
    }
  }

  // Optional 1s clock tick ONLY when user explicitly enables "Show Seconds on Clock"
  LaunchedEffect(cfg.showClockSeconds) {
    if (cfg.showClockSeconds) {
      while (true) {
        now = LocalDateTime.now()
        delay(1000L)
      }
    }
  }

  val (themePrimary, themeSecondary, themeTertiary) = when (cfg.accentTheme) {
    AdiAccentTheme.AURORA -> Triple(AccentCyan, AccentBlue, AccentViolet)
    AdiAccentTheme.EMERALD -> Triple(Color(0xFF34D399), Color(0xFF2DD4BF), Color(0xFF059669))
    AdiAccentTheme.SUNSET -> Triple(Color(0xFFFDBA74), Color(0xFFFB7185), Color(0xFFF43F5E))
    AdiAccentTheme.OCEAN -> Triple(Color(0xFF38BDF8), Color(0xFF60A5FA), Color(0xFF6366F1))
    AdiAccentTheme.MONO -> Triple(Color(0xFFE5E7EB), Color(0xFF9CA3AF), Color(0xFF6B7280))
  }

  val effectiveReduceMotion = cfg.reduceMotion || uiState.isLowPowerActive || cfg.animationSpeed == AdiAnimSpeed.OFF

  val isAgentActive = uiState.orchestratorState is OrchestratorState.Planning ||
    uiState.orchestratorState is OrchestratorState.Running

  val surfaceFill = if (cfg.highContrastMode) HighContrastFill else GlassFill
  val surfaceBorder = if (cfg.highContrastMode) HighContrastBorder else GlassBorder
  val fontFamily = cfg.fontStyle.family
  val scaledDensity = Density(
    density = baseDensity.density,
    fontScale = baseDensity.fontScale * cfg.textScale.multiplier,
  )

  val customTypography = MaterialTheme.typography.copy(
    displayMedium = MaterialTheme.typography.displayMedium.copy(fontFamily = fontFamily),
    titleMedium = MaterialTheme.typography.titleMedium.copy(fontFamily = fontFamily),
    bodyMedium = MaterialTheme.typography.bodyMedium.copy(fontFamily = fontFamily),
    bodySmall = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamily),
    labelLarge = MaterialTheme.typography.labelLarge.copy(fontFamily = fontFamily),
    labelMedium = MaterialTheme.typography.labelMedium.copy(fontFamily = fontFamily),
    labelSmall = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamily),
  )

  val appIconShape: Shape = when (cfg.iconShape) {
    AdiIconShape.CIRCLE -> CircleShape
    AdiIconShape.ROUNDED -> RoundedCornerShape(14.dp)
    AdiIconShape.SQUIRCLE -> RoundedCornerShape(20.dp)
  }

  MaterialTheme(
    colorScheme = MaterialTheme.colorScheme,
    typography = customTypography,
  ) {
    CompositionLocalProvider(LocalDensity provides scaledDensity) {
      if (!cfg.welcomeSeen) {
        AdiWelcomeScreen(
          uiState = uiState,
          reduceMotion = effectiveReduceMotion,
          onRequestRuntimePermissions = {
            runtimePermissionsLauncher.launch(
              arrayOf(
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.READ_CONTACTS,
              ),
            )
          },
          onOpenDefaultLauncher = {
            context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
          },
          onOpenAccessibility = {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
          },
          onOpenOverlay = {
            context.startActivity(
              Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}"),
              ),
            )
          },
          onOpenNotificationAccess = {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
          },
          onContinue = {
            triggerHaptic()
            viewModel.updateCustomization { it.copy(welcomeSeen = true) }
          },
        )
      } else {
        val pageCount = if (cfg.multiPageHome && cfg.showHomeFolders) 2 else 1
        val pagerState = rememberPagerState(pageCount = { pageCount })

        Box(
          modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val releasedOrDragged = withTimeoutOrNull(1800L) {
                  while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed) {
                      return@withTimeoutOrNull true
                    }
                    if ((change.position - down.position).getDistance() > 24f) {
                      return@withTimeoutOrNull true
                    }
                  }
                }
                if (releasedOrDragged == null) {
                  triggerHaptic()
                  showHomeHoldMenu = true
                }
              }
            }
            .pointerInput(cfg.doubleTapToLock) {
              detectTapGestures(
                onDoubleTap = {
                  if (cfg.doubleTapToLock) {
                    triggerHaptic()
                    if (!viewModel.lockScreenWithGesture()) {
                      context.startActivity(Intent(context, AdiLockScreenActivity::class.java))
                    }
                  }
                },
              )
            }
            .pointerInput(cfg.swipeDownNotifications, pagerState.currentPage) {
              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var totalDy = 0f
                var totalDx = 0f
                while (true) {
                  val event = awaitPointerEvent()
                  val change = event.changes.firstOrNull { it.id == down.id } ?: break
                  if (!change.pressed) break
                  totalDy += change.position.y - change.previousPosition.y
                  totalDx += change.position.x - change.previousPosition.x
                  if (kotlin.math.abs(totalDy) > 120f && kotlin.math.abs(totalDy) > kotlin.math.abs(totalDx) * 1.4f) {
                    if (totalDy < -120f && pagerState.currentPage == 0) {
                      triggerHaptic()
                      showDrawer = true
                      break
                    } else if (totalDy > 140f && cfg.swipeDownNotifications && pagerState.currentPage == 0) {
                      viewModel.openNotificationsWithGesture()
                      break
                    }
                  }
                }
              }
            },
        ) {
          AdiAmbientBackground(
            isAgentActive = isAgentActive,
            reduceMotion = effectiveReduceMotion,
            highContrast = cfg.highContrastMode,
            ultraLowPower = uiState.isLowPowerActive,
            useSystemWallpaper = cfg.useSystemWallpaper,
            primaryColor = themeSecondary,
            secondaryColor = themeTertiary,
            tertiaryColor = themePrimary,
          )

          Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
              state = pagerState,
              modifier = Modifier.fillMaxSize(),
            ) { page ->
              if (page == 1) {
                AdiWorkspacePage(
                  apps = uiState.visibleApps,
                  iconShape = appIconShape,
                  surfaceFill = if (cfg.highContrastMode) HighContrastFill else Color(0x9E0A101F),
                  accentColor = themePrimary,
                  monochromeFilter = if (cfg.monochromeIcons) MonochromeFilter else null,
                  todayLaunchCount = uiState.todayLaunchCount,
                  batteryPercent = uiState.batteryPercent,
                  weatherText = weather?.formatCompact(cfg.weatherCelsius),
                  weatherCondition = weather?.condition,
                  quickNotesCount = uiState.quickNotes.size,
                  focusEnabled = cfg.focusModeEnabled,
                  ecoEnabled = cfg.ultraLowPowerMode,
                  voiceWakeEnabled = cfg.voiceWakeEnabled,
                  onToggleFocus = {
                    triggerHaptic()
                    viewModel.updateCustomization { it.copy(focusModeEnabled = !it.focusModeEnabled) }
                  },
                  onToggleEco = {
                    triggerHaptic()
                    viewModel.updateCustomization { it.copy(ultraLowPowerMode = !it.ultraLowPowerMode) }
                  },
                  onToggleVoiceWake = {
                    triggerHaptic()
                    viewModel.updateCustomization { it.copy(voiceWakeEnabled = !it.voiceWakeEnabled) }
                  },
                  onOpenLockScreen = {
                    triggerHaptic()
                    context.startActivity(Intent(context, AdiLockScreenActivity::class.java))
                  },
                  onFolderClick = { cat, list ->
                    triggerHaptic()
                    expandedFolder = cat to list
                  },
                  onQuickAction = { action ->
                    triggerHaptic()
                    runCatching {
                      context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                  },
                )
              } else {
          BoxWithConstraints(
            modifier = Modifier
              .fillMaxSize()
              .safeDrawingPadding()
              .imePadding(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              // Top bar: Clean Clock & System Status Widgets (aligned per customization)
              val clockHorizontalAlign = when (cfg.clockAlignment) {
                AdiClockAlignment.LEFT -> Alignment.Start
                AdiClockAlignment.CENTER -> Alignment.CenterHorizontally
                AdiClockAlignment.RIGHT -> Alignment.End
              }
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = clockHorizontalAlign,
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                if (cfg.showGreetingWidget) {
                  val greetingPrefix = when (now.hour) {
                    in 5..11 -> "Good morning"
                    in 12..16 -> "Good afternoon"
                    in 17..21 -> "Good evening"
                    else -> "Good night"
                  }
                  val nameSuffix = cfg.userDisplayName.trim().takeIf { it.isNotEmpty() }?.let { ", $it" }.orEmpty()
                  Text(
                    text = "$greetingPrefix$nameSuffix",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = themePrimary,
                  )
                }
                if (cfg.showClockWidget) {
                  val timePattern = when {
                    cfg.clock24Hour && cfg.showClockSeconds -> "HH:mm:ss"
                    cfg.clock24Hour -> "HH:mm"
                    cfg.showClockSeconds -> "h:mm:ss a"
                    else -> "h:mm a"
                  }
                  Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Text(
                      text = now.format(DateTimeFormatter.ofPattern(timePattern)),
                      style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = if (cfg.boldClock) FontWeight.SemiBold else FontWeight.Light,
                      ),
                      color = Color.White,
                    )
                    if (cfg.showWeatherWidget && weather != null) {
                      Surface(
                        onClick = {
                          triggerHaptic()
                          uiScope.launch {
                            val refreshed = AdiWeatherRepository.fetchIfStale(
                              context = context,
                              cityQuery = cfg.weatherCity,
                              forceRefresh = true,
                            )
                            weather = refreshed
                            refreshed?.let {
                              viewModel.setStatus("${it.city}: ${it.formatCompact(cfg.weatherCelsius)} • ${it.condition}")
                            }
                          }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = surfaceFill,
                        border = BorderStroke(1.dp, surfaceBorder),
                        modifier = Modifier.padding(bottom = 10.dp),
                      ) {
                        Text(
                          text = weather!!.formatCompact(cfg.weatherCelsius),
                          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                          color = themePrimary,
                          modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                      }
                    }
                  }
                  Text(
                    text = now.format(DateTimeFormatter.ofPattern("EEE, MMM d")),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (cfg.highContrastMode) Color.White else SubtleText,
                  )
                }
                if (cfg.showSystemStatusWidget) {
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x80090E1A),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                  ) {
                    val chargeLabel = if (uiState.isCharging) " • Charging" else ""
                    val agentLabel = if (uiState.isAccessibilityEnabled) "Agent On" else "Agent Off"
                    val focusLabel = if (cfg.focusModeEnabled) " • Focus" else ""
                    val ecoLabel = if (uiState.isLowPowerActive) " • Eco" else ""
                    val notifBadge = if (cfg.showNotificationBadge && uiState.notifications.isNotEmpty()) {
                      " • ${uiState.notifications.size} new"
                    } else {
                      ""
                    }
                    Text(
                      text = "${uiState.batteryPercent}%$chargeLabel • $agentLabel$focusLabel$ecoLabel$notifBadge",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                      color = if (uiState.isLowPowerActive || cfg.focusModeEnabled || uiState.isAccessibilityEnabled) themePrimary else Color.White.copy(alpha = 0.90f),
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                  }
                }
                if (cfg.showGlanceWidget) {
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = surfaceFill,
                    border = BorderStroke(1.dp, surfaceBorder),
                  ) {
                    val limitNote = if (cfg.dailyLaunchLimit > 0) "/${cfg.dailyLaunchLimit}" else ""
                    val customLine = cfg.customWidgetText.trim()
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                      Text(
                        text = if (customLine.isNotEmpty()) customLine else "At a Glance • ${uiState.todayLaunchCount}$limitNote launches today",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                      )
                    }
                  }
                }
                if (cfg.showQuickControls) {
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                      listOf(
                        "Wi-Fi" to Settings.ACTION_WIFI_SETTINGS,
                        "Bluetooth" to Settings.ACTION_BLUETOOTH_SETTINGS,
                        "DND" to Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS,
                        "Alarms" to android.provider.AlarmClock.ACTION_SHOW_ALARMS,
                        "Display" to Settings.ACTION_DISPLAY_SETTINGS,
                      ),
                    ) { (label, action) ->
                      GlassChip(
                        label = label,
                        fill = surfaceFill,
                        border = surfaceBorder,
                        onClick = {
                          triggerHaptic()
                          runCatching {
                            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                          }
                        },
                      )
                    }
                  }
                }
              }

            // Calm upper area: Inline Notification Peek cards (hidden in Focus Mode)
            if (cfg.showNotificationsWidget && !cfg.focusModeEnabled && uiState.notifications.isNotEmpty()) {
              Column(
                modifier = Modifier
                  .widthIn(max = 560.dp)
                  .fillMaxWidth()
                  .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                uiState.notifications.take(2).forEach { notif ->
                  NotificationPeekCard(
                    notif = notif,
                    fill = surfaceFill,
                    border = surfaceBorder,
                    onOpen = {
                      triggerHaptic()
                      viewModel.openNotificationApp(notif.packageName)
                    },
                    onAiReply = {
                      triggerHaptic()
                      viewModel.onPromptChange("Message ${notif.title} on ${notif.appName}: ")
                    },
                    onDismiss = {
                      triggerHaptic()
                      viewModel.dismissNotification(notif.key)
                    },
                  )
                }
              }
            }

            // Spacious calm upper canvas; keeps interactive controls in ergonomic thumb zone
            Spacer(modifier = Modifier.weight(1f, fill = true))

            // Thumb-Zone Center: Adi Status Header + Command Bar + Universal Search Chips + Progress
            Column(
              modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .animateContentSize(),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              if (cfg.showHeaderBadge) {
                AdiHeaderBadge(
                  isAgentActive = isAgentActive || wakeState == WakeState.AWAKE_LISTENING_COMMAND,
                  isReady = uiState.isAccessibilityEnabled && uiState.isAiReady,
                  isVoiceWakeActive = wakeState == WakeState.LISTENING_FOR_WAKE,
                )
              }

              // Spotlight-style Live Instant Answer Card (math & unit conversions)
              uiState.quickCalcPreview?.let { calcAnswer ->
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(20.dp),
                  color = Color(0xD90D1526),
                  border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(listOf(themePrimary.copy(alpha = 0.85f), themeTertiary.copy(alpha = 0.55f))),
                  ),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "Instant Answer • Offline",
                        style = MaterialTheme.typography.labelSmall,
                        color = themePrimary,
                      )
                      Text(
                        text = calcAnswer,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                      )
                    }
                    TextButton(
                      onClick = {
                        triggerHaptic()
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                        cm?.setPrimaryClip(android.content.ClipData.newPlainText("Adi Answer", calcAnswer))
                        viewModel.setStatus("Copied \"$calcAnswer\"")
                      },
                    ) {
                      Text("Copy", color = themePrimary)
                    }
                  }
                }
              }

              if (cfg.showCommandBar) {
                GlowingCommandBar(
                  prompt = uiState.prompt,
                  isAgentActive = isAgentActive,
                  highContrast = cfg.highContrastMode,
                  fontFamily = fontFamily,
                  barCornerDp = cfg.commandBarStyle.cornerDp,
                  primaryColor = themePrimary,
                  secondaryColor = themeSecondary,
                  tertiaryColor = themeTertiary,
                  onPromptChange = viewModel::onPromptChange,
                onSubmit = {
                  triggerHaptic()
                  viewModel.submitPrompt()
                },
                onVoiceClick = {
                  triggerHaptic()
                  if (uiState.isVoiceGranted) {
                    voiceWakeManager.triggerManualWake()
                  } else {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                      putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                      )
                      putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                      putExtra(RecognizerIntent.EXTRA_PROMPT, "Tell Adi what to do")
                    }
                    runCatching { voiceLauncher.launch(intent) }
                  }
                },
              )
              }

              if (uiState.prompt.isNotBlank()) {
                val queryText = uiState.prompt.trim()
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  uiState.quickCalcPreview?.let { calcAnswer ->
                    item(key = "quick_calc") {
                      GlassChip(
                        label = "= $calcAnswer",
                        fill = Color(0x401D2B4A),
                        border = AccentCyan,
                        onClick = {
                          triggerHaptic()
                          viewModel.submitPrompt(queryText)
                        },
                      )
                    }
                  }
                  items(uiState.localMatches, key = { it.packageName }) { app ->
                    GlassChip(
                      label = app.label,
                      fill = surfaceFill,
                      border = surfaceBorder,
                      onClick = {
                        triggerHaptic()
                        viewModel.launchApp(app)
                      },
                    )
                  }
                  items(uiState.contactMatches, key = { "contact_${it.name}" }) { contact ->
                    GlassChip(
                      label = "Call ${contact.name}",
                      fill = surfaceFill,
                      border = AccentCyan.copy(alpha = 0.6f),
                      onClick = {
                        triggerHaptic()
                        viewModel.dialContact(contact)
                      },
                    )
                  }
                  item(key = "inline_web") {
                    GlassChip(
                      label = "Web: $queryText",
                      fill = surfaceFill,
                      border = AccentBlue.copy(alpha = 0.6f),
                      onClick = {
                        triggerHaptic()
                        viewModel.submitPrompt("search $queryText")
                      },
                    )
                  }
                  item(key = "inline_yt") {
                    GlassChip(
                      label = "YouTube: $queryText",
                      fill = surfaceFill,
                      border = AccentViolet.copy(alpha = 0.6f),
                      onClick = {
                        triggerHaptic()
                        viewModel.submitPrompt("youtube $queryText")
                      },
                    )
                  }
                }
              } else if (cfg.showQuickSuggestionsWidget) {
                val chips = remember(uiState.recentPrompts) {
                  (uiState.recentPrompts + QUICK_SUGGESTIONS).distinct().take(6)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(chips) { suggestion ->
                    GlassChip(
                      label = suggestion,
                      fill = surfaceFill,
                      border = surfaceBorder,
                      onClick = {
                        triggerHaptic()
                        viewModel.submitPrompt(suggestion)
                      },
                    )
                  }
                }
              }

              availableUpdate?.let { update ->
                Card(
                  onClick = {
                    context.startActivity(Intent(context, AdiSettingsActivity::class.java))
                  },
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(16.dp),
                  colors = CardDefaults.cardColors(containerColor = Color(0x401D2B4A)),
                  border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.65f)),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                      Text(
                        text = "Update available: v${update.versionName}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AccentCyan,
                      )
                      Text(
                        text = "Tap to download & install from Adi Settings",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                      )
                    }
                    IconButton(onClick = { availableUpdate = null }) {
                      Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss update notice",
                        tint = SubtleText,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
              }

              uiState.detectedClipboardKey?.takeIf { !uiState.hasGeminiKey }?.let { detected ->
                Card(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(16.dp),
                  colors = CardDefaults.cardColors(containerColor = Color(0x401D2B4A)),
                  border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.65f)),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                      Text(
                        text = "Gemini key detected",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AccentCyan,
                      )
                      Text(
                        text = "${detected.take(8)}... ready to save securely",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                      )
                    }
                    TextButton(onClick = viewModel::applyDetectedClipboardKey) {
                      Text("Use", color = AccentCyan)
                    }
                    IconButton(onClick = viewModel::dismissDetectedClipboardKey) {
                      Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss detected key",
                        tint = SubtleText,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
              }

              if (cfg.showQuickNotesWidget && uiState.quickNotes.isNotEmpty() && uiState.prompt.isBlank()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(uiState.quickNotes, key = { "note_$it" }) { note ->
                    GlassChip(
                      label = "Note: $note ×",
                      fill = surfaceFill,
                      border = AccentCyan.copy(alpha = 0.4f),
                      onClick = {
                        triggerHaptic()
                        viewModel.deleteQuickNote(note)
                      },
                    )
                  }
                }
              }

              if (cfg.showHabitSuggestions && uiState.prompt.isBlank() && uiState.visibleApps.isNotEmpty()) {
                val habitCategories = when (now.hour) {
                  in 5..11 -> setOf(AppCategory.PRODUCTIVITY, AppCategory.SOCIAL, AppCategory.TOOLS)
                  in 12..17 -> setOf(AppCategory.PRODUCTIVITY, AppCategory.SOCIAL, AppCategory.FINANCE)
                  else -> setOf(AppCategory.MEDIA, AppCategory.GAMES, AppCategory.SOCIAL)
                }
                val habitApps = remember(uiState.visibleApps, habitCategories) {
                  uiState.visibleApps.filter { it.category in habitCategories }.take(4)
                }
                if (habitApps.isNotEmpty()) {
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(habitApps, key = { "habit_${it.packageName}_${it.activityName.orEmpty()}" }) { app ->
                      GlassChip(
                        label = app.label,
                        fill = surfaceFill,
                        border = themePrimary.copy(alpha = 0.35f),
                        onClick = {
                          triggerHaptic()
                          viewModel.launchApp(app)
                        },
                      )
                    }
                  }
                }
              }

              OrchestratorStatusBanner(
                orchestratorState = uiState.orchestratorState,
                fallbackStatus = uiState.statusMessage,
                onDismiss = viewModel::clearStatus,
                onCancel = viewModel::cancelExecution,
              )
            }

            // Bottom: Glass Dock of Pinned Favorites + Swipe-up Drawer Pill
            Column(
              modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              val quickApps = uiState.quickApps
              if (cfg.showPinnedDockWidget && quickApps.isNotEmpty()) {
                val iconSize = (if (cfg.largeTouchTargets) cfg.iconSize.dp + 8 else cfg.iconSize.dp).dp
                if (cfg.homeLayoutMode == AdiHomeLayout.VERTICAL_LIST) {
                  Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = if (cfg.highContrastMode) HighContrastFill else Color(0x1EFFFFFF),
                    border = BorderStroke(1.dp, surfaceBorder),
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      quickApps.forEach { app ->
                        Row(
                          modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .combinedClickable(
                              onClick = {
                                triggerHaptic()
                                viewModel.launchApp(app)
                              },
                              onLongClick = {
                                triggerHaptic()
                                contextMenuApp = app
                              },
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                          if (!cfg.minimalistTextMode && app.iconBitmap != null) {
                            Image(
                              bitmap = app.iconBitmap,
                              contentDescription = app.label,
                              colorFilter = if (cfg.monochromeIcons) MonochromeFilter else null,
                              modifier = Modifier
                                .size((iconSize.value * 0.72f).dp)
                                .clip(appIconShape),
                            )
                          }
                          Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                    }
                  }
                } else {
                  Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = if (cfg.highContrastMode) HighContrastFill else Color(0x9E0A101F),
                    border = BorderStroke(
                      1.dp,
                      Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.12f)),
                      ),
                    ),
                  ) {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                      horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                      quickApps.forEach { app ->
                        AppGridItem(
                          app = app,
                          iconSize = iconSize,
                          iconShape = appIconShape,
                          textOnly = cfg.minimalistTextMode,
                          showLabel = cfg.showDockLabels,
                          monochrome = cfg.monochromeIcons,
                          labelColor = Color.White,
                          onClick = {
                            triggerHaptic()
                            viewModel.launchApp(app)
                          },
                          onLongClick = {
                            triggerHaptic()
                            contextMenuApp = app
                          },
                          modifier = Modifier.weight(1f),
                        )
                      }
                    }
                  }
                }
              }

              // Modern swipe-up handle indicator for All Apps (swipe up anywhere or from here)
              if (cfg.showSwipeHandle) {
                Column(
                  modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .pointerInput(Unit) {
                      detectVerticalDragGestures { _, dragAmount ->
                        if (dragAmount < -18f) {
                          triggerHaptic()
                          showDrawer = true
                        }
                      }
                    }
                    .pointerInput(Unit) {
                      detectTapGestures(
                        onTap = {
                          triggerHaptic()
                          showDrawer = true
                        },
                      )
                    }
                    .padding(horizontal = 28.dp, vertical = 10.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "Swipe up for All Apps",
                    tint = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(22.dp),
                  )
                  Box(
                    modifier = Modifier
                      .width(42.dp)
                      .height(4.dp)
                      .clip(CircleShape)
                      .background(Color.White.copy(alpha = 0.45f)),
                  )
                }
              }
            }
          }
              }
            }

            // Floating Adi Dynamic Island (morphing live capsule for Media, Charging, Focus, Eco & Quick Controls)
            val islandMedia by AdiNotificationListenerService.activeMedia.collectAsState()
            AdiDynamicIsland(
              media = islandMedia,
              batteryPercent = uiState.batteryPercent,
              isCharging = uiState.isCharging,
              focusEnabled = cfg.focusModeEnabled,
              ecoEnabled = cfg.ultraLowPowerMode,
              weatherText = weather?.formatCompact(cfg.weatherCelsius),
              accentColor = themePrimary,
              onToggleFocus = { viewModel.updateCustomization { it.copy(focusModeEnabled = !it.focusModeEnabled) } },
              onToggleEco = { viewModel.updateCustomization { it.copy(ultraLowPowerMode = !it.ultraLowPowerMode) } },
              onOpenLock = { context.startActivity(Intent(context, AdiLockScreenActivity::class.java)) },
              onOpenSettings = { context.startActivity(Intent(context, AdiSettingsActivity::class.java)) },
              modifier = Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(top = 6.dp),
            )

            if (pageCount > 1) {
              AdiPageIndicator(
                pageCount = pageCount,
                currentPage = pagerState.currentPage,
                activeColor = themePrimary,
                modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .safeDrawingPadding()
                  .padding(bottom = 2.dp),
              )
            }
          }
        }
      }
      }

      if (showHomeHoldMenu) {
        HomeLongPressMenuSheet(
          cfg = cfg,
          onUpdateCustomization = viewModel::updateCustomization,
          onOpenTab = { tab ->
            showHomeHoldMenu = false
            settingsSheetTab = tab
          },
          onOpenWallpaperPicker = {
            showHomeHoldMenu = false
            viewModel.openWallpaperPicker()
          },
          onOpenFullSettings = {
            showHomeHoldMenu = false
            context.startActivity(Intent(context, AdiSettingsActivity::class.java))
          },
          onDismiss = { showHomeHoldMenu = false },
        )
      }

      val awaiting = uiState.orchestratorState as? OrchestratorState.AwaitingConfirmation
      if (awaiting != null) {
        AlertDialog(
          onDismissRequest = viewModel::cancelExecution,
          title = { Text("Confirm Action (${awaiting.stepIndex + 1}/${awaiting.totalSteps})") },
          text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = awaiting.pendingStep.summary,
                style = MaterialTheme.typography.bodyLarge,
              )
              awaiting.pendingStep.params.forEach { (k, v) ->
                if (v.isNotBlank()) {
                  Text(
                    text = "$k: $v",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          },
          confirmButton = {
            Button(onClick = viewModel::confirmPendingStep) {
              Text("Confirm")
            }
          },
          dismissButton = {
            TextButton(onClick = viewModel::cancelExecution) {
              Text("Cancel")
            }
          },
        )
      }

      if (showDrawer) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
          onDismissRequest = { showDrawer = false },
          sheetState = sheetState,
          containerColor = Color(0xF50B1120),
          contentColor = Color.White,
        ) {
          AppDrawerSheet(
            apps = uiState.visibleApps,
            pinnedPackages = uiState.pinnedPackages,
            focusMode = cfg.focusModeEnabled,
            showCategories = cfg.showDrawerCategories,
            showScrubber = cfg.showDrawerScrubber,
            showLabels = cfg.showDrawerLabels,
            showSearch = cfg.showDrawerSearch,
            columnsCount = cfg.drawerColumns,
            sortOrder = cfg.drawerSortOrder,
            autoLaunchSingle = cfg.drawerAutoLaunch,
            monochrome = cfg.monochromeIcons,
            iconSize = (if (cfg.largeTouchTargets) cfg.iconSize.dp + 8 else cfg.iconSize.dp).dp,
            iconShape = appIconShape,
            query = uiState.drawerQuery,
            onQueryChange = viewModel::onDrawerQueryChange,
            onAppClick = { app ->
              triggerHaptic()
              showDrawer = false
              viewModel.launchApp(app)
            },
            onAppLongClick = { app ->
              triggerHaptic()
              contextMenuApp = app
            },
          )
        }
      }

      contextMenuApp?.let { targetApp ->
        val isPinned = targetApp.packageName in uiState.pinnedPackages
        AppContextMenuDialog(
          app = targetApp,
          isPinned = isPinned,
          iconShape = appIconShape,
          monochromeFilter = if (cfg.monochromeIcons) MonochromeFilter else null,
          accentColor = themePrimary,
          onOpen = {
            triggerHaptic()
            contextMenuApp = null
            showDrawer = false
            expandedFolder = null
            viewModel.launchApp(targetApp)
          },
          onTogglePin = {
            triggerHaptic()
            viewModel.togglePinApp(targetApp)
            contextMenuApp = null
          },
          onRename = {
            triggerHaptic()
            renameTargetApp = targetApp
            renameDraft = targetApp.label
            contextMenuApp = null
          },
          onAppInfo = {
            triggerHaptic()
            viewModel.openAppInfo(targetApp.packageName)
            contextMenuApp = null
          },
          onHide = {
            triggerHaptic()
            viewModel.toggleHideApp(targetApp)
            contextMenuApp = null
          },
          onUninstall = {
            triggerHaptic()
            viewModel.uninstallApp(targetApp.packageName)
            contextMenuApp = null
          },
          onDismiss = { contextMenuApp = null },
        )
      }

      expandedFolder?.let { (cat, folderApps) ->
        ExpandedFolderDialog(
          title = cat.title,
          apps = folderApps,
          iconShape = appIconShape,
          monochromeFilter = if (cfg.monochromeIcons) MonochromeFilter else null,
          onAppClick = { app ->
            triggerHaptic()
            expandedFolder = null
            viewModel.launchApp(app)
          },
          onAppLongClick = { app ->
            triggerHaptic()
            contextMenuApp = app
          },
          onDismiss = { expandedFolder = null },
        )
      }

      renameTargetApp?.let { target ->
        AlertDialog(
          onDismissRequest = { renameTargetApp = null },
          containerColor = Color(0xF00B1222),
          titleContentColor = Color.White,
          textContentColor = Color(0xFFD6E0F5),
          title = { Text("Rename App") },
          text = {
            OutlinedTextField(
              value = renameDraft,
              onValueChange = { renameDraft = it.take(30) },
              label = { Text("Custom name (blank to reset)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          },
          confirmButton = {
            Button(
              onClick = {
                viewModel.renameApp(target, renameDraft)
                renameTargetApp = null
              },
            ) { Text("Save") }
          },
          dismissButton = {
            TextButton(onClick = { renameTargetApp = null }) { Text("Cancel", color = Color(0xFFD6E0F5)) }
          },
        )
      }

      settingsSheetTab?.let { tab ->
        AdiSettingsSheet(
          uiState = uiState,
          initialTab = tab,
          onUpdateCustomization = viewModel::updateCustomization,
          onKeyDraftChange = viewModel::onGeminiKeyDraftChange,
          onSaveKey = viewModel::saveGeminiKey,
          onOpenAiStudio = {
            val intent = Intent(
              Intent.ACTION_VIEW,
              Uri.parse(MainScreenViewModel.GEMINI_API_KEY_URL),
            )
            runCatching { context.startActivity(intent) }
          },
          onApplyDetectedKey = viewModel::applyDetectedClipboardKey,
          onDismissDetectedKey = viewModel::dismissDetectedClipboardKey,
          onProxyTokenDraftChange = viewModel::onProxyTokenDraftChange,
          onSaveProxyToken = viewModel::saveProxyToken,
          onOpenFullSettings = {
            settingsSheetTab = null
            context.startActivity(Intent(context, AdiSettingsActivity::class.java))
          },
          onOpenAccessibility = {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
          },
          onOpenOverlay = {
            val intent = Intent(
              Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
              Uri.parse("package:${context.packageName}"),
            )
            context.startActivity(intent)
          },
          onOpenDefaultLauncher = {
            context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
          },
          onOpenNotificationAccess = {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
          },
          onRequestContacts = {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
          },
          onOpenDisplaySettings = {
            context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS))
          },
          onOpenWallpaperPicker = viewModel::openWallpaperPicker,
          onUnhideAllApps = viewModel::unhideAllApps,
          onDismiss = { settingsSheetTab = null },
        )
      }

      AnimatedVisibility(
        visible = wakeState == WakeState.AWAKE_LISTENING_COMMAND,
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.92f, animationSpec = tween(260)),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180)),
      ) {
        AdiWakeEffectOverlay(
          transcript = wakeTranscript,
          rmsLevel = wakeRms,
          reduceMotion = effectiveReduceMotion,
          onSuggestionClick = { suggestion ->
            triggerHaptic()
            voiceWakeManager.dismissWake()
            viewModel.submitPrompt(suggestion)
          },
          onCancel = { voiceWakeManager.dismissWake() },
        )
      }
    }
  }
}

@Composable
private fun AdiAmbientBackground(
  isAgentActive: Boolean,
  reduceMotion: Boolean,
  highContrast: Boolean,
  ultraLowPower: Boolean = false,
  useSystemWallpaper: Boolean = true,
  primaryColor: Color = AccentBlue,
  secondaryColor: Color = AccentViolet,
  tertiaryColor: Color = AccentCyan,
) {
  val staticMode = reduceMotion || ultraLowPower
  val phase: Float
  val pulse: Float

  if (staticMode) {
    phase = 0f
    pulse = 1f
  } else {
    val transition = rememberInfiniteTransition(label = "ambient_orbs")
    val animPhase by transition.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 16_000, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "orb_phase",
    )
    val animPulse by transition.animateFloat(
      initialValue = 0.85f,
      targetValue = 1.15f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 4_500, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "orb_pulse",
    )
    phase = animPhase
    pulse = animPulse
  }

  val activeBoost = if (isAgentActive) 1.35f else 1f
  val bgBrush = when {
    ultraLowPower -> Brush.verticalGradient(listOf(Color.Black, Color.Black))
    useSystemWallpaper -> Brush.verticalGradient(
      listOf(
        Color(0x9E050812),
        Color(0x38050812),
        Color(0x55050812),
        Color(0xC2050812),
      ),
    )
    highContrast -> Brush.verticalGradient(listOf(Color(0xFF04060B), Color(0xFF070A12)))
    else -> Brush.verticalGradient(listOf(DeepBgTop, DeepBgBottom))
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(bgBrush)
      .drawWithCache {
        val step = 56.dp.toPx()
        val radius = 1.2.dp.toPx()
        val dotPath = Path().apply {
          var y = step / 2f
          while (y < size.height) {
            var x = step / 2f
            while (x < size.width) {
              addOval(
                Rect(
                  left = x - radius,
                  top = y - radius,
                  right = x + radius,
                  bottom = y + radius,
                ),
              )
              x += step
            }
            y += step
          }
        }
        onDrawBehind {
          if (!highContrast && !ultraLowPower) {
            drawPath(dotPath, color = Color.White.copy(alpha = 0.035f))
          }
        }
      },
  ) {
    if (!highContrast && !ultraLowPower) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        val orb1Center = Offset(
          x = w * (0.22f + 0.08f * cos(phase)),
          y = h * (0.20f + 0.05f * sin(phase)),
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              primaryColor.copy(alpha = (0.30f * activeBoost).coerceAtMost(0.5f)),
              Color.Transparent,
            ),
            center = orb1Center,
            radius = w * 0.65f * pulse,
          ),
          radius = w * 0.65f * pulse,
          center = orb1Center,
        )

        val orb2Center = Offset(
          x = w * (0.82f + 0.07f * sin(phase)),
          y = h * (0.48f + 0.06f * cos(phase)),
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              secondaryColor.copy(alpha = (0.24f * activeBoost).coerceAtMost(0.45f)),
              Color.Transparent,
            ),
            center = orb2Center,
            radius = w * 0.62f,
          ),
          radius = w * 0.62f,
          center = orb2Center,
        )

        val orb3Center = Offset(
          x = w * (0.48f + 0.06f * cos(phase + 1.2f)),
          y = h * 0.88f,
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              tertiaryColor.copy(alpha = 0.16f),
              Color.Transparent,
            ),
            center = orb3Center,
            radius = w * 0.70f,
          ),
          radius = w * 0.70f,
          center = orb3Center,
        )
      }
    }
  }
}

@Composable
private fun AdiHeaderBadge(
  isAgentActive: Boolean,
  isReady: Boolean,
  isVoiceWakeActive: Boolean = false,
) {
  val dotColor by animateColorAsState(
    targetValue = when {
      isAgentActive -> AccentCyan
      isVoiceWakeActive -> AccentViolet
      isReady -> Color(0xFF4ADE80)
      else -> AccentBlue
    },
    label = "status_dot",
  )

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      modifier = Modifier
        .size(9.dp)
        .clip(CircleShape)
        .background(dotColor),
    )
    Text(
      text = when {
        isAgentActive -> "Adi • Working"
        isVoiceWakeActive -> "Adi • Say \"Adi\""
        else -> "Adi"
      },
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
      color = Color.White,
    )
  }
}

@Composable
private fun GlowingCommandBar(
  prompt: String,
  isAgentActive: Boolean,
  highContrast: Boolean,
  fontFamily: FontFamily,
  barCornerDp: Int = 26,
  primaryColor: Color = AccentCyan,
  secondaryColor: Color = AccentBlue,
  tertiaryColor: Color = AccentViolet,
  onPromptChange: (String) -> Unit,
  onSubmit: () -> Unit,
  onVoiceClick: () -> Unit,
) {
  val borderBrush = Brush.linearGradient(
    colors = when {
      highContrast -> listOf(Color.White, Color.White)
      isAgentActive -> listOf(primaryColor, tertiaryColor, secondaryColor)
      else -> listOf(
        secondaryColor.copy(alpha = 0.65f),
        tertiaryColor.copy(alpha = 0.45f),
        primaryColor.copy(alpha = 0.65f),
      )
    },
  )

  OutlinedTextField(
    value = prompt,
    onValueChange = onPromptChange,
    modifier = Modifier
      .fillMaxWidth()
      .border(width = 1.2.dp, brush = borderBrush, shape = RoundedCornerShape(barCornerDp.dp)),
    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = fontFamily, color = Color.White),
    placeholder = {
      Text(
        text = "Ask Adi anything...",
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        color = SubtleText.copy(alpha = 0.85f),
      )
    },
    singleLine = true,
    shape = RoundedCornerShape(barCornerDp.dp),
    colors = OutlinedTextFieldDefaults.colors(
      focusedTextColor = Color.White,
      unfocusedTextColor = Color.White,
      cursorColor = AccentCyan,
      focusedContainerColor = if (highContrast) HighContrastFill else Color(0xCC0A101F),
      unfocusedContainerColor = if (highContrast) HighContrastFill else Color(0xA60A101F),
      focusedBorderColor = Color.Transparent,
      unfocusedBorderColor = Color.Transparent,
    ),
    leadingIcon = {
      Icon(
        imageVector = Icons.Default.Search,
        contentDescription = null,
        tint = AccentCyan,
      )
    },
    trailingIcon = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        if (prompt.isNotEmpty()) {
          IconButton(onClick = { onPromptChange("") }) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Clear",
              tint = SubtleText,
            )
          }
        } else {
          IconButton(onClick = onVoiceClick) {
            Icon(
              imageVector = Icons.Default.Mic,
              contentDescription = "Voice command",
              tint = AccentCyan,
            )
          }
        }
        IconButton(onClick = onSubmit) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Send,
            contentDescription = "Run command",
            tint = AccentBlue,
          )
        }
      }
    },
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
    keyboardActions = KeyboardActions(onGo = { onSubmit() }),
  )
}

@Composable
private fun NotificationPeekCard(
  notif: NotificationPeek,
  fill: Color,
  border: Color,
  onOpen: () -> Unit,
  onAiReply: () -> Unit,
  onDismiss: () -> Unit,
) {
  Surface(
    onClick = onOpen,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = fill,
    border = BorderStroke(1.dp, border),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
        Text(
          text = "${notif.appName} • ${notif.title}",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          color = AccentCyan,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (notif.text.isNotEmpty()) {
          Text(
            text = notif.text,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      TextButton(onClick = onAiReply) {
        Text("Reply", color = AccentBlue)
      }
      IconButton(onClick = onDismiss) {
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = "Dismiss notification",
          tint = SubtleText,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun GlassChip(
  label: String,
  fill: Color,
  border: Color,
  onClick: () -> Unit,
) {
  AssistChip(
    onClick = onClick,
    label = {
      Text(
        text = label,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        color = Color.White,
      )
    },
    shape = RoundedCornerShape(16.dp),
    colors = AssistChipDefaults.assistChipColors(containerColor = fill),
    border = BorderStroke(1.dp, border),
  )
}

@Composable
private fun OrchestratorStatusBanner(
  orchestratorState: OrchestratorState,
  fallbackStatus: String?,
  onDismiss: () -> Unit,
  onCancel: () -> Unit,
) {
  when (orchestratorState) {
    is OrchestratorState.Planning -> {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0x401D2B4A)),
        border = BorderStroke(1.dp, AccentBlue.copy(alpha = 0.5f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Adi is planning: \"${orchestratorState.prompt}\"",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
          )
          LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth(),
            color = AccentCyan,
            trackColor = Color(0x33FFFFFF),
          )
        }
      }
    }
    is OrchestratorState.Running -> {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0x401D2B4A)),
        border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.5f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Step ${orchestratorState.stepIndex + 1}/${orchestratorState.totalSteps}: ${orchestratorState.message}",
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onCancel) {
              Text("Stop", color = Color(0xFFFF8A80))
            }
          }
          LinearProgressIndicator(
            progress = { (orchestratorState.stepIndex + 1f) / orchestratorState.totalSteps.coerceAtLeast(1) },
            modifier = Modifier.fillMaxWidth(),
            color = AccentCyan,
            trackColor = Color(0x33FFFFFF),
          )
        }
      }
    }
    is OrchestratorState.Completed -> {
      StatusCard(text = orchestratorState.summary, isError = false, onDismiss = onDismiss)
    }
    is OrchestratorState.Error -> {
      StatusCard(text = orchestratorState.message, isError = true, onDismiss = onDismiss)
    }
    OrchestratorState.Idle, is OrchestratorState.AwaitingConfirmation -> {
      if (fallbackStatus != null) {
        StatusCard(text = fallbackStatus, isError = false, onDismiss = onDismiss)
      }
    }
  }
}

@Composable
private fun StatusCard(
  text: String,
  isError: Boolean,
  onDismiss: () -> Unit,
) {
  val containerColor = if (isError) Color(0x557F1D1D) else Color(0x361E293B)
  val borderColor = if (isError) Color(0x88FCA5A5) else GlassBorder

  Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    border = BorderStroke(1.dp, borderColor),
    shape = RoundedCornerShape(16.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White,
        modifier = Modifier.weight(1f),
      )
      IconButton(onClick = onDismiss) {
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = "Dismiss",
          tint = SubtleText,
        )
      }
    }
  }
}

@Composable
private fun AppDrawerSheet(
  apps: List<AppInfo>,
  pinnedPackages: Set<String>,
  focusMode: Boolean = false,
  showCategories: Boolean = true,
  showScrubber: Boolean = true,
  showLabels: Boolean = true,
  showSearch: Boolean = true,
  columnsCount: Int = 0,
  sortOrder: AdiDrawerSort = AdiDrawerSort.A_Z,
  autoLaunchSingle: Boolean = false,
  monochrome: Boolean = false,
  iconSize: Dp,
  iconShape: Shape,
  query: String,
  onQueryChange: (String) -> Unit,
  onAppClick: (AppInfo) -> Unit,
  onAppLongClick: (AppInfo) -> Unit,
) {
  var selectedCategory by remember { mutableStateOf(AppCategory.ALL) }
  val gridState = rememberLazyGridState()
  val scope = rememberCoroutineScope()
  var activeScrubLetter by remember { mutableStateOf<Char?>(null) }

  val filtered = remember(apps, query, selectedCategory, sortOrder) {
    val q = query.trim()
    val matching = apps.filter { app ->
      val catMatch = !showCategories || selectedCategory == AppCategory.ALL || app.category == selectedCategory
      val queryMatch = q.isEmpty() || app.label.contains(q, ignoreCase = true)
      catMatch && queryMatch
    }
    when (sortOrder) {
      AdiDrawerSort.A_Z -> matching.sortedBy { it.label.lowercase() }
      AdiDrawerSort.Z_A -> matching.sortedByDescending { it.label.lowercase() }
      AdiDrawerSort.CATEGORY -> matching.sortedWith(compareBy({ it.category.ordinal }, { it.label.lowercase() }))
    }
  }

  val letters = remember(filtered) {
    filtered.mapNotNull { it.label.firstOrNull()?.uppercaseChar() }.distinct()
  }

  LaunchedEffect(query, filtered, autoLaunchSingle) {
    if (autoLaunchSingle && query.trim().length >= 2 && filtered.size == 1) {
      onAppClick(filtered.first())
    }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .height(580.dp)
      .padding(horizontal = 16.dp),
  ) {
    // Smart Category Tabs (Smart Launcher style)
    if (showCategories) {
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        items(AppCategory.entries) { category ->
          FilterChip(
            selected = selectedCategory == category,
            onClick = { selectedCategory = category },
            label = { Text(category.title) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = AccentBlue.copy(alpha = 0.28f),
              selectedLabelColor = AccentCyan,
              labelColor = SubtleText,
            ),
          )
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
    }

    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
    ) {
      val gridColumns = if (columnsCount > 0) GridCells.Fixed(columnsCount) else GridCells.Adaptive(minSize = 84.dp)
      LazyVerticalGrid(
        state = gridState,
        columns = gridColumns,
        contentPadding = PaddingValues(end = if (showScrubber) 26.dp else 0.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        items(filtered, key = { if (it.activityName != null) "${it.packageName}/${it.activityName}" else it.packageName }) { app ->
          val isDistraction = focusMode && (app.category == AppCategory.SOCIAL || app.category == AppCategory.MEDIA)
          AppGridItem(
            app = app,
            iconSize = iconSize,
            iconShape = iconShape,
            showLabel = showLabels,
            monochrome = monochrome,
            labelColor = Color.White,
            isPinned = app.packageName in pinnedPackages,
            onClick = { onAppClick(app) },
            onLongClick = { onAppLongClick(app) },
            modifier = if (isDistraction) Modifier.alpha(0.42f) else Modifier,
          )
        }
      }

      // Niagara-inspired A-Z Alphabet Scrubber on right edge
      if (showScrubber && letters.size > 2) {
        Column(
          modifier = Modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .width(24.dp)
            .padding(vertical = 8.dp)
            .pointerInput(letters, filtered) {
              detectVerticalDragGestures(
                onDragEnd = { activeScrubLetter = null },
                onDragCancel = { activeScrubLetter = null },
              ) { change, _ ->
                change.consume()
                val ratio = (change.position.y / size.height.toFloat()).coerceIn(0f, 0.999f)
                val letter = letters[(ratio * letters.size).toInt().coerceIn(0, letters.lastIndex)]
                activeScrubLetter = letter
                val idx = filtered.indexOfFirst {
                  it.label.firstOrNull()?.uppercaseChar() == letter
                }
                if (idx >= 0) {
                  scope.launch { gridState.scrollToItem(idx) }
                }
              }
            },
          verticalArrangement = Arrangement.SpaceEvenly,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          letters.forEach { ch ->
            Text(
              text = ch.toString(),
              style = MaterialTheme.typography.labelSmall,
              color = if (activeScrubLetter == ch) AccentCyan else SubtleText.copy(alpha = 0.7f),
              modifier = Modifier.pointerInput(ch, filtered) {
                detectTapGestures {
                  val idx = filtered.indexOfFirst {
                    it.label.firstOrNull()?.uppercaseChar() == ch
                  }
                  if (idx >= 0) {
                    scope.launch { gridState.animateScrollToItem(idx) }
                  }
                }
              },
            )
          }
        }
      }

      activeScrubLetter?.let { ch ->
        Surface(
          modifier = Modifier.align(Alignment.Center),
          shape = CircleShape,
          color = AccentBlue.copy(alpha = 0.85f),
        ) {
          Text(
            text = ch.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
          )
        }
      }
    }

    // Bottom-anchored search bar for effortless one-handed reach
    if (showSearch) {
      Spacer(modifier = Modifier.height(8.dp))
      OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 16.dp),
        placeholder = { Text("Search apps (long-press to pin)...", color = SubtleText) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedTextColor = Color.White,
          unfocusedTextColor = Color.White,
          cursorColor = AccentCyan,
          focusedContainerColor = Color(0xFF131C30),
          unfocusedContainerColor = Color(0xFF101829),
          focusedBorderColor = AccentCyan.copy(alpha = 0.65f),
          unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
        ),
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = AccentCyan) },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }) {
              Icon(Icons.Default.Close, contentDescription = "Clear", tint = SubtleText)
            }
          }
        },
      )
    } else {
      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

private val MonochromeFilter = ColorFilter.colorMatrix(
  ColorMatrix().apply { setToSaturation(0f) },
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppGridItem(
  app: AppInfo,
  onClick: () -> Unit,
  iconSize: Dp = 48.dp,
  iconShape: Shape = CircleShape,
  textOnly: Boolean = false,
  showLabel: Boolean = true,
  monochrome: Boolean = false,
  labelColor: Color = Color.White,
  onLongClick: (() -> Unit)? = null,
  isPinned: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val bitmap = app.iconBitmap

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick,
      )
      .padding(vertical = if (textOnly) 10.dp else 6.dp, horizontal = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    if (!textOnly) {
      Box(contentAlignment = Alignment.TopEnd) {
        if (bitmap != null) {
          Image(
            bitmap = bitmap,
            contentDescription = app.label,
            colorFilter = if (monochrome) MonochromeFilter else null,
            modifier = Modifier
              .size(iconSize)
              .clip(iconShape),
          )
        } else {
          Box(
            modifier = Modifier
              .size(iconSize)
              .clip(iconShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = app.label.take(1).uppercase(),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
        if (isPinned) {
          Box(
            modifier = Modifier
              .size(10.dp)
              .clip(CircleShape)
              .background(AccentCyan),
          )
        }
      }
    }

    if (showLabel || textOnly) {
      Text(
        text = app.label,
        style = if (textOnly) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
        color = labelColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun AdiWelcomeScreen(
  uiState: LauncherUiState,
  reduceMotion: Boolean,
  onRequestRuntimePermissions: () -> Unit,
  onOpenDefaultLauncher: () -> Unit,
  onOpenAccessibility: () -> Unit,
  onOpenOverlay: () -> Unit,
  onOpenNotificationAccess: () -> Unit,
  onContinue: () -> Unit,
) {
  var showPermissionsStep by remember { mutableStateOf(false) }

  Box(modifier = Modifier.fillMaxSize()) {
    AdiAmbientBackground(
      isAgentActive = true,
      reduceMotion = reduceMotion,
      highContrast = false,
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 28.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      if (!showPermissionsStep) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Welcome to Adi",
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
          )
          Text(
            text = "Your clean, agentic AI Android launcher.",
            style = MaterialTheme.typography.bodyLarge,
            color = AccentCyan,
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          WelcomeTipCard(
            title = "Press & Hold Home (2s) for Settings",
            body = "The home screen stays clean. Press and hold empty space for 2 seconds anytime to add widgets, change icon shapes, set fonts, or open Setup & Guide.",
          )
          WelcomeTipCard(
            title = "AI Command Bar & Voice",
            body = "Type or tap Mic for instant app launches, calls, alarms, YouTube, Maps, or multi-step Gemini automation.",
          )
          WelcomeTipCard(
            title = "One-Handed Gestures",
            body = "Swipe up for All Apps (Categories + A–Z Scrubber), swipe down for Notifications, double-tap to Lock, and long-press any app to Pin or Hide.",
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = {
              showPermissionsStep = true
              if (!uiState.isVoiceGranted || !uiState.isContactsGranted) {
                onRequestRuntimePermissions()
              }
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Grant Permissions & Continue")
          }
          OutlinedButton(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Skip & Set Up Manually Later", color = Color.White)
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Required Permissions",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
          )
          Text(
            text = "Grant these once so Adi can automate apps, read notifications, and search contacts. You can also set them manually later (hold Home 2s -> Setup & AI).",
            style = MaterialTheme.typography.bodySmall,
            color = SubtleText,
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OnboardingPermissionRow(
            title = "Voice & Contacts Access",
            subtitle = "Speech commands and instant contact calling",
            granted = uiState.isVoiceGranted && uiState.isContactsGranted,
            onClick = onRequestRuntimePermissions,
          )
          OnboardingPermissionRow(
            title = "Default Home Launcher",
            subtitle = "Pressing Home opens Adi",
            granted = uiState.isDefaultLauncher,
            onClick = onOpenDefaultLauncher,
          )
          OnboardingPermissionRow(
            title = "Accessibility Agent",
            subtitle = "Cross-app clicks, typing, gestures & screen lock",
            granted = uiState.isAccessibilityEnabled,
            onClick = onOpenAccessibility,
          )
          OnboardingPermissionRow(
            title = "Floating Overlay",
            subtitle = "Live Stop pill while tasks run",
            granted = uiState.isOverlayGranted,
            onClick = onOpenOverlay,
          )
          OnboardingPermissionRow(
            title = "Notification Peek Access",
            subtitle = "Show recent messages on home with AI Reply",
            granted = uiState.isNotificationAccessGranted,
            onClick = onOpenNotificationAccess,
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          val nextMissingAction: (() -> Unit)? = when {
            !uiState.isVoiceGranted || !uiState.isContactsGranted -> onRequestRuntimePermissions
            !uiState.isDefaultLauncher -> onOpenDefaultLauncher
            !uiState.isAccessibilityEnabled -> onOpenAccessibility
            !uiState.isOverlayGranted -> onOpenOverlay
            !uiState.isNotificationAccessGranted -> onOpenNotificationAccess
            else -> null
          }
          if (nextMissingAction != null) {
            Button(
              onClick = nextMissingAction,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Grant Next Permission")
            }
          }
          OutlinedButton(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = if (nextMissingAction == null) "Enter Adi Home" else "Finish Later (Manual Setup) -> Enter Home",
              color = Color.White,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun OnboardingPermissionRow(
  title: String,
  subtitle: String,
  granted: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = GlassFill,
    border = BorderStroke(1.dp, if (granted) AccentCyan.copy(alpha = 0.65f) else GlassBorder),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
          color = Color.White,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = SubtleText,
        )
      }
      if (granted) {
        Icon(
          imageVector = Icons.Default.Check,
          contentDescription = "Granted",
          tint = AccentCyan,
          modifier = Modifier.size(20.dp),
        )
      } else {
        Text(
          text = "Grant",
          style = MaterialTheme.typography.labelMedium,
          color = AccentBlue,
        )
      }
    }
  }
}

@Composable
private fun WelcomeTipCard(
  title: String,
  body: String,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = GlassFill,
    border = BorderStroke(1.dp, GlassBorder),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = AccentCyan,
      )
      Text(
        text = body,
        style = MaterialTheme.typography.bodySmall,
        color = Color.White,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeLongPressMenuSheet(
  cfg: LauncherCustomization,
  onUpdateCustomization: ((LauncherCustomization) -> LauncherCustomization) -> Unit,
  onOpenTab: (SettingsTab) -> Unit,
  onOpenWallpaperPicker: () -> Unit,
  onOpenFullSettings: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = DeepBgBottom,
    contentColor = Color.White,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "Customize Adi Home",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        color = Color.White,
      )

      Text(
        text = "Change Icon Shape",
        style = MaterialTheme.typography.labelLarge,
        color = AccentCyan,
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(AdiIconShape.entries) { shape ->
          FilterChip(
            selected = cfg.iconShape == shape,
            onClick = { onUpdateCustomization { it.copy(iconShape = shape) } },
            label = { Text(shape.label) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = AccentBlue.copy(alpha = 0.28f),
              selectedLabelColor = AccentCyan,
              labelColor = SubtleText,
            ),
          )
        }
      }

      val sheetContext = LocalContext.current
      HomeMenuActionRow("Adi Lock Screen (3D & Depth)", "Launch 3D tilt-parallax clock & AOD showcase") {
        onDismiss()
        sheetContext.startActivity(Intent(sheetContext, AdiLockScreenActivity::class.java))
      }
      HomeMenuActionRow("Open Full Adi Settings App", "Search all AI, battery, focus & system settings") {
        onOpenFullSettings()
      }
      HomeMenuActionRow("Add / Manage Widgets", "Clock, battery, notifications, dock") {
        onOpenTab(SettingsTab.WIDGETS)
      }
      HomeMenuActionRow("Text & Font", "Font family, text size, bold clock") {
        onOpenTab(SettingsTab.TEXT_FONT)
      }
      HomeMenuActionRow("Accessibility Controls", "High contrast, reduce motion, haptics") {
        onOpenTab(SettingsTab.ACCESSIBILITY)
      }
      HomeMenuActionRow("Setup & AI Settings", "Default home, Accessibility, Gemini key") {
        onOpenTab(SettingsTab.SETUP)
      }
      HomeMenuActionRow("How-To Guide", "Quick tutorial on Adi gestures & AI") {
        onOpenTab(SettingsTab.TUTORIAL)
      }
      HomeMenuActionRow("Change Wallpaper", "Pick system home wallpaper") {
        onOpenWallpaperPicker()
      }
    }
  }
}

@Composable
private fun AdiWakeEffectOverlay(
  transcript: String,
  rmsLevel: Float,
  reduceMotion: Boolean,
  onSuggestionClick: (String) -> Unit,
  onCancel: () -> Unit,
) {
  val pulse: Float = if (reduceMotion) {
    1f
  } else {
    val infinite = rememberInfiniteTransition(label = "adi_wake_ring")
    val anim by infinite.animateFloat(
      initialValue = 0.90f,
      targetValue = 1.20f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 1_100, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "wake_pulse",
    )
    anim
  }

  val energy = (pulse + rmsLevel * 0.45f).coerceIn(0.85f, 1.55f)
  val suggestions = remember {
    listOf("Open YouTube", "Set 7 AM alarm", "Focus mode", "Open Wi-Fi")
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            Color(0xC8050812),
            Color(0xE00A1226),
            Color(0xF0071A2E),
          ),
        ),
      )
      .pointerInput(Unit) {
        detectTapGestures(onTap = { onCancel() })
      },
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      Box(
        modifier = Modifier.size(220.dp),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val center = Offset(size.width / 2f, size.height / 2f)
          val baseRadius = size.minDimension * 0.28f

          // Outer radiant aura
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                AccentCyan.copy(alpha = 0.34f),
                AccentViolet.copy(alpha = 0.18f),
                Color.Transparent,
              ),
              center = center,
              radius = baseRadius * 2.15f * energy,
            ),
            radius = baseRadius * 2.15f * energy,
            center = center,
          )
          // Mid glowing ring
          drawCircle(
            color = AccentBlue.copy(alpha = 0.32f),
            radius = baseRadius * 1.38f * energy,
            center = center,
          )
          // Inner vibrant core ring
          drawCircle(
            brush = Brush.linearGradient(listOf(AccentCyan, AccentViolet)),
            radius = baseRadius * 0.92f * (0.95f + rmsLevel * 0.20f),
            center = center,
          )
        }
        Icon(
          imageVector = Icons.Default.Mic,
          contentDescription = "Listening",
          tint = Color(0xFF04101C),
          modifier = Modifier.size(44.dp),
        )
      }

      Text(
        text = "I'm listening…",
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        color = Color.White,
      )
      Text(
        text = transcript.ifBlank { "Say \"Adi\" or tell me what workflow to run" },
        style = MaterialTheme.typography.bodyLarge,
        color = if (transcript.isBlank()) SubtleText else AccentCyan,
        textAlign = TextAlign.Center,
      )

      if (transcript.isBlank()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(suggestions) { prompt ->
            GlassChip(
              label = prompt,
              fill = GlassFill,
              border = AccentCyan.copy(alpha = 0.45f),
              onClick = { onSuggestionClick(prompt) },
            )
          }
        }
      }

      OutlinedButton(
        onClick = onCancel,
        border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.65f)),
      ) {
        Text("Cancel", color = Color.White)
      }
    }
  }
}

@Composable
private fun HomeMenuActionRow(
  title: String,
  subtitle: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = GlassFill,
    border = BorderStroke(1.dp, GlassBorder),
  ) {
    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
        color = Color.White,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = SubtleText,
      )
    }
  }
}
