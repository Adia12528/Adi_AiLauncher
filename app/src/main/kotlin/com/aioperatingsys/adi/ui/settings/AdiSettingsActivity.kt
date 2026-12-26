package com.aioperatingsys.adi.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aioperatingsys.adi.agent.accessibility.AdiAccessibilityService
import com.aioperatingsys.adi.agent.notifications.AdiNotificationListenerService
import com.aioperatingsys.adi.data.memory.AdiMemoryStore
import com.aioperatingsys.adi.data.prefs.AdiAccentTheme
import com.aioperatingsys.adi.data.prefs.AdiAiMode
import com.aioperatingsys.adi.data.prefs.AdiAnimSpeed
import com.aioperatingsys.adi.data.prefs.AdiBarStyle
import com.aioperatingsys.adi.data.prefs.AdiClockAlignment
import com.aioperatingsys.adi.data.prefs.AdiDrawerSort
import com.aioperatingsys.adi.data.prefs.AdiFontStyle
import com.aioperatingsys.adi.data.prefs.AdiGeminiModel
import com.aioperatingsys.adi.data.prefs.AdiHomeLayout
import com.aioperatingsys.adi.data.prefs.AdiIconShape
import com.aioperatingsys.adi.data.prefs.AdiIconSize
import com.aioperatingsys.adi.data.prefs.AdiLockClockStyle
import com.aioperatingsys.adi.data.prefs.AdiLockWallpaperEffect
import com.aioperatingsys.adi.data.prefs.AdiTextScale
import com.aioperatingsys.adi.data.prefs.LauncherCustomization
import com.aioperatingsys.adi.data.prefs.LauncherPrefsStore
import com.aioperatingsys.adi.data.prefs.SecureKeyStore
import com.aioperatingsys.adi.diagnostics.AdiErrorGuard
import com.aioperatingsys.adi.ui.lock.AdiLockScreenActivity
import com.aioperatingsys.adi.ui.main.MainScreenViewModel
import com.aioperatingsys.adi.update.AdiUpdater
import com.aioperatingsys.adi.update.UpdateCheckResult
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Dedicated full-screen Settings app activity for Adi AI Launcher.
 * Exported as a standalone launcher entry ("Adi Settings") and also
 * opened directly from Adi's 2-second press-and-hold home menu or "adi settings".
 */
class AdiSettingsActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
    )
    super.onCreate(savedInstanceState)

    val prefs = getSharedPreferences("adi_secure_prefs", Context.MODE_PRIVATE)
    val prefsStore = LauncherPrefsStore(prefs)
    val secureKeyStore = SecureKeyStore(prefs)

    setContent {
      MaterialTheme(
        colorScheme = darkColorScheme(
          primary = Color(0xFF5EEAD4),
          secondary = Color(0xFF7C9EFF),
          background = Color(0xFF000000),
          surface = Color(0xFF0C1220),
          surfaceVariant = Color(0xFF151E32),
        ),
      ) {
        AdiSettingsAppScreen(
          prefs = prefs,
          prefsStore = prefsStore,
          secureKeyStore = secureKeyStore,
          onBack = { finish() },
        )
      }
    }
  }
}

