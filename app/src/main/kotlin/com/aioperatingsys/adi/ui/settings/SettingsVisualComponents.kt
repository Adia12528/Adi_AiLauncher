package com.aioperatingsys.adi.ui.settings

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aioperatingsys.adi.data.prefs.AdiAccentTheme
import com.aioperatingsys.adi.data.prefs.AdiLockClockStyle
import com.aioperatingsys.adi.data.prefs.LauncherCustomization
import com.aioperatingsys.adi.ui.theme.AdiThemeAmbientParticles
import java.time.LocalTime
import java.time.format.DateTimeFormatter

fun accentPalette(theme: AdiAccentTheme): Pair<Color, Color> = when (theme) {
  AdiAccentTheme.AURORA -> Color(0xFF5EEAD4) to Color(0xFFB388FF)
  AdiAccentTheme.EMERALD -> Color(0xFF34D399) to Color(0xFF2DD4BF)
  AdiAccentTheme.SUNSET -> Color(0xFFFDBA74) to Color(0xFFFB7185)
  AdiAccentTheme.OCEAN -> Color(0xFF38BDF8) to Color(0xFF6366F1)
  AdiAccentTheme.MONO -> Color(0xFFE5E7EB) to Color(0xFF9CA3AF)
}

/**
 * Interactive mini-phone live preview reacting instantly to theme, clock & eco settings.
 */
