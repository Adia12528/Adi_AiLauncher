package com.aioperatingsys.adi.ui.lock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aioperatingsys.adi.agent.notifications.AdiNotificationListenerService
import com.aioperatingsys.adi.data.prefs.AdiAccentTheme
import com.aioperatingsys.adi.data.prefs.AdiLockClockStyle
import com.aioperatingsys.adi.data.prefs.AdiLockWallpaperEffect
import com.aioperatingsys.adi.data.prefs.LauncherPrefsStore
import com.aioperatingsys.adi.data.weather.AdiWeatherRepository
import com.aioperatingsys.adi.ui.media.AdiMediaCard
import com.aioperatingsys.adi.ui.theme.AdiThemeAmbientParticles
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Flagship customizable Adi Lock Screen & Always-On Clock Showcase.
 * Features real 3D tilt-parallax (SensorManager), 4 clock styles (Stacked Depth,
 * Minimal, Analog Glass, Neon Glow), 4 wallpaper effects (3D Tilt Parallax,
 * Aurora Glow, Glass Vignette, OLED Black), live weather, battery & notifications.
 * Respects Android's real biometric/PIN keyguard (never bypasses OS security).
 */
class AdiLockScreenActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    super.onCreate(savedInstanceState)

    val prefs = getSharedPreferences("adi_secure_prefs", Context.MODE_PRIVATE)
    val store = LauncherPrefsStore(prefs)
    val cfg = store.load()

    setContent {
      MaterialTheme(
        colorScheme = darkColorScheme(
          primary = Color(0xFF5EEAD4),
          background = Color.Transparent,
          surface = Color(0xCC0B1120),
        ),
      ) {
        AdiLockScreenContent(
          initialCfg = cfg,
          onLoadCfg = { store.load() },
          onSaveCfg = { store.save(it) },
          onUnlock = { finish() },
        )
      }
    }
  }
}

