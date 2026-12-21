package com.aioperatingsys.adi.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aioperatingsys.adi.data.prefs.AdiAiMode
import com.aioperatingsys.adi.data.prefs.AdiFontStyle
import com.aioperatingsys.adi.data.prefs.AdiGeminiModel
import com.aioperatingsys.adi.data.prefs.AdiIconShape
import com.aioperatingsys.adi.data.prefs.AdiTextScale
import com.aioperatingsys.adi.data.prefs.LauncherCustomization
import com.aioperatingsys.adi.ui.main.LauncherUiState

enum class SettingsTab(val title: String) {
  SETUP("Setup & AI"),
  WIDGETS("Widgets"),
  TEXT_FONT("Text & Font"),
  ACCESSIBILITY("Accessibility"),
  TUTORIAL("How-To Guide"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdiSettingsSheet(
  uiState: LauncherUiState,
  initialTab: SettingsTab = SettingsTab.SETUP,
  onUpdateCustomization: ((LauncherCustomization) -> LauncherCustomization) -> Unit,
  onKeyDraftChange: (String) -> Unit,
  onSaveKey: () -> Unit,
  onOpenAiStudio: () -> Unit,
  onApplyDetectedKey: () -> Unit,
  onDismissDetectedKey: () -> Unit,
  onProxyTokenDraftChange: (String) -> Unit,
  onSaveProxyToken: () -> Unit,
  onOpenFullSettings: () -> Unit,
  onOpenAccessibility: () -> Unit,
  onOpenOverlay: () -> Unit,
  onOpenDefaultLauncher: () -> Unit,
  onOpenNotificationAccess: () -> Unit,
  onRequestContacts: () -> Unit,
  onOpenDisplaySettings: () -> Unit,
  onOpenWallpaperPicker: () -> Unit,
  onUnhideAllApps: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
  val cfg = uiState.customization

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Color(0xFF0E1526),
    contentColor = Color.White,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 420.dp, max = 640.dp)
        .padding(horizontal = 20.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Adi Control Center",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          TextButton(onClick = onOpenFullSettings) {
            Text("Full App")
          }
          TextButton(onClick = onDismiss) {
            Text("Done")
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(SettingsTab.entries) { tab ->
          FilterChip(
            selected = selectedTab == tab,
            onClick = { selectedTab = tab },
            label = { Text(tab.title) },
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      HorizontalDivider()
      Spacer(modifier = Modifier.height(12.dp))

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f, fill = false)
          .verticalScroll(rememberScrollState())
          .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        when (selectedTab) {
          SettingsTab.SETUP -> SetupSection(
            uiState = uiState,
            cfg = cfg,
            onUpdate = onUpdateCustomization,
            onKeyDraftChange = onKeyDraftChange,
            onSaveKey = onSaveKey,
            onOpenAiStudio = onOpenAiStudio,
            onApplyDetectedKey = onApplyDetectedKey,
            onDismissDetectedKey = onDismissDetectedKey,
            onProxyTokenDraftChange = onProxyTokenDraftChange,
            onSaveProxyToken = onSaveProxyToken,
            onOpenAccessibility = onOpenAccessibility,
            onOpenOverlay = onOpenOverlay,
            onOpenDefaultLauncher = onOpenDefaultLauncher,
            onOpenNotificationAccess = onOpenNotificationAccess,
            onRequestContacts = onRequestContacts,
          )
          SettingsTab.WIDGETS -> WidgetsSection(
            uiState = uiState,
            cfg = cfg,
            onUpdate = onUpdateCustomization,
            onOpenWallpaperPicker = onOpenWallpaperPicker,
            onUnhideAllApps = onUnhideAllApps,
          )
          SettingsTab.TEXT_FONT -> TextFontSection(
            cfg = cfg,
            onUpdate = onUpdateCustomization,
            onOpenDisplaySettings = onOpenDisplaySettings,
          )
          SettingsTab.ACCESSIBILITY -> AccessibilitySection(
            cfg = cfg,
            onUpdate = onUpdateCustomization,
            onOpenAccessibility = onOpenAccessibility,
            onOpenDisplaySettings = onOpenDisplaySettings,
          )
          SettingsTab.TUTORIAL -> TutorialSection(
            tutorialCompleted = cfg.tutorialCompleted,
            onMarkDone = {
              onUpdateCustomization { it.copy(tutorialCompleted = true) }
              onDismiss()
            },
            onOpenSetup = { selectedTab = SettingsTab.SETUP },
          )
        }
      }
    }
  }
}

