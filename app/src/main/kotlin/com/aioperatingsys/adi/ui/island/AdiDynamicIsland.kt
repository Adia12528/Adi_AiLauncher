package com.aioperatingsys.adi.ui.island

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aioperatingsys.adi.agent.notifications.AdiNotificationListenerService
import com.aioperatingsys.adi.agent.notifications.MediaPeek

/**
 * Adi Dynamic Island: A glossy, morphing top-center capsule inspired by
 * Dynamic Island / Pixel At-a-Glance. Auto-displays live Media playback,
 * Charging status, Focus/Eco modes, or Weather, and expands smoothly on tap
 * into inline media controls + instant Quick Action dock.
 */
@Composable
fun AdiDynamicIsland(
  media: MediaPeek?,
  batteryPercent: Int,
  isCharging: Boolean,
  focusEnabled: Boolean,
  ecoEnabled: Boolean,
  weatherText: String?,
  accentColor: Color,
  onToggleFocus: () -> Unit,
  onToggleEco: () -> Unit,
  onOpenLock: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var expanded by remember { mutableStateOf(false) }
  var torchOn by remember { mutableStateOf(false) }

  fun toggleTorch() {
    runCatching {
      val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
      val camId = cm.cameraIdList.firstOrNull { id ->
        val chars = cm.getCameraCharacteristics(id)
        chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
          chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
      } ?: return
      val next = !torchOn
      cm.setTorchMode(camId, next)
      torchOn = next
    }
  }

  Surface(
    modifier = modifier
      .animateContentSize(
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMedium,
        ),
      )
      .clip(RoundedCornerShape(if (expanded) 26.dp else 99.dp))
      .clickable { expanded = !expanded },
    shape = RoundedCornerShape(if (expanded) 26.dp else 99.dp),
    color = Color(0xEC060A14),
    border = BorderStroke(
      width = 1.dp,
      brush = Brush.horizontalGradient(
        listOf(
          accentColor.copy(alpha = if (expanded || media != null || isCharging) 0.72f else 0.35f),
          Color.White.copy(alpha = 0.22f),
          accentColor.copy(alpha = if (expanded || media != null) 0.55f else 0.22f),
        ),
      ),
    ),
    shadowElevation = if (expanded) 16.dp else 8.dp,
  ) {
    AnimatedContent(
      targetState = expanded,
      transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
      label = "island_morph",
    ) { isExpanded ->
      if (!isExpanded) {
        // COMPACT CAPSULE STATE
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          when {
            media != null -> {
              IslandMiniBars(color = accentColor, playing = media.isPlaying)
              Text(
                text = media.title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(120.dp),
              )
              Box(
                modifier = Modifier
                  .size(7.dp)
                  .clip(CircleShape)
                  .background(accentColor),
              )
            }
            isCharging -> {
              Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = "Charging",
                tint = Color(0xFF34D399),
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = "Charging · $batteryPercent%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFF34D399),
              )
            }
            focusEnabled -> {
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(accentColor),
              )
              Text(
                text = "Focus Active",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
              )
            }
            ecoEnabled -> {
              Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = "Eco OLED",
                tint = Color(0xFF34D399),
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "Eco OLED",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFF34D399),
              )
            }
            else -> {
              Box(
                modifier = Modifier
                  .size(7.dp)
                  .clip(CircleShape)
                  .background(accentColor),
              )
              Text(
                text = if (!weatherText.isNullOrBlank()) "Adi · $weatherText" else "Adi · $batteryPercent%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = Color(0xFFE2E8F0),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      } else {
        // EXPANDED INTERACTIVE COMMAND CAPSULE
        Column(
          modifier = Modifier
            .width(308.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (media != null) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              IslandMiniBars(color = accentColor, playing = media.isPlaying)
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = media.title,
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = media.artist.ifBlank { media.appName },
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFF93A4C3),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (media.token != null) {
                IconButton(
                  onClick = { AdiNotificationListenerService.skipPrevMedia(context) },
                  modifier = Modifier.size(30.dp),
                ) {
                  Icon(Icons.Default.SkipPrevious, contentDescription = "Prev", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                IconButton(
                  onClick = { AdiNotificationListenerService.toggleMediaPlayPause(context) },
                  modifier = Modifier.size(32.dp),
                ) {
                  Icon(
                    imageVector = if (media.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play or Pause",
                    tint = accentColor,
                    modifier = Modifier.size(22.dp),
                  )
                }
                IconButton(
                  onClick = { AdiNotificationListenerService.skipNextMedia(context) },
                  modifier = Modifier.size(30.dp),
                ) {
                  Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(18.dp))
                }
              }
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Adi Command Island",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
              )
              Text(
                text = if (isCharging) "⚡ $batteryPercent%" else "$batteryPercent%",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isCharging) Color(0xFF34D399) else Color(0xFFD6E0F5),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            IslandActionChip(
              icon = if (torchOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
              label = "Torch",
              active = torchOn,
              accent = accentColor,
              onClick = { toggleTorch() },
            )
            IslandActionChip(
              icon = Icons.Default.DoNotDisturbOn,
              label = "Focus",
              active = focusEnabled,
              accent = accentColor,
              onClick = onToggleFocus,
            )
            IslandActionChip(
              icon = Icons.Default.Bolt,
              label = "Eco",
              active = ecoEnabled,
              accent = Color(0xFF34D399),
              onClick = onToggleEco,
            )
            IslandActionChip(
              icon = Icons.Default.Lock,
              label = "Lock",
              active = false,
              accent = accentColor,
              onClick = {
                expanded = false
                onOpenLock()
              },
            )
            IslandActionChip(
              icon = Icons.Default.Settings,
              label = "More",
              active = false,
              accent = accentColor,
              onClick = {
                expanded = false
                onOpenSettings()
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun IslandActionChip(
  icon: ImageVector,
  label: String,
  active: Boolean,
  accent: Color,
  onClick: () -> Unit,
) {
  Column(
    modifier = Modifier
      .clip(RoundedCornerShape(14.dp))
      .background(if (active) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f))
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = if (active) accent else Color.White,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = if (active) accent else Color(0xFFD6E0F5),
    )
  }
}

@Composable
private fun IslandMiniBars(color: Color, playing: Boolean) {
  val transition = rememberInfiniteTransition(label = "island_eq")
  val b1 by transition.animateFloat(
    initialValue = 0.35f,
    targetValue = if (playing) 1f else 0.45f,
    animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
    label = "ib1",
  )
  val b2 by transition.animateFloat(
    initialValue = if (playing) 0.95f else 0.55f,
    targetValue = 0.35f,
    animationSpec = infiniteRepeatable(tween(360, easing = LinearEasing), RepeatMode.Reverse),
    label = "ib2",
  )
  val b3 by transition.animateFloat(
    initialValue = 0.45f,
    targetValue = if (playing) 0.9f else 0.5f,
    animationSpec = infiniteRepeatable(tween(480, easing = LinearEasing), RepeatMode.Reverse),
    label = "ib3",
  )
  Row(
    horizontalArrangement = Arrangement.spacedBy(2.5.dp),
    verticalAlignment = Alignment.Bottom,
    modifier = Modifier.height(14.dp),
  ) {
    listOf(b1, b2, b3).forEach { frac ->
      Box(
        modifier = Modifier
          .width(2.5.dp)
          .height((13 * frac).dp)
          .clip(CircleShape)
          .background(color),
      )
    }
  }
}