@Composable
private fun AdiLockScreenContent(
  initialCfg: com.aioperatingsys.adi.data.prefs.LauncherCustomization,
  onLoadCfg: () -> com.aioperatingsys.adi.data.prefs.LauncherCustomization,
  onSaveCfg: (com.aioperatingsys.adi.data.prefs.LauncherCustomization) -> Unit,
  onUnlock: () -> Unit,
) {
  var cfg by remember { mutableStateOf(initialCfg) }
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val haptics = LocalHapticFeedback.current
  val notifs by AdiNotificationListenerService.notifications.collectAsState()
  val activeMedia by AdiNotificationListenerService.activeMedia.collectAsState()
  var weather by remember { mutableStateOf(AdiWeatherRepository.loadCached(context)) }
  var feedbackText by remember { mutableStateOf<String?>(null) }
  var feedbackNonce by remember { mutableStateOf(0) }

  fun showFeedback(msg: String) {
    feedbackText = msg
    feedbackNonce++
  }

  // Prevent accidental Back button/gesture from dismissing the Lock Screen
  BackHandler {
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    showFeedback("Swipe up or tap Unlock")
  }

  LaunchedEffect(feedbackNonce) {
    if (feedbackText != null) {
      delay(1600L)
      feedbackText = null
    }
  }

  // Reload customization if user returns from AdiSettingsActivity (singleTop)
  DisposableEffect(lifecycleOwner) {
    val obs = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        cfg = onLoadCfg()
      }
    }
    lifecycleOwner.lifecycle.addObserver(obs)
    onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
  }

  LaunchedEffect(cfg.lockShowWeather, cfg.weatherCity) {
    if (cfg.lockShowWeather) {
      weather = AdiWeatherRepository.fetchIfStale(context, cfg.weatherCity)
    }
  }

  var now by remember { mutableStateOf(LocalDateTime.now()) }
  var batteryState by remember { mutableStateOf(readBatteryStatus(context)) }
  val (batteryPercent, isCharging) = batteryState

  // Live battery & charging updates while Lock Screen is visible
  DisposableEffect(context) {
    val rx = object : BroadcastReceiver() {
      override fun onReceive(c: Context?, intent: Intent?) {
        intent ?: return
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else batteryState.first
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        batteryState = pct to charging
      }
    }
    runCatching { context.registerReceiver(rx, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }
    onDispose { runCatching { context.unregisterReceiver(rx) } }
  }

  // Smooth swipe-up drag-to-unlock state
  var rawDragY by remember { mutableFloatStateOf(0f) }
  var isDragging by remember { mutableStateOf(false) }
  var unlocking by remember { mutableStateOf(false) }
  val dragOffsetY by animateFloatAsState(
    targetValue = rawDragY,
    animationSpec = if (isDragging) spring(stiffness = Spring.StiffnessHigh) else spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "lock_drag_y",
  )

  fun triggerUnlock() {
    if (unlocking) return
    unlocking = true
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    onUnlock()
  }

  // Hardware Flashlight / Torch controller (no camera permission needed on API 31+)
  val cameraMgr = remember(context) { context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager }
  val torchCameraId = remember(cameraMgr) {
    runCatching {
      cameraMgr?.cameraIdList?.firstOrNull { id ->
        val chars = cameraMgr.getCameraCharacteristics(id)
        chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
          chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
      }
    }.getOrNull()
  }
  var torchOn by remember { mutableStateOf(false) }

  DisposableEffect(cameraMgr, torchCameraId) {
    if (cameraMgr == null || torchCameraId == null) {
      return@DisposableEffect onDispose {}
    }
    val callback = object : CameraManager.TorchCallback() {
      override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
        if (cameraId == torchCameraId) torchOn = enabled
      }
    }
    runCatching { cameraMgr.registerTorchCallback(callback, Handler(Looper.getMainLooper())) }
    onDispose {
      runCatching { cameraMgr.unregisterTorchCallback(callback) }
    }
  }

  // Real 3D tilt parallax values from device accelerometer/gravity sensor
  var tiltX by remember { mutableFloatStateOf(0f) }
  var tiltY by remember { mutableFloatStateOf(0f) }

  val useTilt = cfg.lockWallpaperEffect == AdiLockWallpaperEffect.DEPTH_PARALLAX

  DisposableEffect(context, lifecycleOwner, useTilt) {
    val sensorMgr = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val sensor = sensorMgr?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val listener = object : SensorEventListener {
      override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val targetX = (-event.values[0] / 9.8f).coerceIn(-1f, 1f)
        val targetY = ((event.values[1] - 4.5f) / 9.8f).coerceIn(-1f, 1f)
        // Smooth low-pass filter so parallax glides like silk
        tiltX = tiltX * 0.86f + targetX * 0.14f
        tiltY = tiltY * 0.86f + targetY * 0.14f
      }
      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    val obs = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> {
          if (useTilt && sensor != null) {
            sensorMgr.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
          }
        }
        Lifecycle.Event.ON_PAUSE -> {
          sensorMgr?.unregisterListener(listener)
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(obs)
    if (useTilt && sensor != null) {
      sensorMgr.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
    }
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(obs)
      sensorMgr?.unregisterListener(listener)
    }
  }

  // Event-driven minute tick (1s only if seconds explicitly enabled)
  DisposableEffect(context, lifecycleOwner) {
    val tick = object : BroadcastReceiver() {
      override fun onReceive(c: Context?, i: Intent?) {
        now = LocalDateTime.now()
      }
    }
    runCatching { context.registerReceiver(tick, IntentFilter(Intent.ACTION_TIME_TICK)) }
    onDispose { runCatching { context.unregisterReceiver(tick) } }
  }

  LaunchedEffect(cfg.lockShowSeconds) {
    if (cfg.lockShowSeconds) {
      while (true) {
        now = LocalDateTime.now()
        delay(1000L)
      }
    }
  }

  val (accent1, accent2) = when (cfg.accentTheme) {
    AdiAccentTheme.AURORA -> Color(0xFF5EEAD4) to Color(0xFFB388FF)
    AdiAccentTheme.EMERALD -> Color(0xFF34D399) to Color(0xFF2DD4BF)
    AdiAccentTheme.SUNSET -> Color(0xFFFDBA74) to Color(0xFFFB7185)
    AdiAccentTheme.OCEAN -> Color(0xFF38BDF8) to Color(0xFF6366F1)
    AdiAccentTheme.MONO -> Color(0xFFE5E7EB) to Color(0xFF9CA3AF)
  }

  val showAurora = cfg.lockWallpaperEffect == AdiLockWallpaperEffect.AMBIENT_AURORA
  val isOled = cfg.lockWallpaperEffect == AdiLockWallpaperEffect.OLED_AOD

  val phase: Float = if (!showAurora) {
    0f
  } else {
    val transition = rememberInfiniteTransition(label = "lock_aurora")
    val anim by transition.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 14_000, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "aurora_phase",
    )
    anim
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        when {
          isOled -> Brush.verticalGradient(listOf(Color.Black, Color.Black))
          cfg.lockWallpaperEffect == AdiLockWallpaperEffect.GLASS_VIGNETTE -> Brush.verticalGradient(
            listOf(Color(0xD9060912), Color(0x88080D1B), Color(0xE6050811)),
          )
          else -> Brush.verticalGradient(
            listOf(Color(0xAA050812), Color(0x45050812), Color(0xC8050812)),
          )
        },
      )
      .pointerInput(cfg.lockWallpaperEffect) {
        detectTapGestures(
          onLongPress = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            val all = AdiLockWallpaperEffect.entries
            val next = all[(all.indexOf(cfg.lockWallpaperEffect) + 1) % all.size]
            val updated = cfg.copy(lockWallpaperEffect = next)
            cfg = updated
            onSaveCfg(updated)
            showFeedback("Effect: ${next.label}")
          },
        )
      }
      .pointerInput(Unit) {
        detectVerticalDragGestures(
          onDragStart = {
            isDragging = true
          },
          onVerticalDrag = { _, dragAmount ->
            if (unlocking) return@detectVerticalDragGestures
            val next = (rawDragY + dragAmount).coerceAtMost(0f)
            rawDragY = next
            // Unlock immediately on a crisp upward flick or after dragging far enough
            if (next < -260f || (dragAmount < -48f && next < -80f)) {
              triggerUnlock()
            }
          },
          onDragEnd = {
            isDragging = false
            if (rawDragY < -140f) {
              triggerUnlock()
            } else {
              rawDragY = 0f
            }
          },
          onDragCancel = {
            isDragging = false
            rawDragY = 0f
          },
        )
      },
  ) {
    if (showAurora) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val c1 = Offset(w * (0.28f + 0.14f * cos(phase)), h * (0.26f + 0.08f * sin(phase)))
        drawCircle(
          brush = Brush.radialGradient(
            listOf(accent1.copy(alpha = 0.35f), Color.Transparent),
            center = c1,
            radius = w * 0.72f,
          ),
          radius = w * 0.72f,
          center = c1,
        )
        val c2 = Offset(w * (0.76f + 0.10f * sin(phase)), h * (0.58f + 0.09f * cos(phase)))
        drawCircle(
          brush = Brush.radialGradient(
            listOf(accent2.copy(alpha = 0.28f), Color.Transparent),
            center = c2,
            radius = w * 0.68f,
          ),
          radius = w * 0.68f,
          center = c2,
        )
      }
    } else if (useTilt) {
      // Counter-shifting ambient depth halo sells the 3D tilt parallax even on static wallpapers
      Canvas(modifier = Modifier.fillMaxSize()) {
        val haloCenter = Offset(
          x = size.width * 0.5f - tiltX * size.width * 0.08f,
          y = size.height * 0.28f - tiltY * size.height * 0.06f,
        )
        drawCircle(
          brush = Brush.radialGradient(
            listOf(accent1.copy(alpha = 0.20f), Color.Transparent),
            center = haloCenter,
            radius = size.width * 0.62f,
          ),
          radius = size.width * 0.62f,
          center = haloCenter,
        )
      }
    }

    if (!isOled) {
      AdiThemeAmbientParticles(
        theme = cfg.accentTheme,
        animSpeed = cfg.animationSpeed,
        enabled = !cfg.reduceMotion && !cfg.ultraLowPowerMode,
        particleCount = 16,
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
          translationY = dragOffsetY
          alpha = (1f + dragOffsetY / 900f).coerceIn(0.35f, 1f)
        }
        .safeDrawingPadding()
        .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // TOP: Date + Depth 3D Clock + Weather/Battery Pills
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 28.dp)
          .graphicsLayer {
            if (useTilt) {
              rotationY = tiltX * 7f
              rotationX = tiltY * 5f
              translationX = tiltX * 26f
              translationY = tiltY * 18f
              cameraDistance = 14f * density
            }
          },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
          color = Color.White.copy(alpha = 0.88f),
        )

        val shadow = if (cfg.lockDepthShadow) {
          Shadow(color = Color.Black.copy(alpha = 0.55f), offset = Offset(0f, 8f), blurRadius = 22f)
        } else {
          null
        }

        // Tap clock to cycle live between all 4 styles & persist choice
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              val all = AdiLockClockStyle.entries
              val next = all[(all.indexOf(cfg.lockClockStyle) + 1) % all.size]
              val updated = cfg.copy(lockClockStyle = next)
              cfg = updated
              onSaveCfg(updated)
              showFeedback("Clock: ${next.label}")
            }
            .padding(horizontal = 12.dp, vertical = 4.dp),
          contentAlignment = Alignment.Center,
        ) {
          when (cfg.lockClockStyle) {
            AdiLockClockStyle.STACKED_DEPTH -> {
              val hourFmt = if (cfg.clock24Hour) "HH" else "hh"
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy((-4).dp),
              ) {
                Text(
                  text = now.format(DateTimeFormatter.ofPattern(hourFmt)),
                  fontSize = 104.sp,
                  lineHeight = 96.sp,
                  maxLines = 1,
                  softWrap = false,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  style = MaterialTheme.typography.displayLarge.copy(shadow = shadow),
                )
                Text(
                  text = now.format(DateTimeFormatter.ofPattern("mm")),
                  fontSize = 104.sp,
                  lineHeight = 96.sp,
                  maxLines = 1,
                  softWrap = false,
                  fontWeight = FontWeight.Bold,
                  color = accent1.copy(alpha = 0.92f),
                  style = MaterialTheme.typography.displayLarge.copy(shadow = shadow),
                )
              }
            }
            AdiLockClockStyle.MINIMAL_LINE -> {
              val pat = when {
                cfg.clock24Hour && cfg.lockShowSeconds -> "HH:mm:ss"
                cfg.clock24Hour -> "HH:mm"
                cfg.lockShowSeconds -> "h:mm:ss"
                else -> "h:mm"
              }
              Text(
                text = now.format(DateTimeFormatter.ofPattern(pat)),
                fontSize = 72.sp,
                fontWeight = FontWeight.Thin,
                color = Color.White,
                style = MaterialTheme.typography.displayLarge.copy(shadow = shadow),
              )
            }
            AdiLockClockStyle.ANALOG_GLASS -> {
              AnalogGlassClock(now = now, accent = accent1, showSeconds = cfg.lockShowSeconds)
            }
            AdiLockClockStyle.NEON_GLOW -> {
              val pat = if (cfg.clock24Hour) "HH:mm" else "h:mm"
              Text(
                text = now.format(DateTimeFormatter.ofPattern(pat)),
                fontSize = 84.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent1,
                style = MaterialTheme.typography.displayLarge.copy(
                  shadow = Shadow(color = accent1.copy(alpha = 0.75f), offset = Offset.Zero, blurRadius = 38f),
                ),
              )
            }
          }
        }

        // Glance Pills (Weather + Battery / Charging)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (cfg.lockShowWeather && weather != null) {
            LockGlassPill(text = weather!!.formatCompact(cfg.weatherCelsius), color = accent1)
          }
          if (cfg.lockShowBattery) {
            LockGlassPill(
              text = if (isCharging) "⚡ $batteryPercent% Charging" else "$batteryPercent%",
              color = if (isCharging) accent1 else Color.White,
            )
          }
        }
      }

      // MIDDLE: Live Media Now Playing + Notification Peek Stack (tap to expand/collapse)
      if (activeMedia != null || (cfg.lockShowNotifications && notifs.isNotEmpty())) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          activeMedia?.let { media ->
            AdiMediaCard(media = media, accentColor = accent1)
          }
          if (cfg.lockShowNotifications && notifs.isNotEmpty()) {
            var expandedNotifKey by remember { mutableStateOf<String?>(null) }
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              notifs.take(3).forEach { notif ->
                val key = "${notif.packageName}|${notif.title}|${notif.text.hashCode()}"
                val expanded = expandedNotifKey == key
                Surface(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                      expandedNotifKey = if (expanded) null else key
                    },
                  shape = RoundedCornerShape(18.dp),
                  color = if (expanded) Color(0xC20F172A) else Color(0x9E0B1120),
                  border = BorderStroke(
                    1.dp,
                    if (expanded) accent1.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.22f),
                  ),
                ) {
                  Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                      text = "${notif.appName} • ${notif.title}",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                      color = accent1,
                      maxLines = if (expanded) 2 else 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (notif.text.isNotEmpty()) {
                      Text(
                        text = notif.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = if (expanded) 8 else 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      } else {
        Spacer(modifier = Modifier.height(1.dp))
      }

      // BOTTOM: Corner Shortcuts + Swipe-Up Unlock Handle
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (cfg.lockShowShortcuts) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = CircleShape,
              color = Color(0x9E0B1120),
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
            ) {
              IconButton(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  runCatching {
                    context.startActivity(
                      Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                  }
                },
              ) {
                Icon(Icons.Default.CameraAlt, contentDescription = "Camera", tint = Color.White)
              }
            }
            if (torchCameraId != null) {
              Surface(
                shape = CircleShape,
                color = if (torchOn) accent1.copy(alpha = 0.28f) else Color(0x9E0B1120),
                border = BorderStroke(
                  1.dp,
                  if (torchOn) accent1.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.28f),
                ),
              ) {
                IconButton(
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    val target = !torchOn
                    runCatching { cameraMgr?.setTorchMode(torchCameraId, target) }
                      .onSuccess { torchOn = target }
                      .onFailure {
                        android.widget.Toast.makeText(context, "Flashlight unavailable", android.widget.Toast.LENGTH_SHORT).show()
                      }
                  },
                ) {
                  Icon(
                    imageVector = if (torchOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                    contentDescription = if (torchOn) "Turn off flashlight" else "Turn on flashlight",
                    tint = if (torchOn) accent1 else Color.White,
                  )
                }
              }
            }
            Surface(
              shape = CircleShape,
              color = Color(0x9E0B1120),
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
            ) {
              IconButton(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  val all = AdiLockWallpaperEffect.entries
                  val next = all[(all.indexOf(cfg.lockWallpaperEffect) + 1) % all.size]
                  val updated = cfg.copy(lockWallpaperEffect = next)
                  cfg = updated
                  onSaveCfg(updated)
                  showFeedback("Effect: ${next.label}")
                },
              ) {
                Icon(Icons.Default.Palette, contentDescription = "Cycle wallpaper effect", tint = accent1)
              }
            }
            Surface(
              shape = CircleShape,
              color = Color(0x9E0B1120),
              border = BorderStroke(1.dp, accent1.copy(alpha = 0.55f)),
            ) {
              IconButton(
                onClick = { triggerUnlock() },
              ) {
                Icon(Icons.Default.LockOpen, contentDescription = "Unlock", tint = accent1)
              }
            }
          }
        }

        AnimatedVisibility(
          visible = feedbackText != null,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          LockGlassPill(text = feedbackText.orEmpty(), color = accent1)
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Default.KeyboardArrowUp,
            contentDescription = "Swipe up to unlock",
            tint = Color.White.copy(alpha = 0.78f),
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "Swipe up to unlock",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.75f),
          )
          Box(
            modifier = Modifier
              .width(56.dp)
              .height(4.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.55f)),
          )
        }
      }
    }
  }
}