@Composable
private fun SetupSection(
  uiState: LauncherUiState,
  cfg: LauncherCustomization,
  onUpdate: ((LauncherCustomization) -> LauncherCustomization) -> Unit,
  onKeyDraftChange: (String) -> Unit,
  onSaveKey: () -> Unit,
  onOpenAiStudio: () -> Unit,
  onApplyDetectedKey: () -> Unit,
  onDismissDetectedKey: () -> Unit,
  onProxyTokenDraftChange: (String) -> Unit,
  onSaveProxyToken: () -> Unit,
  onOpenAccessibility: () -> Unit,
  onOpenOverlay: () -> Unit,
  onOpenDefaultLauncher: () -> Unit,
  onOpenNotificationAccess: () -> Unit,
  onRequestContacts: () -> Unit,
) {
  Text(
    text = "Permissions",
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
  )
  PermissionRow(
    label = "Default Home Launcher",
    granted = uiState.isDefaultLauncher,
    onClick = onOpenDefaultLauncher,
  )
  PermissionRow(
    label = "Accessibility Agent",
    granted = uiState.isAccessibilityEnabled,
    onClick = onOpenAccessibility,
  )
  PermissionRow(
    label = "Floating Overlay",
    granted = uiState.isOverlayGranted,
    onClick = onOpenOverlay,
  )
  PermissionRow(
    label = "Notification Peek Access",
    granted = uiState.isNotificationAccessGranted,
    onClick = onOpenNotificationAccess,
  )
  PermissionRow(
    label = "Contacts Search",
    granted = uiState.isContactsGranted,
    onClick = onRequestContacts,
  )

  HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

  Text(
    text = "AI Mode (Zero-Key Proxy or BYOK)",
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
  )
  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    items(AdiAiMode.entries) { mode ->
      FilterChip(
        selected = cfg.aiMode == mode,
        onClick = { onUpdate { it.copy(aiMode = mode) } },
        label = { Text(mode.label) },
      )
    }
  }
  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    items(AdiGeminiModel.entries) { model ->
      FilterChip(
        selected = cfg.geminiModel == model,
        onClick = { onUpdate { it.copy(geminiModel = model) } },
        label = { Text(model.label) },
      )
    }
  }
  if (cfg.aiMode == AdiAiMode.MANAGED_PROXY) {
    var showCustomProxy by remember { mutableStateOf(false) }
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp),
      colors = CardDefaults.cardColors(
        containerColor = if (cfg.isProxyConfigured) Color(0x285EEAD4) else Color(0x287C9EFF),
      ),
    ) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = if (cfg.isProxyConfigured) "Managed AI Ready — No API key needed" else "Managed AI server not linked yet",
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
          color = Color.White,
        )
        Text(
          text = if (cfg.isProxyConfigured) {
            "Your requests are routed securely through the pre-configured backend."
          } else {
            "Deploy proxy/worker.js and add its link, or switch to Manual Key for now."
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    TextButton(onClick = { showCustomProxy = !showCustomProxy }) {
      Text(if (showCustomProxy) "Hide Custom Server" else "Advanced: Use Custom Server")
    }
    if (showCustomProxy) {
      OutlinedTextField(
        value = cfg.managedProxyUrl,
        onValueChange = { url -> onUpdate { it.copy(managedProxyUrl = url) } },
        label = { Text("Custom Proxy URL (https://...)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = uiState.proxyTokenDraft,
        onValueChange = onProxyTokenDraftChange,
        label = { Text(if (uiState.hasProxyToken) "Bearer Token (Saved)" else "Optional Bearer Token") },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth(),
      )
      Button(
        onClick = onSaveProxyToken,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text("Save Custom Server")
      }
    }
  } else {
    Text(
      text = "Copy your free key from Google AI Studio and return to Adi — we'll offer to save it automatically.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    OutlinedButton(
      onClick = onOpenAiStudio,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text("Get Free Gemini API Key (AI Studio)")
    }
    uiState.detectedClipboardKey?.let { detected ->
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Gemini key detected in clipboard (${detected.take(8)}...)",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = Color.White,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = onApplyDetectedKey,
              modifier = Modifier.weight(1f),
            ) {
              Text("Use Key")
            }
            TextButton(
              onClick = onDismissDetectedKey,
              modifier = Modifier.weight(1f),
            ) {
              Text("Dismiss")
            }
          }
        }
      }
    }
    OutlinedTextField(
      value = uiState.geminiApiKeyDraft,
      onValueChange = onKeyDraftChange,
      label = {
        Text(
          if (uiState.hasGeminiKey) "Gemini API Key (Configured)"
          else "Gemini API Key",
        )
      },
      singleLine = true,
      visualTransformation = PasswordVisualTransformation(),
      modifier = Modifier.fillMaxWidth(),
    )
    Button(
      onClick = onSaveKey,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text("Save API Key")
    }
  }
}

