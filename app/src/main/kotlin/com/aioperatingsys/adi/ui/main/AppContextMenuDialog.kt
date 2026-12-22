package com.aioperatingsys.adi.ui.main

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aioperatingsys.adi.data.apps.AppInfo

/**
 * Premium frosted-glass context window displayed when pressing and holding an app icon.
 */
@Composable
fun AppContextMenuDialog(
  app: AppInfo,
  isPinned: Boolean,
  iconShape: Shape,
  monochromeFilter: ColorFilter?,
  accentColor: Color = Color(0xFF5EEAD4),
  onOpen: () -> Unit,
  onTogglePin: () -> Unit,
  onRename: () -> Unit,
  onAppInfo: () -> Unit,
  onHide: () -> Unit,
  onUninstall: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp),
      shape = RoundedCornerShape(28.dp),
      color = Color(0xF00B1222),
      border = BorderStroke(
        width = 1.dp,
        brush = Brush.verticalGradient(
          listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f)),
        ),
      ),
      shadowElevation = 18.dp,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Header: App Icon + Name + Category Badge + Close
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (app.iconBitmap != null) {
            Image(
              bitmap = app.iconBitmap,
              contentDescription = app.label,
              colorFilter = monochromeFilter,
              modifier = Modifier
                .size(54.dp)
                .clip(iconShape),
            )
          } else {
            Box(
              modifier = Modifier
                .size(54.dp)
                .clip(iconShape)
                .background(accentColor.copy(alpha = 0.22f)),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = app.label.take(1).uppercase(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
              )
            }
          }

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Text(
              text = app.label,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.16f),
                border = BorderStroke(0.5.dp, accentColor.copy(alpha = 0.45f)),
              ) {
                Text(
                  text = app.category.title,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = accentColor,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
              if (isPinned) {
                Text(
                  text = "• Pinned",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFFB7C4E0),
                )
              }
            }
            Text(
              text = app.packageName,
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFF7B8AA8),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.08f)),
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close",
              tint = Color(0xFFD6E0F5),
              modifier = Modifier.size(18.dp),
            )
          }
        }

        // Primary 4-up Quick Actions Grid
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          QuickAppTile(
            icon = Icons.AutoMirrored.Filled.OpenInNew,
            label = "Open",
            accent = accentColor,
            highlighted = false,
            onClick = onOpen,
            modifier = Modifier.weight(1f),
          )
          QuickAppTile(
            icon = Icons.Default.PushPin,
            label = if (isPinned) "Unpin" else "Pin",
            accent = accentColor,
            highlighted = isPinned,
            onClick = onTogglePin,
            modifier = Modifier.weight(1f),
          )
          QuickAppTile(
            icon = Icons.Default.Edit,
            label = "Rename",
            accent = accentColor,
            highlighted = false,
            onClick = onRename,
            modifier = Modifier.weight(1f),
          )
          QuickAppTile(
            icon = Icons.Default.Info,
            label = "Info",
            accent = accentColor,
            highlighted = false,
            onClick = onAppInfo,
            modifier = Modifier.weight(1f),
          )
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

        // Secondary Actions List
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          ContextActionRow(
            icon = Icons.Default.Store,
            label = "View in Play Store",
            tint = Color(0xFFD6E0F5),
            onClick = {
              runCatching {
                context.startActivity(
                  Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${app.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
              }.onFailure {
                runCatching {
                  context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${app.packageName}"))
                      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                  )
                }
              }
              onDismiss()
            },
          )
          ContextActionRow(
            icon = Icons.Default.Share,
            label = "Share App Link",
            tint = Color(0xFFD6E0F5),
            onClick = {
              val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                  Intent.EXTRA_TEXT,
                  "${app.label}: https://play.google.com/store/apps/details?id=${app.packageName}",
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              }
              runCatching {
                context.startActivity(
                  Intent.createChooser(shareIntent, "Share ${app.label}")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
              }
              onDismiss()
            },
          )
          ContextActionRow(
            icon = Icons.Default.VisibilityOff,
            label = "Hide from Drawer",
            tint = Color(0xFFD6E0F5),
            onClick = onHide,
          )
          ContextActionRow(
            icon = Icons.Default.DeleteOutline,
            label = "Uninstall",
            tint = Color(0xFFFB7185),
            onClick = onUninstall,
          )
        }
      }
    }
  }
}

@Composable
private fun QuickAppTile(
  icon: ImageVector,
  label: String,
  accent: Color,
  highlighted: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = if (highlighted) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f),
    border = BorderStroke(
      1.dp,
      if (highlighted) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f),
    ),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 11.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (highlighted) accent else Color.White,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
        color = if (highlighted) accent else Color(0xFFE2E8F0),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ContextActionRow(
  icon: ImageVector,
  label: String,
  tint: Color,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 11.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = tint,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
      color = tint,
    )
  }
}
