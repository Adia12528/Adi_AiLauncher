package com.aioperatingsys.adi.ui.main

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aioperatingsys.adi.agent.notifications.AdiNotificationListenerService
import com.aioperatingsys.adi.data.apps.AppCategory
import com.aioperatingsys.adi.data.apps.AppInfo
import com.aioperatingsys.adi.ui.media.AdiMediaCard

/**
 * Frosted glass 2x2 Smart App Folder card with bouncy spring press feel.
 */
@Composable
fun HomeFolderCard(
  title: String,
  apps: List<AppInfo>,
  iconShape: Shape,
  surfaceFill: Color,
  accentColor: Color,
  monochromeFilter: ColorFilter?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed) 0.94f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    label = "folder_bounce",
  )

  Column(
    modifier = modifier.scale(scale),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Surface(
      onClick = onClick,
      interactionSource = interactionSource,
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(1f),
      shape = RoundedCornerShape(26.dp),
      color = surfaceFill,
      border = BorderStroke(
        width = 1.dp,
        brush = Brush.verticalGradient(
          listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.12f)),
        ),
      ),
    ) {
      val preview = apps.take(4)
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(12.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          for (row in 0..1) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              for (col in 0..1) {
                val app = preview.getOrNull(row * 2 + col)
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                  contentAlignment = Alignment.Center,
                ) {
                  if (app?.iconBitmap != null) {
                    Image(
                      bitmap = app.iconBitmap,
                      contentDescription = app.label,
                      colorFilter = monochromeFilter,
                      modifier = Modifier
                        .size(40.dp)
                        .clip(iconShape),
                    )
                  } else if (app != null) {
                    Box(
                      modifier = Modifier
                        .size(40.dp)
                        .clip(iconShape)
                        .background(accentColor.copy(alpha = 0.25f)),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = app.label.take(1).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                      )
                    }
                  }
                }
              }
            }
          }
        }
        // Subtle count pill badge in top-right corner
        if (apps.size > 4) {
          Surface(
            modifier = Modifier.align(Alignment.TopEnd),
            shape = CircleShape,
            color = accentColor.copy(alpha = 0.90f),
          ) {
            Text(
              text = "${apps.size}",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = Color(0xFF04101C),
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
      }
    }

    Text(
      text = title,
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
      color = Color.White,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Expanded frosted glass folder overlay displaying all apps in a category folder.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpandedFolderDialog(
  title: String,
  apps: List<AppInfo>,
  iconShape: Shape,
  monochromeFilter: ColorFilter?,
  onAppClick: (AppInfo) -> Unit,
  onAppLongClick: (AppInfo) -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color(0xEC0E1629),
    titleContentColor = Color.White,
    title = {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
      )
    },
    text = {
      LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 360.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(apps, key = { if (it.activityName != null) "${it.packageName}/${it.activityName}" else it.packageName }) { app ->
          Column(
            modifier = Modifier
              .clip(RoundedCornerShape(14.dp))
              .combinedClickable(
                onClick = { onAppClick(app) },
                onLongClick = { onAppLongClick(app) },
              )
              .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (app.iconBitmap != null) {
              Image(
                bitmap = app.iconBitmap,
                contentDescription = app.label,
                colorFilter = monochromeFilter,
                modifier = Modifier
                  .size(48.dp)
                  .clip(iconShape),
              )
            } else {
              Box(
                modifier = Modifier
                  .size(48.dp)
                  .clip(iconShape)
                  .background(Color(0x445EEAD4)),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = app.label.take(1).uppercase(),
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White,
                )
              }
            }
            Text(
              text = app.label,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Close", color = Color(0xFF5EEAD4))
      }
    },
  )
}

/**
 * Animated pill dot indicator for Adi's multi-page Home Screen.
 */
@Composable
fun AdiPageIndicator(
  pageCount: Int,
  currentPage: Int,
  activeColor: Color,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    repeat(pageCount) { index ->
      val isSelected = index == currentPage
      val width by animateDpAsState(
        targetValue = if (isSelected) 20.dp else 6.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "page_dot_w",
      )
      Box(
        modifier = Modifier
          .width(width)
          .height(6.dp)
          .clip(CircleShape)
          .background(if (isSelected) activeColor else Color.White.copy(alpha = 0.35f)),
      )
    }
  }
}

/**
 * Page 2 of Home Screen: Smart 2x2 Folders, Quick System Controls & Daily Overview.
 */
