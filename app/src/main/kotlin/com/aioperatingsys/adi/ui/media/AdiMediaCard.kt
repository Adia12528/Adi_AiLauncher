package com.aioperatingsys.adi.ui.media

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aioperatingsys.adi.agent.notifications.AdiNotificationListenerService
import com.aioperatingsys.adi.agent.notifications.MediaPeek

/**
 * Flagship frosted-glass Live Media Now Playing widget with real MediaController
 * transport controls (Prev / Play-Pause / Next) and animated equalizer bars.
 */
@Composable
fun AdiMediaCard(
  media: MediaPeek,
  accentColor: Color = Color(0xFF5EEAD4),
  surfaceFill: Color = Color(0xA60B1120),
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .clickable {
        runCatching {
          context.packageManager.getLaunchIntentForPackage(media.packageName)?.let {
            context.startActivity(it)
          }
        }
      },
    shape = RoundedCornerShape(22.dp),
    color = surfaceFill,
    border = BorderStroke(
      1.dp,
      Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.45f), Color.White.copy(alpha = 0.12f))),
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = accentColor.copy(alpha = 0.20f),
        modifier = Modifier.size(42.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          if (media.isPlaying) {
            MiniEqualizerBars(color = accentColor)
          } else {
            Icon(
              imageVector = Icons.Default.MusicNote,
              contentDescription = "Media",
              tint = accentColor,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
          text = media.title,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = media.artist.ifBlank { media.appName },
          style = MaterialTheme.typography.labelSmall,
          color = Color(0xFFB7C4E0),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (media.token != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { AdiNotificationListenerService.skipPrevMedia(context) },
            modifier = Modifier.size(34.dp),
          ) {
            Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(20.dp))
          }
          Surface(
            shape = CircleShape,
            color = accentColor.copy(alpha = 0.26f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.72f)),
            modifier = Modifier.size(36.dp),
          ) {
            IconButton(onClick = { AdiNotificationListenerService.toggleMediaPlayPause(context) }) {
              Icon(
                imageVector = if (media.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (media.isPlaying) "Pause" else "Play",
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          IconButton(
            onClick = { AdiNotificationListenerService.skipNextMedia(context) },
            modifier = Modifier.size(34.dp),
          ) {
            Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(20.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun MiniEqualizerBars(color: Color) {
  val transition = rememberInfiniteTransition(label = "eq")
  val b1 by transition.animateFloat(
    initialValue = 0.35f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
    label = "eq1",
  )
  val b2 by transition.animateFloat(
    initialValue = 0.9f,
    targetValue = 0.3f,
    animationSpec = infiniteRepeatable(tween(360, easing = LinearEasing), RepeatMode.Reverse),
    label = "eq2",
  )
  val b3 by transition.animateFloat(
    initialValue = 0.45f,
    targetValue = 0.95f,
    animationSpec = infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse),
    label = "eq3",
  )
  Row(
    horizontalArrangement = Arrangement.spacedBy(3.dp),
    verticalAlignment = Alignment.Bottom,
    modifier = Modifier.height(18.dp),
  ) {
    listOf(b1, b2, b3).forEach { frac ->
      Box(
        modifier = Modifier
          .width(3.5.dp)
          .height((16 * frac).dp)
          .clip(CircleShape)
          .background(color),
      )
    }
  }
}
