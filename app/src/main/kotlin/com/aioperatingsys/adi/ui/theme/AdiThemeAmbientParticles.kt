package com.aioperatingsys.adi.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.aioperatingsys.adi.data.prefs.AdiAccentTheme
import com.aioperatingsys.adi.data.prefs.AdiAnimSpeed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class AmbientParticle(
  val seedX: Float,
  val seedY: Float,
  val sizeDp: Float,
  val speed: Float,
  val swayAmp: Float,
  val phase: Float,
  val baseAlpha: Float,
)

/**
 * Battery-safe, theme-matched aesthetic floating particles:
 * - Aurora: twinkling 4-point sparkles
 * - Emerald: swaying glowing firefly orbs
 * - Sunset: warm floating bokeh petals
 * - Ocean: translucent rising bubbles with specular dot
 * - Mono: serene minimal snow/dust specks
 *
 * Automatically disables all infinite animation when [enabled] is false or
 * [animSpeed] is [AdiAnimSpeed.OFF].
 */
@Composable
fun AdiThemeAmbientParticles(
  theme: AdiAccentTheme,
  animSpeed: AdiAnimSpeed = AdiAnimSpeed.NORMAL,
  enabled: Boolean = true,
  particleCount: Int = 14,
  modifier: Modifier = Modifier,
) {
  if (!enabled || animSpeed == AdiAnimSpeed.OFF || animSpeed.factor <= 0f) return

  val particles = remember(theme, particleCount) {
    val rng = Random(theme.ordinal * 997 + particleCount * 31)
    List(particleCount) {
      AmbientParticle(
        seedX = rng.nextFloat(),
        seedY = rng.nextFloat(),
        sizeDp = 2.5f + rng.nextFloat() * 4.5f,
        speed = 0.55f + rng.nextFloat() * 0.9f,
        swayAmp = 0.02f + rng.nextFloat() * 0.045f,
        phase = rng.nextFloat() * (2f * PI).toFloat(),
        baseAlpha = 0.28f + rng.nextFloat() * 0.45f,
      )
    }
  }

  val baseDuration = (14_000f / animSpeed.factor).toInt().coerceIn(5_000, 30_000)
  val transition = rememberInfiniteTransition(label = "adi_theme_particles")
  val t by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = baseDuration, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "particle_progress",
  )

  val (c1, c2) = when (theme) {
    AdiAccentTheme.AURORA -> Color(0xFF5EEAD4) to Color(0xFFC4B5FD)
    AdiAccentTheme.EMERALD -> Color(0xFF6EE7B7) to Color(0xFFA7F3D0)
    AdiAccentTheme.SUNSET -> Color(0xFFFDBA74) to Color(0xFFFDA4AF)
    AdiAccentTheme.OCEAN -> Color(0xFF7DD3FC) to Color(0xFFA5B4FC)
    AdiAccentTheme.MONO -> Color(0xFFF3F4F6) to Color(0xFF9CA3AF)
  }

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    particles.forEachIndexed { idx, p ->
      val color = if (idx % 2 == 0) c1 else c2
      val rad = p.sizeDp.dp.toPx()
      val drift = (p.seedY - t * p.speed + 2f) % 1f
      val y = if (theme == AdiAccentTheme.MONO) ((p.seedY + t * p.speed) % 1f) * h else drift * h
      val sway = sin((t * 2f * PI * p.speed + p.phase)).toFloat() * p.swayAmp * w
      val x = ((p.seedX * w) + sway).coerceIn(rad, (w - rad).coerceAtLeast(rad))
      val twinkle = (0.55f + 0.45f * sin(t * 4f * PI + p.phase).toFloat()).coerceIn(0.2f, 1f)
      val alpha = (p.baseAlpha * twinkle).coerceIn(0.08f, 0.85f)

      when (theme) {
        AdiAccentTheme.AURORA -> drawCuteSparkle(Offset(x, y), rad * 1.15f, color.copy(alpha = alpha))
        AdiAccentTheme.EMERALD -> {
          drawCircle(color = color.copy(alpha = alpha * 0.35f), radius = rad * 1.9f, center = Offset(x, y))
          drawCircle(color = color.copy(alpha = alpha), radius = rad * 0.65f, center = Offset(x, y))
        }
        AdiAccentTheme.SUNSET -> {
          // Soft glowing bokeh orb / petal
          drawCircle(color = color.copy(alpha = alpha * 0.45f), radius = rad * 1.5f, center = Offset(x, y))
          drawCircle(color = Color.White.copy(alpha = alpha * 0.5f), radius = rad * 0.45f, center = Offset(x - rad * 0.25f, y - rad * 0.25f))
        }
        AdiAccentTheme.OCEAN -> {
          drawCircle(
            color = color.copy(alpha = alpha * 0.72f),
            radius = rad,
            center = Offset(x, y),
            style = Stroke(width = 1.2.dp.toPx()),
          )
          drawCircle(
            color = Color.White.copy(alpha = alpha * 0.8f),
            radius = rad * 0.24f,
            center = Offset(x - rad * 0.32f, y - rad * 0.32f),
          )
        }
        AdiAccentTheme.MONO -> {
          drawCircle(color = color.copy(alpha = alpha * 0.75f), radius = rad * 0.55f, center = Offset(x, y))
        }
      }
    }
  }
}

private fun DrawScope.drawCuteSparkle(center: Offset, r: Float, color: Color) {
  val inner = r * 0.28f
  val path = Path().apply {
    moveTo(center.x, center.y - r)
    quadraticTo(center.x + inner * cos(0.0).toFloat(), center.y - inner, center.x + r, center.y)
    quadraticTo(center.x + inner, center.y + inner, center.x, center.y + r)
    quadraticTo(center.x - inner, center.y + inner, center.x - r, center.y)
    quadraticTo(center.x - inner, center.y - inner, center.x, center.y - r)
    close()
  }
  drawPath(path = path, color = color)
}