@Composable
fun AdiWorkspacePage(
  apps: List<AppInfo>,
  iconShape: Shape,
  surfaceFill: Color,
  accentColor: Color,
  monochromeFilter: ColorFilter?,
  todayLaunchCount: Int,
  batteryPercent: Int,
  weatherText: String?,
  weatherCondition: String? = null,
  quickNotesCount: Int = 0,
  focusEnabled: Boolean = false,
  ecoEnabled: Boolean = false,
  voiceWakeEnabled: Boolean = false,
  onToggleFocus: () -> Unit = {},
  onToggleEco: () -> Unit = {},
  onToggleVoiceWake: () -> Unit = {},
  onOpenLockScreen: () -> Unit = {},
  onFolderClick: (AppCategory, List<AppInfo>) -> Unit,
  onQuickAction: (String) -> Unit,
) {
  val grouped = remember(apps) {
    AppCategory.entries
      .filter { it != AppCategory.ALL }
      .mapNotNull { cat ->
        val list = apps.filter { it.category == cat }
        if (list.isNotEmpty()) cat to list else null
      }
  }

  val context = androidx.compose.ui.platform.LocalContext.current
  val deviceStats = remember {
    runCatching {
      val stat = android.os.StatFs(android.os.Environment.getDataDirectory().path)
      val freeGb = stat.availableBytes / (1024L * 1024L * 1024L)
      val am = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
      val mi = android.app.ActivityManager.MemoryInfo()
      am?.getMemoryInfo(mi)
      val freeRamGb = mi.availMem / (1024.0 * 1024.0 * 1024.0)
      String.format(java.util.Locale.US, "%.1f GB RAM free • %d GB storage free", freeRamGb, freeGb)
    }.getOrNull()
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .safeDrawingPadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 560.dp)
        .fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Frosted Glance Header
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = surfaceFill,
        border = BorderStroke(
          1.dp,
          Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.12f)),
          ),
        ),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Your Space",
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
              color = Color.White,
            )
            Text(
              text = "$todayLaunchCount launches today • $batteryPercent% battery",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFD6E0F5),
            )
            if (!deviceStats.isNullOrBlank()) {
              Text(
                text = deviceStats,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor.copy(alpha = 0.90f),
              )
            }
            val briefParts = buildList {
              if (!weatherCondition.isNullOrBlank()) add(weatherCondition)
              if (quickNotesCount > 0) add("$quickNotesCount note${if (quickNotesCount == 1) "" else "s"} saved")
              if (focusEnabled) add("Focus active")
            }
            if (briefParts.isNotEmpty()) {
              Text(
                text = "Brief: ${briefParts.joinToString(" • ")}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
              )
            }
          }
          if (!weatherText.isNullOrBlank()) {
            Text(
              text = weatherText,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
              color = accentColor,
            )
          }
        }
      }

      // Live Media Now Playing Widget (appears automatically when music/media is active)
      val activeMedia by AdiNotificationListenerService.activeMedia.collectAsState()
      activeMedia?.let { media ->
        AdiMediaCard(
          media = media,
          accentColor = accentColor,
          surfaceFill = surfaceFill,
        )
      }

      // Interactive Quick Mode Trio (Focus / Eco OLED / Voice Wake)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        val modes = listOf(
          Triple("Focus", focusEnabled, onToggleFocus),
          Triple("Eco OLED", ecoEnabled, onToggleEco),
          Triple("Voice Wake", voiceWakeEnabled, onToggleVoiceWake),
        )
        modes.forEach { (label, active, onClick) ->
          Surface(
            onClick = onClick,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(18.dp),
            color = if (active) accentColor.copy(alpha = 0.25f) else surfaceFill,
            border = BorderStroke(
              1.dp,
              if (active) accentColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.22f),
            ),
          ) {
            Column(
              modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (active) accentColor else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = if (active) "On" else "Off",
                style = MaterialTheme.typography.labelSmall,
                color = if (active) Color.White else Color(0xFFB7C4E0),
              )
            }
          }
        }
      }

      // Quick Controls strip
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val actions = listOf(
          "3D Lock" to "ADI_LOCK_SCREEN",
          "Wi-Fi" to android.provider.Settings.ACTION_WIFI_SETTINGS,
          "Bluetooth" to android.provider.Settings.ACTION_BLUETOOTH_SETTINGS,
          "DND" to android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS,
          "Alarms" to android.provider.AlarmClock.ACTION_SHOW_ALARMS,
          "Display" to android.provider.Settings.ACTION_DISPLAY_SETTINGS,
        )
        items(actions) { (label, action) ->
          Surface(
            onClick = {
              if (action == "ADI_LOCK_SCREEN") onOpenLockScreen() else onQuickAction(action)
            },
            shape = RoundedCornerShape(16.dp),
            color = surfaceFill,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(2.dp))

      // Smart 2x2 Frosted Folders Grid (2 columns for crisp large touch targets)
      Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        grouped.chunked(2).forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            pair.forEach { (cat, list) ->
              HomeFolderCard(
                title = cat.title,
                apps = list,
                iconShape = iconShape,
                surfaceFill = surfaceFill,
                accentColor = accentColor,
                monochromeFilter = monochromeFilter,
                onClick = { onFolderClick(cat, list) },
                modifier = Modifier.weight(1f),
              )
            }
            if (pair.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(28.dp))
    }
  }
}