@Composable
fun AdiLivePreviewHero(
  cfg: LauncherCustomization,
  batteryPercent: Int,
  grantedPerms: Int,
  totalPerms: Int,
  onOpenLockPreview: () -> Unit,
  onSelectTheme: (AdiAccentTheme) -> Unit,
) {
  val (a1, a2) = accentPalette(cfg.accentTheme)
  val now = remember { LocalTime.now() }
  val timeStr = remember(cfg.clock24Hour) {
    now.format(DateTimeFormatter.ofPattern(if (cfg.clock24Hour) "HH:mm" else "h:mm"))
  }

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    color = if (cfg.ultraLowPowerMode) Color.Black else Color(0xFF0C1324),
    border = BorderStroke(
      1.dp,
      Brush.verticalGradient(listOf(a1.copy(alpha = 0.55f), Color.White.copy(alpha = 0.08f))),
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Mini Live Phone Preview
        Surface(
          onClick = onOpenLockPreview,
          modifier = Modifier
            .width(96.dp)
            .height(142.dp),
          shape = RoundedCornerShape(20.dp),
          color = if (cfg.ultraLowPowerMode) Color.Black else Color(0xFF060913),
          border = BorderStroke(2.dp, Color.White.copy(alpha = 0.22f)),
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            if (!cfg.ultraLowPowerMode) {
              Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                  brush = Brush.radialGradient(
                    listOf(a1.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(size.width * 0.25f, size.height * 0.22f),
                    radius = size.width * 0.9f,
                  ),
                  radius = size.width * 0.9f,
                  center = Offset(size.width * 0.25f, size.height * 0.22f),
                )
                drawCircle(
                  brush = Brush.radialGradient(
                    listOf(a2.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(size.width * 0.8f, size.height * 0.72f),
                    radius = size.width * 0.85f,
                  ),
                  radius = size.width * 0.85f,
                  center = Offset(size.width * 0.8f, size.height * 0.72f),
                )
              }
              AdiThemeAmbientParticles(
                theme = cfg.accentTheme,
                animSpeed = cfg.animationSpeed,
                enabled = !cfg.reduceMotion && !cfg.ultraLowPowerMode,
                particleCount = 8,
              )
            }
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Box(
                modifier = Modifier
                  .width(24.dp)
                  .height(3.dp)
                  .clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.35f)),
              )
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = timeStr,
                  fontSize = if (cfg.lockClockStyle == AdiLockClockStyle.STACKED_DEPTH) 22.sp else 18.sp,
                  fontWeight = FontWeight.Bold,
                  color = a1,
                )
                Text(
                  text = cfg.accentTheme.label,
                  fontSize = 9.sp,
                  color = Color.White.copy(alpha = 0.75f),
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(4) {
                  Box(
                    modifier = Modifier
                      .size(12.dp)
                      .clip(RoundedCornerShape(4.dp))
                      .background(Color.White.copy(alpha = 0.24f)),
                  )
                }
              }
            }
          }
        }

        // Right: Live Rings & Theme Swatches
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            CircularMetricRing(
              progress = batteryPercent / 100f,
              valueText = "$batteryPercent%",
              label = "Battery",
              color = if (batteryPercent < 25) Color(0xFFFB7185) else a1,
              size = 58.dp,
            )
            CircularMetricRing(
              progress = grantedPerms.toFloat() / totalPerms.coerceAtLeast(1).toFloat(),
              valueText = "$grantedPerms/$totalPerms",
              label = "Setup",
              color = if (grantedPerms >= totalPerms) Color(0xFF34D399) else a2,
              size = 58.dp,
            )
          }

          // Interactive Dual-Color Gradient Swatches
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            AdiAccentTheme.entries.forEach { theme ->
              val (c1, c2) = accentPalette(theme)
              val selected = cfg.accentTheme == theme
              Box(
                modifier = Modifier
                  .size(if (selected) 32.dp else 26.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(listOf(c1, c2)))
                  .border(
                    width = if (selected) 2.dp else 0.dp,
                    color = if (selected) Color.White else Color.Transparent,
                    shape = CircleShape,
                  )
                  .clickable { onSelectTheme(theme) },
                contentAlignment = Alignment.Center,
              ) {
                if (selected) {
                  Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = theme.label,
                    tint = Color(0xFF06101C),
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Animated circular progress gauge for Battery and Setup completion.
 */
@Composable
fun CircularMetricRing(
  progress: Float,
  valueText: String,
  label: String,
  color: Color,
  size: Dp = 56.dp,
) {
  val animatedProgress by animateFloatAsState(
    targetValue = progress.coerceIn(0f, 1f),
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "ring_progress",
  )
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val stroke = 5.dp.toPx()
        val inset = stroke / 2f
        val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
        drawArc(
          color = Color.White.copy(alpha = 0.14f),
          startAngle = -90f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = Offset(inset, inset),
          size = arcSize,
          style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawArc(
          color = color,
          startAngle = -90f,
          sweepAngle = 360f * animatedProgress,
          useCenter = false,
          topLeft = Offset(inset, inset),
          size = arcSize,
          style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
      }
      Text(
        text = valueText,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = Color.White,
      )
    }
    Spacer(modifier = Modifier.height(3.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = Color(0xFF93A4C3),
    )
  }
}

/**
 * 2x2 interactive visual Quick-Control tile grid inside Settings.
 */
@Composable
fun SettingsQuickTileGrid(
  voiceWake: Boolean,
  focusMode: Boolean,
  ecoMode: Boolean,
  accent: Color,
  onToggleVoiceWake: () -> Unit,
  onToggleFocus: () -> Unit,
  onToggleEco: () -> Unit,
  onOpenLock: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      VisualToggleTile(
        icon = Icons.Default.Mic,
        title = "Voice Wake",
        stateLabel = if (voiceWake) "Listening" else "Off",
        active = voiceWake,
        accent = accent,
        onClick = onToggleVoiceWake,
        modifier = Modifier.weight(1f),
      )
      VisualToggleTile(
        icon = Icons.Default.DoNotDisturbOn,
        title = "Focus Mode",
        stateLabel = if (focusMode) "Active" else "Off",
        active = focusMode,
        accent = accent,
        onClick = onToggleFocus,
        modifier = Modifier.weight(1f),
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      VisualToggleTile(
        icon = Icons.Default.Bolt,
        title = "Eco OLED",
        stateLabel = if (ecoMode) "Ultra Low" else "Normal",
        active = ecoMode,
        accent = Color(0xFF34D399),
        onClick = onToggleEco,
        modifier = Modifier.weight(1f),
      )
      VisualToggleTile(
        icon = Icons.Default.Lock,
        title = "3D Lock",
        stateLabel = "Preview →",
        active = false,
        accent = Color(0xFFB388FF),
        onClick = onOpenLock,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun VisualToggleTile(
  icon: ImageVector,
  title: String,
  stateLabel: String,
  active: Boolean,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed) 0.95f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "tile_scale",
  )

  Surface(
    onClick = onClick,
    interactionSource = interactionSource,
    modifier = modifier.scale(scale),
    shape = RoundedCornerShape(18.dp),
    color = if (active) accent.copy(alpha = 0.22f) else Color(0xFF0E1629),
    border = BorderStroke(
      1.dp,
      if (active) accent.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.14f),
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 13.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (active) accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = if (active) accent else Color(0xFFD6E0F5),
          modifier = Modifier
            .padding(7.dp)
            .size(18.dp),
        )
      }
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = Color.White,
        )
        Text(
          text = stateLabel,
          style = MaterialTheme.typography.labelSmall,
          color = if (active) accent else Color(0xFF93A4C3),
        )
      }
    }
  }
}