@Composable
private fun WidgetsSection(
  uiState: LauncherUiState,
  cfg: LauncherCustomization,
  onUpdate: ((LauncherCustomization) -> LauncherCustomization) -> Unit,
  onOpenWallpaperPicker: () -> Unit,
  onUnhideAllApps: () -> Unit,
) {
  Text(
    text = "Home Screen Widgets",
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
  )
  ToggleRow(
    title = "Clock & Date Widget",
    subtitle = "Display live clock and date at top of home",
    checked = cfg.showClockWidget,
    onCheckedChange = { v -> onUpdate { it.copy(showClockWidget = v) } },
  )
  ToggleRow(
    title = "24-Hour Clock Format",
    subtitle = "Use 14:30 instead of 2:30 PM",
    checked = cfg.clock24Hour,
    onCheckedChange = { v -> onUpdate { it.copy(clock24Hour = v) } },
  )
  ToggleRow(
    title = "Battery & Device Status Pill",
    subtitle = "Show battery %, charging state, and agent status",
    checked = cfg.showSystemStatusWidget,
    onCheckedChange = { v -> onUpdate { it.copy(showSystemStatusWidget = v) } },
  )
  ToggleRow(
    title = "Notification Peek Cards",
    subtitle = "Show recent messages on home with 1-tap AI reply",
    checked = cfg.showNotificationsWidget,
    onCheckedChange = { v -> onUpdate { it.copy(showNotificationsWidget = v) } },
  )
  ToggleRow(
    title = "Quick Suggestion Chips",
    subtitle = "One-tap prompts below the Adi command bar",
    checked = cfg.showQuickSuggestionsWidget,
    onCheckedChange = { v -> onUpdate { it.copy(showQuickSuggestionsWidget = v) } },
  )
  ToggleRow(
    title = "Pinned Apps Dock",
    subtitle = "Show up to 4 pinned favorite apps above All Apps",
    checked = cfg.showPinnedDockWidget,
    onCheckedChange = { v -> onUpdate { it.copy(showPinnedDockWidget = v) } },
  )
  ToggleRow(
    title = "Minimalist Text-Only Mode",
    subtitle = "Hide home dock icons for a distraction-free text layout",
    checked = cfg.minimalistTextMode,
    onCheckedChange = { v -> onUpdate { it.copy(minimalistTextMode = v) } },
  )

  HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

  Text(
    text = "Icon Style & Shape",
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
  )
  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    items(AdiIconShape.entries) { shape ->
      FilterChip(
        selected = cfg.iconShape == shape,
        onClick = { onUpdate { it.copy(iconShape = shape) } },
        label = { Text(shape.label) },
      )
    }
  }

  HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

  Text(
    text = "Gestures & Appearance",
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
  )
  ToggleRow(
    title = "Smart Voice Wake-Up (\"Adi\")",
    subtitle = "Say \"Adi\" on Home to wake up with a glow effect (pauses in Eco Mode & background)",
    checked = cfg.voiceWakeEnabled,
    onCheckedChange = { v -> onUpdate { it.copy(voiceWakeEnabled = v) } },
  )
  ToggleRow(
    title = "Double-Tap to Lock Screen",
    subtitle = "Double-tap empty home space to lock (requires Accessibility)",
    checked = cfg.doubleTapToLock,
    onCheckedChange = { v -> onUpdate { it.copy(doubleTapToLock = v) } },
  )
  ToggleRow(
    title = "Swipe Down for Notifications",
    subtitle = "Swipe down on home screen to pull notification shade",
    checked = cfg.swipeDownNotifications,
    onCheckedChange = { v -> onUpdate { it.copy(swipeDownNotifications = v) } },
  )
  OutlinedButton(
    onClick = onOpenWallpaperPicker,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text("Change System Wallpaper")
  }
  if (uiState.hiddenPackages.isNotEmpty()) {
    OutlinedButton(
      onClick = onUnhideAllApps,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text("Restore ${uiState.hiddenPackages.size} Hidden App(s)")
    }
  }
}