@Composable
private fun AnalogGlassClock(
  now: LocalDateTime,
  accent: Color,
  showSeconds: Boolean,
) {
  Box(
    modifier = Modifier
      .size(196.dp)
      .clip(CircleShape)
      .background(Color(0x800B1120)),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
      val radius = size.minDimension / 2f
      val center = Offset(size.width / 2f, size.height / 2f)

      // Outer glass dial ring
      drawCircle(
        color = Color.White.copy(alpha = 0.35f),
        radius = radius,
        center = center,
        style = Stroke(width = 2.dp.toPx()),
      )

      // 12 hour tick marks
      for (i in 0 until 12) {
        val angle = (i * 30.0 - 90.0) * PI / 180.0
        val inner = if (i % 3 == 0) radius - 16.dp.toPx() else radius - 9.dp.toPx()
        drawLine(
          color = if (i % 3 == 0) accent else Color.White.copy(alpha = 0.6f),
          start = Offset(center.x + (inner * cos(angle)).toFloat(), center.y + (inner * sin(angle)).toFloat()),
          end = Offset(center.x + ((radius - 3.dp.toPx()) * cos(angle)).toFloat(), center.y + ((radius - 3.dp.toPx()) * sin(angle)).toFloat()),
          strokeWidth = if (i % 3 == 0) 3.dp.toPx() else 1.5.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }

      // Hour hand
      val hourAngle = (((now.hour % 12) + now.minute / 60.0) * 30.0 - 90.0) * PI / 180.0
      drawLine(
        color = Color.White,
        start = center,
        end = Offset(
          center.x + (radius * 0.50f * cos(hourAngle)).toFloat(),
          center.y + (radius * 0.50f * sin(hourAngle)).toFloat(),
        ),
        strokeWidth = 5.dp.toPx(),
        cap = StrokeCap.Round,
      )

      // Minute hand
      val minAngle = ((now.minute + now.second / 60.0) * 6.0 - 90.0) * PI / 180.0
      drawLine(
        color = Color.White.copy(alpha = 0.92f),
        start = center,
        end = Offset(
          center.x + (radius * 0.72f * cos(minAngle)).toFloat(),
          center.y + (radius * 0.72f * sin(minAngle)).toFloat(),
        ),
        strokeWidth = 3.5.dp.toPx(),
        cap = StrokeCap.Round,
      )

      // Second hand
      if (showSeconds) {
        val secAngle = (now.second * 6.0 - 90.0) * PI / 180.0
        drawLine(
          color = accent,
          start = center,
          end = Offset(
            center.x + (radius * 0.80f * cos(secAngle)).toFloat(),
            center.y + (radius * 0.80f * sin(secAngle)).toFloat(),
          ),
          strokeWidth = 1.8.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }

      drawCircle(color = accent, radius = 5.dp.toPx(), center = center)
    }
  }
}

@Composable
private fun LockGlassPill(text: String, color: Color) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color(0x9E0B1120),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
      color = color,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
    )
  }
}

private fun readBatteryStatus(context: Context): Pair<Int, Boolean> {
  val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
  val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
  val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
  val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
  val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 100
  val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
  return pct to charging
}