@Composable
private fun AdiSettingsAppScreen(
  prefs: android.content.SharedPreferences,
  prefsStore: LauncherPrefsStore,
  secureKeyStore: SecureKeyStore,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val scope = rememberCoroutineScope()
  val errorRecords by AdiErrorGuard.records.collectAsState()
  var updateStatus by remember { mutableStateOf<UpdateCheckResult?>(null) }
  var isCheckingUpdate by remember { mutableStateOf(false) }
  var downloadProgress by remember { mutableStateOf<Float?>(null) }
  var downloadedApk by remember { mutableStateOf<java.io.File?>(null) }
  var showRestoreDialog by remember { mutableStateOf(false) }
  var restoreJsonDraft by remember { mutableStateOf("") }
  val memoryStore = remember(prefs) { AdiMemoryStore(prefs) }
  var memoryEntries by remember { mutableStateOf(memoryStore.loadAll()) }
  var memKeyDraft by remember { mutableStateOf("") }
  var memValueDraft by remember { mutableStateOf("") }
  var errorReportOptIn by remember { mutableStateOf(AdiErrorGuard.isOptedInToReports()) }
  val currentVersionName = remember { AdiUpdater.getCurrentVersionName(context) }
  val currentVersionCode = remember { AdiUpdater.getCurrentVersionCode(context) }

  var cfg by remember { mutableStateOf(prefsStore.load()) }
  var searchQuery by remember { mutableStateOf("") }
  var apiKeyDraft by remember { mutableStateOf(secureKeyStore.loadApiKey()) }
  var proxyUrlDraft by remember { mutableStateOf(cfg.managedProxyUrl) }
  var proxyTokenDraft by remember { mutableStateOf(secureKeyStore.loadProxyToken()) }
  var hiddenCount by remember { mutableStateOf(prefs.getStringSet("hidden_packages", emptySet()).orEmpty().size) }
  var notesCount by remember {
    mutableStateOf(
      prefs.getString("quick_notes", "").orEmpty().split("\n").count { it.isNotBlank() },
    )
  }
  var todayLaunches by remember {
    mutableStateOf(prefs.getInt("daily_launch_count_${LocalDate.now()}", 0))
  }

  var batteryPercent by remember { mutableStateOf(readBatteryPercent(context)) }
  var isDefaultHome by remember { mutableStateOf(checkDefaultHome(context)) }
  var isOverlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
  var isContacts by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED,
    )
  }
  var isVoice by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
    )
  }

  val contactsLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted -> isContacts = granted }

  val voiceLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted -> isVoice = granted }

  val multiRuntimeLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) { results ->
    results[Manifest.permission.READ_CONTACTS]?.let { isContacts = it }
    results[Manifest.permission.RECORD_AUDIO]?.let { isVoice = it }
  }

  val isAccessibility by AdiAccessibilityService.isConnected.collectAsState()
  val isNotifications by AdiNotificationListenerService.isConnected.collectAsState()

  val totalPerms = 6
  val missingPermItems: List<Pair<String, () -> Unit>> = buildList {
    val runtimeMissing = buildList {
      if (!isVoice) add(Manifest.permission.RECORD_AUDIO)
      if (!isContacts) add(Manifest.permission.READ_CONTACTS)
    }
    if (!isVoice) add("Microphone (Voice)" to { multiRuntimeLauncher.launch(runtimeMissing.toTypedArray()) })
    if (!isContacts) add("Contacts" to { multiRuntimeLauncher.launch(runtimeMissing.toTypedArray()) })
    if (!isDefaultHome) add("Default Home" to { runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) } })
    if (!isOverlay) add("Floating Overlay" to {
      runCatching {
        context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
      }
    })
    if (!isAccessibility) add("Accessibility Agent" to { runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } })
    if (!isNotifications) add("Notification Peek" to { runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } })
  }
  val grantedPermCount = totalPerms - missingPermItems.size

  fun updateCfg(transform: (LauncherCustomization) -> LauncherCustomization) {
    val updated = transform(cfg)
    cfg = updated
    prefsStore.save(updated)
  }

  DisposableEffect(lifecycleOwner) {
    val obs = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        isDefaultHome = checkDefaultHome(context)
        isOverlay = Settings.canDrawOverlays(context)
        isContacts = ContextCompat.checkSelfPermission(
          context,
          Manifest.permission.READ_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED
        isVoice = ContextCompat.checkSelfPermission(
          context,
          Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        batteryPercent = readBatteryPercent(context)
        hiddenCount = prefs.getStringSet("hidden_packages", emptySet()).orEmpty().size
        notesCount = prefs.getString("quick_notes", "").orEmpty().split("\n").count { it.isNotBlank() }
        todayLaunches = prefs.getInt("daily_launch_count_${LocalDate.now()}", 0)
      }
    }
    lifecycleOwner.lifecycle.addObserver(obs)
    onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
  }

  var selectedCategory by remember { mutableStateOf("All") }
  val categories = listOf(
    "All",
    "Recommended",
    "AI & Voice",
    "Home & Icons",
    "Lock Screen",
    "Battery",
    "System",
  )

  val q = searchQuery.trim().lowercase()
  fun inCategory(category: String): Boolean =
    q.isNotEmpty() || selectedCategory == "All" || selectedCategory == category
  fun matches(category: String, vararg keywords: String): Boolean =
    if (q.isNotEmpty()) keywords.any { it.lowercase().contains(q) } else inCategory(category)

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = if (cfg.ultraLowPowerMode) Color.Black else Color(0xFF070A12),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .imePadding()
        .padding(horizontal = 16.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Adi Settings",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
          )
          Text(
            text = "Battery: $batteryPercent% • Launches today: $todayLaunches",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFB7C4E0),
          )
        }
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text("Search Adi settings...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
      )

      Spacer(modifier = Modifier.height(8.dp))

      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(categories) { cat ->
          val isSelected = q.isEmpty() && selectedCategory == cat
          val labelText = if (cat == "Recommended" && missingPermItems.isNotEmpty()) {
            "Recommended · ${missingPermItems.size}"
          } else {
            cat
          }
          val chipIcon = when (cat) {
            "Recommended" -> Icons.Default.AutoAwesome
            "AI & Voice" -> Icons.Default.AutoAwesome
            "Home & Icons" -> Icons.Default.Widgets
            "Lock Screen" -> Icons.Default.Lock
            "Battery" -> Icons.Default.BatteryChargingFull
            "System" -> Icons.Default.Security
            else -> null
          }
          FilterChip(
            selected = isSelected,
            onClick = {
              searchQuery = ""
              selectedCategory = cat
            },
            leadingIcon = chipIcon?.let { icon ->
              {
                Icon(
                  imageVector = icon,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              }
            },
            label = { Text(labelText) },
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // VISUAL HERO: Live Phone Preview + Rings + Theme Swatches + 2x2 Quick Tiles + 1-Tap Setup
        if (q.isEmpty() && (selectedCategory == "All" || selectedCategory == "Recommended")) {
          item {
            val (accent1, _) = accentPalette(cfg.accentTheme)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              AdiLivePreviewHero(
                cfg = cfg,
                batteryPercent = batteryPercent,
                grantedPerms = grantedPermCount,
                totalPerms = totalPerms,
                onOpenLockPreview = {
                  context.startActivity(Intent(context, AdiLockScreenActivity::class.java))
                },
                onSelectTheme = { theme ->
                  updateCfg { it.copy(accentTheme = theme) }
                },
              )

              SettingsQuickTileGrid(
                voiceWake = cfg.voiceWakeEnabled,
                focusMode = cfg.focusModeEnabled,
                ecoMode = cfg.ultraLowPowerMode,
                accent = accent1,
                onToggleVoiceWake = { updateCfg { it.copy(voiceWakeEnabled = !it.voiceWakeEnabled) } },
                onToggleFocus = { updateCfg { it.copy(focusModeEnabled = !it.focusModeEnabled) } },
                onToggleEco = { updateCfg { it.copy(ultraLowPowerMode = !it.ultraLowPowerMode) } },
                onOpenLock = { context.startActivity(Intent(context, AdiLockScreenActivity::class.java)) },
              )

              if (missingPermItems.isNotEmpty()) {
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(18.dp),
                  color = Color(0xFF0E1729),
                  border = BorderStroke(1.dp, accent1.copy(alpha = 0.45f)),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Surface(
                      shape = CircleShape,
                      color = accent1.copy(alpha = 0.18f),
                    ) {
                      Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = accent1,
                        modifier = Modifier
                          .padding(8.dp)
                          .size(18.dp),
                      )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${missingPermItems.size} setup step${if (missingPermItems.size == 1) "" else "s"} left",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                      )
                      Text(
                        text = missingPermItems.joinToString(" · ") { it.first },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF93A4C3),
                        maxLines = 1,
                      )
                    }
                    Button(
                      onClick = { missingPermItems.firstOrNull()?.second?.invoke() },
                      shape = RoundedCornerShape(12.dp),
                    ) {
                      Text("Fix")
                    }
                  }
                }
              } else {
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(16.dp),
                  color = Color(0x1834D399),
                  border = BorderStroke(1.dp, Color(0x4434D399)),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.CheckCircle,
                      contentDescription = null,
                      tint = Color(0xFF34D399),
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = "All $totalPerms permissions ready",
                      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                      color = Color(0xFF34D399),
                    )
                  }
                }
              }
            }
          }
        }

        // 1. AI & Backend Proxy (Zero-Key + Manual BYOK)
        if (matches("AI & Voice", "ai", "gemini", "proxy", "zero-key", "managed", "api", "key", "byok", "model")) {
          item {
            SettingsCategoryLabel("AI & VOICE")
            Spacer(modifier = Modifier.height(6.dp))
            SettingsCard(
              title = "AI Engine & Backend Mode",
              subtitle = "Managed zero-key proxy or your own Gemini key",
              icon = Icons.Default.AutoAwesome,
            ) {
              Text(
                text = "Choose Zero-Key Managed Proxy or your own Gemini API key.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB7C4E0),
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdiAiMode.entries) { mode ->
                  FilterChip(
                    selected = cfg.aiMode == mode,
                    onClick = { updateCfg { it.copy(aiMode = mode) } },
                    label = { Text(mode.label) },
                  )
                }
              }

              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdiGeminiModel.entries) { model ->
                  FilterChip(
                    selected = cfg.geminiModel == model,
                    onClick = { updateCfg { it.copy(geminiModel = model) } },
                    label = { Text(model.label) },
                  )
                }
              }

              if (cfg.aiMode == AdiAiMode.MANAGED_PROXY) {
                var showCustomProxy by remember { mutableStateOf(false) }
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(14.dp),
                  color = if (cfg.isProxyConfigured) Color(0x285EEAD4) else Color(0x287C9EFF),
                  border = BorderStroke(
                    1.dp,
                    if (cfg.isProxyConfigured) Color(0x665EEAD4) else Color(0x667C9EFF),
                  ),
                ) {
                  Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                      text = if (cfg.isProxyConfigured) {
                        "Managed AI Ready — No API key needed"
                      } else {
                        "Managed AI server not linked yet"
                      },
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                      color = Color.White,
                    )
                    Text(
                      text = if (cfg.isProxyConfigured) {
                        "Requests go through the pre-configured server automatically."
                      } else {
                        "Deploy proxy/worker.js and add its link, or pick Manual Key for now."
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = Color(0xFFB7C4E0),
                    )
                  }
                }
                TextButton(onClick = { showCustomProxy = !showCustomProxy }) {
                  Text(if (showCustomProxy) "Hide Custom Server" else "Advanced: Use Custom Server")
                }
                if (showCustomProxy) {
                  OutlinedTextField(
                    value = proxyUrlDraft,
                    onValueChange = { proxyUrlDraft = it },
                    label = { Text("Custom Proxy URL (https://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  OutlinedTextField(
                    value = proxyTokenDraft,
                    onValueChange = { proxyTokenDraft = it },
                    label = { Text("Optional Bearer Token") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                  )
                  Button(
                    onClick = {
                      updateCfg { it.copy(managedProxyUrl = proxyUrlDraft.trim()) }
                      secureKeyStore.saveProxyToken(proxyTokenDraft.trim())
                      Toast.makeText(context, "Custom server settings saved", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text("Save Custom Server")
                  }
                }
              } else {
                OutlinedButton(
                  onClick = {
                    runCatching {
                      context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(MainScreenViewModel.GEMINI_API_KEY_URL)),
                      )
                    }
                  },
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("Get Free Gemini API Key (AI Studio)")
                }
                OutlinedTextField(
                  value = apiKeyDraft,
                  onValueChange = { apiKeyDraft = it },
                  label = {
                    Text(if (apiKeyDraft.isNotBlank()) "Gemini API Key (Saved)" else "Gemini API Key")
                  },
                  singleLine = true,
                  visualTransformation = PasswordVisualTransformation(),
                  modifier = Modifier.fillMaxWidth(),
                )
                Button(
                  onClick = {
                    secureKeyStore.saveApiKey(apiKeyDraft.trim())
                    Toast.makeText(context, "Gemini API key encrypted & saved", Toast.LENGTH_SHORT).show()
                  },
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("Save Gemini API Key")
                }
              }

              SettingsToggle(
                title = "Confirm Every AI Action",
                subtitle = "Ask before executing any AI step",
                checked = cfg.confirmAllActions,
                onCheckedChange = { v -> updateCfg { it.copy(confirmAllActions = v) } },
              )
            }
          }
        }

        // 2. Battery Optimization
        if (matches("Battery", "battery", "power", "saver", "oled", "motion", "optimize", "ultra")) {
          item {
            SettingsCategoryLabel("BATTERY & ACCESSIBILITY")
            Spacer(modifier = Modifier.height(6.dp))
            SettingsCard(
              title = "Battery & Ultra-Low Power",
              subtitle = "OLED mode, auto saver & event-driven engine",
              icon = Icons.Default.BatteryChargingFull,
            ) {
              Text(
                text = "Adi uses event-driven minute clock ticks, passive accessibility listening (500ms timeout), cached notification labels, and zero idle background polling.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB7C4E0),
              )
              SettingsToggle(
                title = "Ultra-Low Power Mode (True OLED Black)",
                subtitle = "Pure #000000 background and zero ambient orb redraws",
                checked = cfg.ultraLowPowerMode,
                onCheckedChange = { v -> updateCfg { it.copy(ultraLowPowerMode = v) } },
              )
              SettingsToggle(
                title = "Auto Battery Saver (<${cfg.batterySaverThreshold}%)",
                subtitle = "Automatically pause animations when battery is low",
                checked = cfg.autoBatterySaver,
                onCheckedChange = { v -> updateCfg { it.copy(autoBatterySaver = v) } },
              )
              SettingsToggle(
                title = "Reduce Motion",
                subtitle = "Keep background and transitions static",
                checked = cfg.reduceMotion,
                onCheckedChange = { v -> updateCfg { it.copy(reduceMotion = v) } },
              )
              OutlinedButton(
                onClick = {
                  runCatching {
                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                  }
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Open Android Battery Optimization Settings")
              }
            }
          }
        }

        // 3. Unique Features & Digital Wellbeing
        if (matches("AI & Voice", "focus", "wellbeing", "notes", "stats", "math", "unique", "launches", "voice", "wake", "adi")) {
          item {
            SettingsCard(
              title = "Focus Mode, Voice Wake & Unique Features",
              subtitle = "Hands-free 'Adi' wake word & smart modes",
              icon = Icons.Default.AutoAwesome,
            ) {
              SettingsToggle(
                title = "Smart Voice Wake-Up (\"Adi\")",
                subtitle = "Say \"Adi\" on Home to wake up with a glow effect (auto-pauses in Eco Mode & background)",
                checked = cfg.voiceWakeEnabled,
                onCheckedChange = { enabled ->
                  if (enabled && !isVoice) {
                    voiceLauncher.launch(Manifest.permission.RECORD_AUDIO)
                  }
                  updateCfg { it.copy(voiceWakeEnabled = enabled) }
                },
              )
              SettingsToggle(
                title = "Spoken AI Replies (TTS)",
                subtitle = "Speak confirmations & routine responses aloud",
                checked = cfg.voiceRepliesEnabled,
                onCheckedChange = { v -> updateCfg { it.copy(voiceRepliesEnabled = v) } },
              )
              SettingsToggle(
                title = "Focus Mode",
                subtitle = "Silence notification peeks & dim distraction apps",
                checked = cfg.focusModeEnabled,
                onCheckedChange = { v -> updateCfg { it.copy(focusModeEnabled = v) } },
              )
              Text("Daily App Launch Limit (Wellbeing)", style = MaterialTheme.typography.labelLarge, color = Color(0xFF5EEAD4))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(0 to "Off", 25 to "25", 50 to "50", 100 to "100")) { (lim, lbl) ->
                  FilterChip(
                    selected = cfg.dailyLaunchLimit == lim,
                    onClick = { updateCfg { it.copy(dailyLaunchLimit = lim) } },
                    label = { Text(lbl) },
                  )
                }
              }
              Text(
                text = "Tip: Type \"note buy milk\", \"15% of 1200\", \"focus mode\", or \"battery saver\" directly in the Adi command bar — runs offline in <1ms.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB7C4E0),
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Saved Quick Notes: $notesCount", style = MaterialTheme.typography.bodyMedium)
                if (notesCount > 0) {
                  TextButton(onClick = {
                    prefs.edit().remove("quick_notes").apply()
                    notesCount = 0
                  }) {
                    Text("Clear Notes")
                  }
                }
              }
              Text(
                text = "Smart Routines (1-Tap or Voice)",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF5EEAD4),
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                  FilterChip(
                    selected = cfg.focusModeEnabled && cfg.ultraLowPowerMode,
                    onClick = {
                      updateCfg { it.copy(focusModeEnabled = true, ultraLowPowerMode = true) }
                      Toast.makeText(context, "Good Night routine enabled", Toast.LENGTH_SHORT).show()
                    },
                    label = { Text("Good Night") },
                  )
                }
                item {
                  FilterChip(
                    selected = cfg.focusModeEnabled && !cfg.ultraLowPowerMode,
                    onClick = {
                      updateCfg { it.copy(focusModeEnabled = true, ultraLowPowerMode = false) }
                      Toast.makeText(context, "Work Mode enabled", Toast.LENGTH_SHORT).show()
                    },
                    label = { Text("Work Mode") },
                  )
                }
                item {
                  FilterChip(
                    selected = !cfg.focusModeEnabled && !cfg.ultraLowPowerMode,
                    onClick = {
                      updateCfg { it.copy(focusModeEnabled = false, ultraLowPowerMode = false) }
                      Toast.makeText(context, "Normal Mode restored", Toast.LENGTH_SHORT).show()
                    },
                    label = { Text("Normal Mode") },
                  )
                }
              }
              Text(
                text = "Apps launched today: $todayLaunches",
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        }

        // 4. Home Screen & Widgets
        if (matches("Home & Icons", "home", "widget", "clock", "dock", "notification", "icon", "shape", "wallpaper", "hidden")) {
          item {
            SettingsCategoryLabel("HOME, DRAWER & ICONS")
            Spacer(modifier = Modifier.height(6.dp))
            SettingsCard(
              title = "Home Screen & Widgets",
              subtitle = "Clock, weather, dock, icons & accent theme",
              icon = Icons.Default.Widgets,
            ) {
              SettingsToggle(
                title = "Clock & Date Widget",
                subtitle = "Show live clock on home",
                checked = cfg.showClockWidget,
                onCheckedChange = { v -> updateCfg { it.copy(showClockWidget = v) } },
              )
              Text("Clock Format", style = MaterialTheme.typography.labelLarge, color = Color(0xFF5EEAD4))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                  FilterChip(
                    selected = !cfg.clock24Hour,
                    onClick = { updateCfg { it.copy(clock24Hour = false) } },
                    label = { Text("12-Hour") },
                  )
                }
                item {
                  FilterChip(
                    selected = cfg.clock24Hour,
                    onClick = { updateCfg { it.copy(clock24Hour = true) } },
                    label = { Text("24-Hour") },
                  )
                }
              }
              SettingsToggle(
                title = "Weather Widget Beside Clock",
                subtitle = "Shows compact live temperature next to time (cached 30m)",
                checked = cfg.showWeatherWidget,
                onCheckedChange = { v -> updateCfg { it.copy(showWeatherWidget = v) } },
              )
              if (cfg.showWeatherWidget) {
                OutlinedTextField(
                  value = cfg.weatherCity,
                  onValueChange = { city -> updateCfg { it.copy(weatherCity = city.take(40)) } },
                  label = { Text("Weather City") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth(),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  item {
                    FilterChip(
                      selected = cfg.weatherCelsius,
                      onClick = { updateCfg { it.copy(weatherCelsius = true) } },
                      label = { Text("°C (Celsius)") },
                    )
                  }
                  item {
                    FilterChip(
                      selected = !cfg.weatherCelsius,
                      onClick = { updateCfg { it.copy(weatherCelsius = false) } },
                      label = { Text("°F (Fahrenheit)") },
                    )
                  }
                }
              }
              SettingsToggle(
                title = "Show Seconds on Clock",
                subtitle = "Displays live seconds (uses slightly more battery)",
                checked = cfg.showClockSeconds,
                onCheckedChange = { v -> updateCfg { it.copy(showClockSeconds = v) } },
              )
              SettingsToggle(
                title = "Time-of-Day Greeting",
                subtitle = "Show Good morning / afternoon / evening above clock",
                checked = cfg.showGreetingWidget,
                onCheckedChange = { v -> updateCfg { it.copy(showGreetingWidget = v) } },
              )
              if (cfg.showGreetingWidget) {
                OutlinedTextField(
                  value = cfg.userDisplayName,
                  onValueChange = { name -> updateCfg { it.copy(userDisplayName = name.take(24)) } },
                  label = { Text("Your Name (optional)") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
              Text("Accent Theme", style = MaterialTheme.typography.labelLarge, color = Color(0xFF5EEAD4))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdiAccentTheme.entries) { theme ->
                  FilterChip(
                    selected = cfg.accentTheme == theme,
                    onClick = { updateCfg { it.copy(accentTheme = theme) } },
                    label = { Text(theme.label) },
                  )
                }
              }
              Text("Command Bar Style", style = MaterialTheme.typography.labelLarge, color = Color(0xFF5EEAD4))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdiBarStyle.entries) { style ->
                  FilterChip(
                    selected = cfg.commandBarStyle == style,
                    onClick = { updateCfg { it.copy(commandBarStyle = style) } },
                    label = { Text(style.label) },
                  )
                }
              }
              SettingsToggle(
                title = "Battery & Agent Status Pill",
                subtitle = "Show battery %, charging & agent status",
                checked = cfg.showSystemStatusWidget,
                onCheckedChange = { v -> updateCfg { it.copy(showSystemStatusWidget = v) } },
              )
              SettingsToggle(
                title = "Notification Count Badge",
                subtitle = "Show unread count in home status pill",
                checked = cfg.showNotificationBadge,
                onCheckedChange = { v -> updateCfg { it.copy(showNotificationBadge = v) } },
              )
              SettingsToggle(
                title = "Smart Glance Widget",
                subtitle = "Show launches / custom note card at top",
                checked = cfg.showGlanceWidget,
                onCheckedChange = { v -> updateCfg { it.copy(showGlanceWidget = v) } },
              )
              if (cfg.showGlanceWidget) {
                OutlinedTextField(
                  value = cfg.customWidgetText,
                  onValueChange = { txt -> updateCfg { it.copy(customWidgetText = txt.take(60)) } },
                  label = { Text("Custom Glance / AI Widget Text") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
              Text("Home Layout Mode", style = MaterialTheme.typography.labelLarge, color = Color(0xFF5EEAD4))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdiHomeLayout.entries) { mode ->
                  FilterChip(
                    selected = cfg.homeLayoutMode == mode,
                    onClick = { updateCfg { it.copy(homeLayoutMode = mode) } },
                    label = { Text(mode.label) },
                  )
                }
              }
              Text("Pinned Dock Size", style = MaterialTheme.typography.labelLarge, color = Color(0xFF5EEAD4))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(3, 4, 5, 6)) { count ->
                  FilterChip(
                    selected = cfg.maxDockApps == count,
                    onClick = { updateCfg { it.copy(maxDockApps = count) } },
                    label = { Text("$count apps") },
                  )
                }
              }
              SettingsToggle(
                title = "Lock Home Layout",
                subtitle = "Prevent accidental pin, unpin, or hide changes",
                checked = cfg.layoutLocked,
                onCheckedChange = { v -> updateCfg { it.copy(layoutLocked = v) } },
              )
              SettingsToggle(
                title = "Notification Peek Cards",
                subtitle = "Glanceable recent messages with 1-tap AI reply",
                checked = cfg.showNotificationsWidget,
                onCheckedChange = { v -> updateCfg { it.copy(showNotificationsWidget = v) } },
              )
              SettingsToggle(
                title = "Show Real System Wallpaper",
                subtitle = "Let your phone wallpaper shine through frosted glass",
                checked = cfg.useSystemWallpaper,
                onCheckedChange = { v -> updateCfg { it.copy(useSystemWallpaper = v) } },
              )
              SettingsToggle(
                title = "Multi-Page Home (Folders Page)",
                subtitle = "Swipe right for Your Space with smart 2×2 folders",
                checked = cfg.multiPageHome,
                onCheckedChange = { v -> updateCfg { it.copy(multiPageHome = v) } },
              )
              SettingsToggle(
                title = "Smart 2×2 App Folders",
                subtitle = "Auto-grouped folders by category on Page 2",
                checked = cfg.showHomeFolders,
                onCheckedChange = { v -> updateCfg { it.copy(showHomeFolders = v) } },
              )
              SettingsToggle(
                title = "Quick Controls Bar on Home",
                subtitle = "1-tap Wi-Fi, Bluetooth, DND, Alarms & Display pills",
                checked = cfg.showQuickControls,
                onCheckedChange = { v -> updateCfg { it.copy(showQuickControls = v) } },
              )
              SettingsToggle(
                title = "Time-Based App Suggestions",
                subtitle = "Suggests Work/Social/Media apps based on time of day",
                checked = cfg.showHabitSuggestions,
                onCheckedChange = { v -> updateCfg { it.copy(showHabitSuggestions = v) } },
              )
              SettingsToggle(
                title = "Quick Suggestion Chips",
                subtitle = "Keep or hide suggestion chips below command bar",
                checked = cfg.showQuickSuggestionsWidget,
                onCheckedChange = { v -> updateCfg { it.copy(showQuickSuggestionsWidget = v) } },
              )
              SettingsToggle(
                title = "Command Bar on Home",
                subtitle = "Show or hide the AI search/command bar",
                checked = cfg.showCommandBar,
                onCheckedChange = { v -> updateCfg { it.copy(showCommandBar = v) } },
              )
              SettingsToggle(
                title = "Adi Header Badge",
                subtitle = "Show the status dot & 'Adi' label above command bar",
                checked = cfg.showHeaderBadge,
                onCheckedChange = { v -> updateCfg { it.copy(showHeaderBadge = v) } },
              )
              SettingsToggle(
                title = "Quick Notes Row",
                subtitle = "Show saved local notes on the home screen",
                checked = cfg.showQuickNotesWidget,
                onCheckedChange = { v -> updateCfg { it.copy(showQuickNotesWidget = v) } },
              )
              SettingsToggle(
                title = "Swipe-Up Handle Indicator",
                subtitle = "Show the bottom ^ swipe indicator for All Apps",
                checked = cfg.showSwipeHandle,
                onCheckedChange = { v -> updateCfg { it.copy(showSwipeHandle = v) } },
              )
              SettingsToggle(
                title = "Dock App Labels",
                subtitle = "Show names under pinned dock icons",
                checked = cfg.showDockLabels,
                onCheckedChange = { v -> updateCfg { it.copy(showDockLabels = v) } },
              )
              Text("Clock Alignment", style = MaterialTheme.typography.labelLarge, color = Color(0xFF5EEAD4))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdiClockAlignment.entries) { align ->
                  FilterChip(
                    selected = cfg.clockAlignment == align,
                    onClick = { updateCfg { it.copy(clockAlignment = align) } },
                    label = { Text(align.label) },
                  )
                }
              }
              SettingsToggle(
                title = "Pinned Apps Dock",
                subtitle = "Up to 4 pinned favorite apps",
                checked = cfg.showPinnedDockWidget,
                onCheckedChange = { v -> updateCfg { it.copy(showPinnedDockWidget = v) } },
              )
              SettingsToggle(
                title = "Minimalist Text-Only Mode",
                subtitle = "Hide icons on home dock",
                checked = cfg.minimalistTextMode,
                onCheckedChange = { v -> updateCfg { it.copy(minimalistTextMode = v) } },
              )
              Text("Icon Shape", style = MaterialTheme.typography.labelLarge, color = Color(0xFF5EEAD4))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdiIconShape.entries) { shape ->
                  FilterChip(
                    selected = cfg.iconShape == shape,
                    onClick = { updateCfg { it.copy(iconShape = shape) } },
                    label = { Text(shape.label) },
                  )
                }
              }
              Text("Icon Size", style = MaterialTheme.typography.labelLarge, color = Color(0xFF5EEAD4))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdiIconSize.entries) { sz ->
                  FilterChip(
                    selected = cfg.iconSize == sz,
                    onClick = { updateCfg { it.copy(iconSize = sz) } },
                    label = { Text(sz.label) },
                  )
                }
              }
              SettingsToggle(
                title = "Monochrome Minimalist Icons",
                subtitle = "Render app icons in sleek grayscale",
                checked = cfg.monochromeIcons,
                onCheckedChange = { v -> updateCfg { it.copy(monochromeIcons = v) } },
              )
              OutlinedButton(
                onClick = {
                  val intent = Intent(Intent.ACTION_SET_WALLPAPER)
                  runCatching { context.startActivity(Intent.createChooser(intent, "Choose Wallpaper")) }
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Change System Wallpaper")
              }
              if (hiddenCount > 0) {
                OutlinedButton(
                  onClick = {
                    prefs.edit().remove("hidden_packages").apply()
                    hiddenCount = 0
                    Toast.makeText(context, "Hidden apps restored", Toast.LENGTH_SHORT).show()
                  },
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("Restore $hiddenCount Hidden App(s)")
                }
              }
            }
          }
        }

        // 4b. App Drawer Customization
        if (matches("Home & Icons", "drawer", "all apps", "category", "categories", "sort", "columns", "grid", "scrubber", "labels", "search")) {
          item {
            SettingsCard(
              title = "App Drawer Customization",
              subtitle = "Categories, alphabet scrubber, columns & sorting",
              icon = Icons.Default.Widgets,
            ) {
              SettingsToggle(
                title = "Smart Category Tabs",
                subtitle = "All, Social, Media, Work, Finance, Games, Tools",
                checked = cfg.showDrawerCategories,
                onCheckedChange = { v -> updateCfg { it.copy(showDrawerCategories = v) } },
              )
              SettingsToggle(
                title = "A–Z Alphabet Scrubber",
                subtitle = "Show edge scrubber for fast one-handed jumping",
                checked = cfg.showDrawerScrubber,
                onCheckedChange = { v -> updateCfg { it.copy(showDrawerScrubber = v) } },
              )
              SettingsToggle(
                title = "Drawer App Labels",
                subtitle = "Show app names beneath drawer icons",
                checked = cfg.showDrawerLabels,
                onCheckedChange = { v -> updateCfg { it.copy(showDrawerLabels = v) } },
              )
              SettingsToggle(
                title = "Drawer Search Bar",
                subtitle = "Show bottom-anchored search field",
                checked = cfg.showDrawerSearch,
                onCheckedChange = { v -> updateCfg { it.copy(showDrawerSearch = v) } },
              )
              SettingsToggle(
                title = "Auto-Launch Single Match",
                subtitle = "Instantly open app when search narrows to 1 result",
                checked = cfg.drawerAutoLaunch,
                onCheckedChange = { v -> updateCfg { it.copy(drawerAutoLaunch = v) } },
              )
              Text("Sort Order", style = MaterialTheme.typography.labelLarge, color = Color(0xFF5EEAD4))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdiDrawerSort.entries) { sort ->
                  FilterChip(
                    selected = cfg.drawerSortOrder == sort,
                    onClick = { updateCfg { it.copy(drawerSortOrder = sort) } },
                    label = { Text(sort.label) },
                  )
                }
              }
              Text("Grid Columns", style = MaterialTheme.typography.labelLarge, color = Color(0xFF5EEAD4))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(0 to "Auto", 3 to "3 Col", 4 to "4 Col", 5 to "5 Col")) { (cols, label) ->
                  FilterChip(
                    selected = cfg.drawerColumns == cols,
                    onClick = { updateCfg { it.copy(drawerColumns = cols) } },
                    label = { Text(label) },
                  )
                }
              }
            }
          }
        }

        // 4c. Lock Screen — Depth & 3D Clocks, Wallpaper Effects & Widgets
        if (matches("Lock Screen", "lock", "clock", "3d", "depth", "parallax", "analog", "neon", "aod", "wallpaper", "shortcut")) {
          item {
            SettingsCategoryLabel("LOCK SCREEN")
            Spacer(modifier = Modifier.height(6.dp))
            SettingsCard(
              title = "Lock Screen (3D & Depth)",
              subtitle = "4 clock styles, 3D tilt parallax & AOD effects",
              icon = Icons.Default.Lock,
            ) {
              Text(
                text = "Customize clock styles, real 3D tilt-parallax depth wallpaper effects, widgets & shortcuts.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB7C4E0),
              )
              Button(
                onClick = {
                  context.startActivity(Intent(context, AdiLockScreenActivity::class.java))
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Preview / Open Adi Lock Screen")
              }
              Text("Clock Style", style = MaterialTheme.typography.labelLarge, color = Color(0xFF5EEAD4))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdiLockClockStyle.entries) { style ->
                  FilterChip(
                    selected = cfg.lockClockStyle == style,
                    onClick = { updateCfg { it.copy(lockClockStyle = style) } },
                    label = { Text(style.label) },
                  )
                }
              }
              Text("Depth & 3D Wallpaper Effect", style = MaterialTheme.typography.labelLarge, color = Color(0xFF5EEAD4))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdiLockWallpaperEffect.entries) { eff ->
                  FilterChip(
                    selected = cfg.lockWallpaperEffect == eff,
                    onClick = { updateCfg { it.copy(lockWallpaperEffect = eff) } },
                    label = { Text(eff.label) },
                  )
                }
              }
              SettingsToggle(
                title = "3D Depth Clock Shadow",
                subtitle = "Adds floating elevation depth behind clock numerals",
                checked = cfg.lockDepthShadow,
                onCheckedChange = { v -> updateCfg { it.copy(lockDepthShadow = v) } },
              )
              SettingsToggle(
                title = "Show Seconds on Lock Clock",
                subtitle = "Live seconds hand or digits on lock screen",
                checked = cfg.lockShowSeconds,
                onCheckedChange = { v -> updateCfg { it.copy(lockShowSeconds = v) } },
              )
              SettingsToggle(
                title = "Weather Pill",
                subtitle = "Compact live temperature under clock",
                checked = cfg.lockShowWeather,
                onCheckedChange = { v -> updateCfg { it.copy(lockShowWeather = v) } },
              )
              SettingsToggle(
                title = "Battery Pill",
                subtitle = "Show live battery % on lock screen",
                checked = cfg.lockShowBattery,
                onCheckedChange = { v -> updateCfg { it.copy(lockShowBattery = v) } },
              )
              SettingsToggle(
                title = "Notification Stack",
                subtitle = "Frosted glass notification previews",
                checked = cfg.lockShowNotifications,
                onCheckedChange = { v -> updateCfg { it.copy(lockShowNotifications = v) } },
              )
              SettingsToggle(
                title = "Bottom Corner Shortcuts",
                subtitle = "Camera & quick unlock buttons",
                checked = cfg.lockShowShortcuts,
                onCheckedChange = { v -> updateCfg { it.copy(lockShowShortcuts = v) } },
              )
            }
          }
        }

        // 5. Typography & Accessibility
        if (matches("Battery", "font", "text", "size", "scale", "contrast", "accessibility", "haptic", "touch")) {
          item {
            SettingsCard(
              title = "Typography & Accessibility",
              subtitle = "Fonts, text scale, contrast & touch targets",
              icon = Icons.Default.Tune,
            ) {
              Text("Font Family", style = MaterialTheme.typography.labelLarge, color = Color(0xFF5EEAD4))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdiFontStyle.entries) { style ->
                  FilterChip(
                    selected = cfg.fontStyle == style,
                    onClick = { updateCfg { it.copy(fontStyle = style) } },
                    label = { Text(style.label, fontFamily = style.family) },
                  )
                }
              }
              Text("Text Scale", style = MaterialTheme.typography.labelLarge, color = Color(0xFF5EEAD4))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdiTextScale.entries) { scale ->
                  FilterChip(
                    selected = cfg.textScale == scale,
                    onClick = { updateCfg { it.copy(textScale = scale) } },
                    label = { Text(scale.label) },
                  )
                }
              }
              SettingsToggle("Bold Clock Numerals", "Higher weight for the clock", cfg.boldClock) { v ->
                updateCfg { it.copy(boldClock = v) }
              }
              SettingsToggle("High Contrast Mode", "Solid dark surfaces and crisp borders", cfg.highContrastMode) { v ->
                updateCfg { it.copy(highContrastMode = v) }
              }
              SettingsToggle(
                title = "Simple Mode (Older Users)",
                subtitle = "1-tap large text, big icons, bold clock & high contrast",
                checked = cfg.simpleMode,
                onCheckedChange = { enabled ->
                  updateCfg {
                    if (enabled) {
                      it.copy(
                        simpleMode = true,
                        textScale = AdiTextScale.LARGE,
                        largeTouchTargets = true,
                        highContrastMode = true,
                        boldClock = true,
                        showDockLabels = true,
                        showDrawerLabels = true,
                      )
                    } else {
                      it.copy(simpleMode = false)
                    }
                  }
                },
              )
              Text("Animation Speed", style = MaterialTheme.typography.labelLarge, color = Color(0xFF5EEAD4))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdiAnimSpeed.entries) { spd ->
                  FilterChip(
                    selected = cfg.animationSpeed == spd,
                    onClick = { updateCfg { it.copy(animationSpeed = spd) } },
                    label = { Text(spd.label) },
                  )
                }
              }
              SettingsToggle("Large Touch Targets", "56dp icons & taller buttons", cfg.largeTouchTargets) { v ->
                updateCfg { it.copy(largeTouchTargets = v) }
              }
              SettingsToggle("Haptic Feedback", "Subtle vibration on actions", cfg.hapticFeedback) { v ->
                updateCfg { it.copy(hapticFeedback = v) }
              }
              OutlinedButton(
                onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) } },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Open Android Display & Font Settings")
              }
            }
          }
        }

        // 6. Gestures
        if (matches("Home & Icons", "gesture", "double", "tap", "lock", "swipe", "notification")) {
          item {
            SettingsCard(
              title = "Gestures",
              subtitle = "Double-tap lock, swipe shade & pinch",
              icon = Icons.Default.Tune,
            ) {
              SettingsToggle(
                title = "Double-Tap to Lock Screen",
                subtitle = "Double-tap empty home space to lock (Accessibility required)",
                checked = cfg.doubleTapToLock,
                onCheckedChange = { v -> updateCfg { it.copy(doubleTapToLock = v) } },
              )
              SettingsToggle(
                title = "Swipe Down for Notifications",
                subtitle = "Pull down anywhere on home to expand notification shade",
                checked = cfg.swipeDownNotifications,
                onCheckedChange = { v -> updateCfg { it.copy(swipeDownNotifications = v) } },
              )
            }
          }
        }

        // 7. Permissions & System Integration
        if (matches("System", "permission", "default", "launcher", "accessibility", "overlay", "contacts", "voice", "mic")) {
          item {
            SettingsCategoryLabel("SYSTEM, PERMISSIONS & UPDATES")
            Spacer(modifier = Modifier.height(6.dp))
            SettingsCard(
              title = "Permissions & System Access",
              subtitle = "$grantedPermCount of $totalPerms permissions enabled",
              icon = Icons.Default.Security,
            ) {
              if (missingPermItems.isNotEmpty()) {
                Button(
                  onClick = { missingPermItems.firstOrNull()?.second?.invoke() },
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Text("Quick Setup Next Missing Permission (${missingPermItems.size} left)")
                }
              }
              SettingsPermRow("Default Home Launcher", isDefaultHome) {
                runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
              }
              SettingsPermRow("Accessibility Agent", isAccessibility) {
                runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
              }
              SettingsPermRow("Floating Overlay", isOverlay) {
                runCatching {
                  context.startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")),
                  )
                }
              }
              SettingsPermRow("Notification Peek Access", isNotifications) {
                runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
              }
              SettingsPermRow("Contacts Access", isContacts) {
                contactsLauncher.launch(Manifest.permission.READ_CONTACTS)
              }
              SettingsPermRow("Microphone (Voice Commands)", isVoice) {
                voiceLauncher.launch(Manifest.permission.RECORD_AUDIO)
              }
            }
          }
        }

        // 1b. Personal On-Device Memory (Shortcuts, Aliases & Routines)
        if (matches("AI & Voice", "memory", "alias", "shortcut", "routine", "favorite", "contact", "remember")) {
          item {
            SettingsCard(
              title = "Personal Memory (On-Device)",
              subtitle = "Custom shortcuts & aliases — never uploaded",
              icon = Icons.Default.AutoAwesome,
            ) {
              Text(
                text = "Save short triggers (e.g. \"work\" → \"focus mode and open chrome\"). Stored 100% locally on this phone.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB7C4E0),
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = memKeyDraft,
                  onValueChange = { memKeyDraft = it.take(30) },
                  label = { Text("Trigger") },
                  singleLine = true,
                  modifier = Modifier.weight(0.4f),
                )
                OutlinedTextField(
                  value = memValueDraft,
                  onValueChange = { memValueDraft = it.take(120) },
                  label = { Text("Command / Value") },
                  singleLine = true,
                  modifier = Modifier.weight(0.6f),
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = {
                    if (memKeyDraft.isNotBlank() && memValueDraft.isNotBlank()) {
                      memoryStore.put(memKeyDraft, memValueDraft, "shortcut")
                      memoryEntries = memoryStore.loadAll()
                      memKeyDraft = ""
                      memValueDraft = ""
                    }
                  },
                ) { Text("Save Shortcut") }
                if (memoryEntries.isNotEmpty()) {
                  OutlinedButton(
                    onClick = {
                      memoryStore.clearAll()
                      memoryEntries = emptyList()
                    },
                  ) { Text("Clear All") }
                }
              }
              if (memoryEntries.isEmpty()) {
                Text(
                  text = "No saved memory entries yet.",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color(0xFF93A4C3),
                )
              } else {
                memoryEntries.forEach { entry ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = entry.key,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF5EEAD4),
                      )
                      Text(
                        text = entry.value,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD6E0F5),
                      )
                    }
                    TextButton(
                      onClick = {
                        memoryStore.delete(entry.key)
                        memoryEntries = memoryStore.loadAll()
                      },
                    ) { Text("Delete", color = Color(0xFFFF8A80)) }
                  }
                }
              }
            }
          }
        }

        // 8. AI Error Guard & Developer Reports
        if (matches("System", "error", "crash", "bug", "fix", "report", "diagnostic", "developer", "log")) {
          item {
            SettingsCard(
              title = "AI Error Guard & Developer Reports",
              subtitle = "Self-healing diagnostics with redacted logs",
              icon = Icons.Default.Security,
            ) {
              Text(
                text = "Adi catches crashes & failures locally and redacts secrets, emails, phones, OTPs, and quoted text. Reports are sent to the developer only if you opt in below.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB7C4E0),
              )
              SettingsToggle(
                title = "Send anonymous crash reports",
                subtitle = "Opt-in only (off by default). Never switches your AI mode.",
                checked = errorReportOptIn,
                onCheckedChange = { enabled ->
                  errorReportOptIn = enabled
                  AdiErrorGuard.setOptInToReports(enabled)
                },
              )
              if (errorRecords.isEmpty()) {
                Text(
                  text = "No errors recorded. Adi is running cleanly.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color(0xFF5EEAD4),
                )
              } else {
                errorRecords.take(5).forEach { rec ->
                  Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x28FF5252),
                    border = BorderStroke(1.dp, Color(0x44FF5252)),
                  ) {
                    Column(
                      modifier = Modifier.padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Text(
                        text = "${if (rec.isFatal) "CRASH" else "ERROR"} • ${rec.source}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFFF8A80),
                      )
                      Text(
                        text = rec.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                      )
                      rec.autoFixApplied?.let { fix ->
                        Text(
                          text = "Auto-fix: $fix",
                          style = MaterialTheme.typography.bodySmall,
                          color = Color(0xFF5EEAD4),
                        )
                      }
                      rec.aiDiagnosis?.let { diag ->
                        Text(
                          text = "AI Diagnosis: $diag",
                          style = MaterialTheme.typography.bodySmall,
                          color = Color(0xFF7C9EFF),
                        )
                      }
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                          onClick = {
                            scope.launch {
                              val res = AdiErrorGuard.requestAiFix(rec.id)
                              Toast.makeText(
                                context,
                                res.getOrElse { "Send failed: ${it.message}" },
                                Toast.LENGTH_LONG,
                              ).show()
                            }
                          },
                        ) {
                          Text(if (rec.sentToDeveloper) "Re-Diagnose" else "Auto-Fix & Send")
                        }
                        TextButton(
                          onClick = {
                            runCatching {
                              context.startActivity(
                                Intent.createChooser(
                                  AdiErrorGuard.shareReportIntent(rec),
                                  "Share Error Report",
                                ),
                              )
                            }
                          },
                        ) {
                          Text("Share")
                        }
                      }
                    }
                  }
                }
                OutlinedButton(
                  onClick = { AdiErrorGuard.clearAll() },
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("Clear Error Logs")
                }
              }
            }
          }
        }

        // 8b. In-App Auto-Updater (GitHub-backed)
        if (matches("System", "update", "version", "upgrade", "download", "latest", "release")) {
          item {
            SettingsCard(
              title = "App Updates",
              subtitle = "Installed v$currentVersionName (build $currentVersionCode)",
              icon = Icons.Default.AutoAwesome,
            ) {
              Text(
                text = "Installed: v$currentVersionName (build $currentVersionCode)",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
              )
              Text(
                text = "Adi checks GitHub automatically (every 12h) for new releases so pushed updates arrive right inside the app.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB7C4E0),
              )
              when (val status = updateStatus) {
                is UpdateCheckResult.Available -> {
                  Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x285EEAD4),
                    border = BorderStroke(1.dp, Color(0x665EEAD4)),
                  ) {
                    Column(
                      modifier = Modifier.padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(
                        text = "Update available: v${status.info.versionName} (build ${status.info.versionCode})",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF5EEAD4),
                      )
                      if (status.info.changelog.isNotBlank()) {
                        Text(
                          text = status.info.changelog,
                          style = MaterialTheme.typography.bodySmall,
                          color = Color.White,
                        )
                      }
                      downloadProgress?.let { progress ->
                        LinearProgressIndicator(
                          progress = { progress },
                          modifier = Modifier.fillMaxWidth(),
                          color = Color(0xFF5EEAD4),
                        )
                        Text(
                          text = "Downloading… ${(progress * 100).toInt()}%",
                          style = MaterialTheme.typography.labelSmall,
                          color = Color(0xFFB7C4E0),
                        )
                      }
                      val readyApk = downloadedApk?.takeIf { it.exists() && it.length() > 50_000L }
                      Button(
                        onClick = {
                          if (downloadProgress != null) return@Button
                          if (readyApk != null) {
                            AdiUpdater.launchInstaller(context, readyApk).onFailure { err ->
                              val msg = if (err.message == "NEEDS_PERMISSION") {
                                "Enable 'Install unknown apps' for Adi, then tap Install again."
                              } else {
                                "Install failed: ${err.message}"
                              }
                              Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                            return@Button
                          }
                          downloadProgress = 0f
                          scope.launch {
                            val result = AdiUpdater.downloadApk(
                              context = context,
                              apkUrl = status.info.apkUrl,
                              onProgress = { p -> downloadProgress = p },
                            )
                            downloadProgress = null
                            result.fold(
                              onSuccess = { apk ->
                                downloadedApk = apk
                                AdiUpdater.launchInstaller(context, apk).onFailure { err ->
                                  val msg = if (err.message == "NEEDS_PERMISSION") {
                                    "Allow 'Install unknown apps' for Adi, then tap Install Downloaded Update."
                                  } else {
                                    "Could not launch installer: ${err.message}"
                                  }
                                  Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                }
                              },
                              onFailure = { err ->
                                Toast.makeText(
                                  context,
                                  "Download failed: ${err.message}",
                                  Toast.LENGTH_LONG,
                                ).show()
                              },
                            )
                          }
                        },
                        modifier = Modifier.fillMaxWidth(),
                      ) {
                        Text(
                          when {
                            downloadProgress != null -> "Downloading…"
                            readyApk != null -> "Install Downloaded Update"
                            else -> "Download & Install Update"
                          },
                        )
                      }
                    }
                  }
                }
                is UpdateCheckResult.UpToDate -> {
                  Text(
                    text = "You're up to date (v${status.currentVersionName}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF5EEAD4),
                  )
                }
                is UpdateCheckResult.Error -> {
                  Text(
                    text = "Check failed: ${status.message}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFF8A80),
                  )
                }
                null -> Unit
              }
              OutlinedButton(
                onClick = {
                  if (isCheckingUpdate) return@OutlinedButton
                  isCheckingUpdate = true
                  scope.launch {
                    updateStatus = AdiUpdater.checkForUpdate(context)
                    isCheckingUpdate = false
                  }
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(if (isCheckingUpdate) "Checking…" else "Check for Updates")
              }
            }
          }
        }

        // 9. Maintenance & About
        if (matches("System", "reset", "onboarding", "guide", "clear", "recent", "about", "privacy")) {
          item {
            SettingsCard(
              title = "Data & Onboarding",
              subtitle = "Backup, restore & setup walkthrough",
              icon = Icons.Default.Tune,
            ) {
              Text(
                text = "Credentials are encrypted with AndroidKeyStore AES-256-GCM. Local intents, notes, and calculator never leave your device.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB7C4E0),
              )
              OutlinedButton(
                onClick = {
                  val backupJson = org.json.JSONObject().apply {
                    put("aiMode", cfg.aiMode.name)
                    put("geminiModel", cfg.geminiModel.name)
                    put("fontStyle", cfg.fontStyle.name)
                    put("textScale", cfg.textScale.name)
                    put("iconShape", cfg.iconShape.name)
                    put("clock24Hour", cfg.clock24Hour)
                    put("boldClock", cfg.boldClock)
                    put("ultraLowPowerMode", cfg.ultraLowPowerMode)
                    put("focusModeEnabled", cfg.focusModeEnabled)
                    put("voiceWakeEnabled", cfg.voiceWakeEnabled)
                    put("voiceRepliesEnabled", cfg.voiceRepliesEnabled)
                    put("doubleTapToLock", cfg.doubleTapToLock)
                    put("swipeDownNotifications", cfg.swipeDownNotifications)
                    put("minimalistTextMode", cfg.minimalistTextMode)
                  }.toString(2)
                  val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Adi Launcher Backup (v$currentVersionName)")
                    putExtra(Intent.EXTRA_TEXT, backupJson)
                  }
                  runCatching { context.startActivity(Intent.createChooser(share, "Export Adi Settings Backup")) }
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Export Settings Backup (JSON)")
              }
              OutlinedButton(
                onClick = { showRestoreDialog = true },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Restore Settings Backup (Paste JSON)")
              }
              OutlinedButton(
                onClick = {
                  prefs.edit().remove("recent_prompts").apply()
                  Toast.makeText(context, "Recent prompts cleared", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Clear Recent Prompts")
              }
              OutlinedButton(
                onClick = {
                  updateCfg { it.copy(welcomeSeen = false) }
                  Toast.makeText(context, "Welcome guide will show next time you return Home", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Replay Welcome & Permissions Wizard")
              }
              OutlinedButton(
                onClick = {
                  val reset = LauncherCustomization(welcomeSeen = true)
                  cfg = reset
                  prefsStore.save(reset)
                  Toast.makeText(context, "Launcher preferences reset", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Reset Appearance & Widgets to Defaults")
              }
            }
          }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
      }
    }
  }

  if (showRestoreDialog) {
    AlertDialog(
      onDismissRequest = { showRestoreDialog = false },
      title = { Text("Restore Settings Backup") },
      text = {
        OutlinedTextField(
          value = restoreJsonDraft,
          onValueChange = { restoreJsonDraft = it },
          label = { Text("Paste exported JSON backup") },
          maxLines = 8,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val res = runCatching {
              val obj = org.json.JSONObject(restoreJsonDraft.trim())
              updateCfg { cur ->
                cur.copy(
                  aiMode = AdiAiMode.entries.firstOrNull { it.name == obj.optString("aiMode") } ?: cur.aiMode,
                  geminiModel = AdiGeminiModel.entries.firstOrNull { it.name == obj.optString("geminiModel") } ?: cur.geminiModel,
                  fontStyle = AdiFontStyle.entries.firstOrNull { it.name == obj.optString("fontStyle") } ?: cur.fontStyle,
                  textScale = AdiTextScale.entries.firstOrNull { it.name == obj.optString("textScale") } ?: cur.textScale,
                  iconShape = AdiIconShape.entries.firstOrNull { it.name == obj.optString("iconShape") } ?: cur.iconShape,
                  clock24Hour = obj.optBoolean("clock24Hour", cur.clock24Hour),
                  boldClock = obj.optBoolean("boldClock", cur.boldClock),
                  ultraLowPowerMode = obj.optBoolean("ultraLowPowerMode", cur.ultraLowPowerMode),
                  focusModeEnabled = obj.optBoolean("focusModeEnabled", cur.focusModeEnabled),
                  voiceWakeEnabled = obj.optBoolean("voiceWakeEnabled", cur.voiceWakeEnabled),
                  voiceRepliesEnabled = obj.optBoolean("voiceRepliesEnabled", cur.voiceRepliesEnabled),
                  doubleTapToLock = obj.optBoolean("doubleTapToLock", cur.doubleTapToLock),
                  swipeDownNotifications = obj.optBoolean("swipeDownNotifications", cur.swipeDownNotifications),
                  minimalistTextMode = obj.optBoolean("minimalistTextMode", cur.minimalistTextMode),
                )
              }
            }
            showRestoreDialog = false
            Toast.makeText(
              context,
              if (res.isSuccess) "Backup restored!" else "Invalid JSON backup",
              Toast.LENGTH_SHORT,
            ).show()
          },
        ) { Text("Restore") }
      },
      dismissButton = {
        TextButton(onClick = { showRestoreDialog = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun SettingsCategoryLabel(label: String) {
  Text(
    text = label,
    style = MaterialTheme.typography.labelSmall.copy(
      fontWeight = FontWeight.Bold,
      letterSpacing = 1.4.sp,
    ),
    color = Color(0xFF7B8AA8),
    modifier = Modifier.padding(start = 6.dp, top = 4.dp),
  )
}

@Composable
private fun SettingsCard(
  title: String,
  subtitle: String? = null,
  icon: ImageVector? = null,
  content: @Composable () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1426)),
    border = BorderStroke(
      1.dp,
      Brush.verticalGradient(listOf(Color(0x36FFFFFF), Color(0x10FFFFFF))),
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (icon != null) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0x225EEAD4),
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = Color(0xFF5EEAD4),
              modifier = Modifier
                .padding(7.dp)
                .size(18.dp),
            )
          }
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
          )
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFF93A4C3),
            )
          }
        }
      }
      HorizontalDivider(color = Color(0x1FFFFFFF))
      content()
    }
  }
}

@Composable
private fun SettingsToggle(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(text = title, style = MaterialTheme.typography.bodyMedium, color = Color.White)
      Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFFB7C4E0))
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
private fun SettingsPermRow(
  title: String,
  granted: Boolean,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = title, style = MaterialTheme.typography.bodyMedium, color = Color.White)
    if (granted) {
      Icon(
        imageVector = Icons.Default.Check,
        contentDescription = "Granted",
        tint = Color(0xFF5EEAD4),
        modifier = Modifier.size(18.dp),
      )
    } else {
      Text("Enable", style = MaterialTheme.typography.labelMedium, color = Color(0xFF7C9EFF))
    }
  }
}

private fun checkDefaultHome(context: Context): Boolean {
  val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
  val pkg = context.packageManager
    .resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
    ?.activityInfo
    ?.packageName
  return pkg == context.packageName
}

private fun readBatteryPercent(context: Context): Int {
  val intent = context.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
  val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
  val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
  return if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 100
}