@Composable
private fun TextFontSection(
  cfg: LauncherCustomization,
  onUpdate: ((LauncherCustomization) -> LauncherCustomization) -> Unit,
  onOpenDisplaySettings: () -> Unit,
) {
  Text(
    text = "Font Family",
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
  )
  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    items(AdiFontStyle.entries) { style ->
      FilterChip(
        selected = cfg.fontStyle == style,
        onClick = { onUpdate { it.copy(fontStyle = style) } },
        label = { Text(style.label, fontFamily = style.family) },
      )
    }
  }

  Text(
    text = "Text Size Scale",
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
  )
  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    items(AdiTextScale.entries) { scale ->
      FilterChip(
        selected = cfg.textScale == scale,
        onClick = { onUpdate { it.copy(textScale = scale) } },
        label = { Text(scale.label) },
      )
    }
  }

  ToggleRow(
    title = "Bold Clock Numerals",
    subtitle = "Higher visual weight for the home clock",
    checked = cfg.boldClock,
    onCheckedChange = { v -> onUpdate { it.copy(boldClock = v) } },
  )

  Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    shape = RoundedCornerShape(14.dp),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = "Live Typography Preview",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = "Ask Adi to automate your day.",
        fontFamily = cfg.fontStyle.family,
        fontSize = (16f * cfg.textScale.multiplier).sp,
      )
    }
  }

  OutlinedButton(
    onClick = onOpenDisplaySettings,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text("Open Android System Display & Font Settings")
  }
}

@Composable
private fun AccessibilitySection(
  cfg: LauncherCustomization,
  onUpdate: ((LauncherCustomization) -> LauncherCustomization) -> Unit,
  onOpenAccessibility: () -> Unit,
  onOpenDisplaySettings: () -> Unit,
) {
  Text(
    text = "Adi Accessibility Controls",
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
  )
  ToggleRow(
    title = "High Contrast Mode",
    subtitle = "Solid dark surfaces and high-contrast borders",
    checked = cfg.highContrastMode,
    onCheckedChange = { v -> onUpdate { it.copy(highContrastMode = v) } },
  )
  ToggleRow(
    title = "Reduce Motion",
    subtitle = "Pause ambient orb animations and transitions",
    checked = cfg.reduceMotion,
    onCheckedChange = { v -> onUpdate { it.copy(reduceMotion = v) } },
  )
  ToggleRow(
    title = "Large Touch Targets",
    subtitle = "Bigger app icons (56dp) and taller dock buttons",
    checked = cfg.largeTouchTargets,
    onCheckedChange = { v -> onUpdate { it.copy(largeTouchTargets = v) } },
  )
  ToggleRow(
    title = "Haptic Feedback",
    subtitle = "Tactile vibration when launching apps or prompts",
    checked = cfg.hapticFeedback,
    onCheckedChange = { v -> onUpdate { it.copy(hapticFeedback = v) } },
  )
  ToggleRow(
    title = "Confirm Every AI Action",
    subtitle = "Require confirmation dialog before every step",
    checked = cfg.confirmAllActions,
    onCheckedChange = { v -> onUpdate { it.copy(confirmAllActions = v) } },
  )

  HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

  OutlinedButton(
    onClick = onOpenAccessibility,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text("Open Android Accessibility Settings")
  }
  OutlinedButton(
    onClick = onOpenDisplaySettings,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text("Open Android Display & Text Settings")
  }
}

@Composable
private fun TutorialSection(
  tutorialCompleted: Boolean,
  onMarkDone: () -> Unit,
  onOpenSetup: () -> Unit,
) {
  val steps = listOf(
    "1. Set Adi as Home" to "Open Setup & AI -> tap Default Home Launcher and select Adi so pressing Home always brings you here.",
    "2. Enable Agent & Overlay" to "Enable Accessibility Agent (for reading/clicking inside apps) and Floating Overlay (for the live Stop pill).",
    "3. Add Gemini API Key" to "Paste your Gemini key in Setup & AI to unlock multi-step automation and screen Q&A.",
    "4. Run Commands by Text or Voice" to "Type app names for instant <10ms launch, tap Mic to speak, or enter multi-step goals like \"Turn on DND and set alarm for 7 AM\".",
    "5. Customize Widgets, Fonts & Accessibility" to "Swipe up for All Apps, long-press any app to pin it to your dock, and use the tabs above to customize widgets, fonts, and accessibility.",
  )

  steps.forEach { (title, body) ->
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
    ) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = body,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    OutlinedButton(
      onClick = onOpenSetup,
      modifier = Modifier.weight(1f),
    ) {
      Text("Go to Setup")
    }
    Button(
      onClick = onMarkDone,
      modifier = Modifier.weight(1f),
    ) {
      Text(if (tutorialCompleted) "Close Guide" else "Got It")
    }
  }
}

@Composable
private fun ToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 6.dp, horizontal = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(text = title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
private fun PermissionRow(
  label: String,
  granted: Boolean,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 8.dp, horizontal = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.bodyMedium)
    if (granted) {
      Icon(
        imageVector = Icons.Default.Check,
        contentDescription = "Enabled",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
    } else {
      Text(
        text = "Enable",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}
