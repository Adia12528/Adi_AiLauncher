package com.aioperatingsys.adi.data.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class AppCategory(val title: String) {
  ALL("All"),
  SOCIAL("Social"),
  MEDIA("Media"),
  PRODUCTIVITY("Work"),
  TOOLS("Tools"),
}

data class AppInfo(
  val label: String,
  val packageName: String,
  val iconBitmap: ImageBitmap? = null,
  val category: AppCategory = AppCategory.TOOLS,
  val activityName: String? = null,
)

class AppRepository(private val context: Context) {

  suspend fun loadInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_LAUNCHER)
    }
    val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
    } else {
      @Suppress("DEPRECATION")
      pm.queryIntentActivities(launcherIntent, 0)
    }
    val selfPackage = context.packageName

    resolveInfos
      .asSequence()
      .mapNotNull { info ->
        val actInfo = info.activityInfo ?: return@mapNotNull null
        val pkg = actInfo.packageName ?: return@mapNotNull null
        val cls = actInfo.name
        // Hide the launcher root itself, but KEEP Adi Settings visible inside All Apps!
        if (pkg == selfPackage && !cls.endsWith("AdiSettingsActivity")) return@mapNotNull null
        val label = info.loadLabel(pm).toString().trim()
        if (label.isEmpty()) return@mapNotNull null
        val iconBitmap = runCatching {
          info.loadIcon(pm).toBitmap(width = 128, height = 128).asImageBitmap()
        }.getOrNull()
        val appInfo = actInfo.applicationInfo
        AppInfo(
          label = label,
          packageName = pkg,
          iconBitmap = iconBitmap,
          category = if (pkg == selfPackage) AppCategory.TOOLS else classifyApp(pkg, label, appInfo),
          activityName = if (pkg == selfPackage) cls else null,
        )
      }
      .distinctBy { if (it.activityName != null) "${it.packageName}/${it.activityName}" else it.packageName }
      .sortedBy { it.label.lowercase() }
      .toList()
  }

  fun launchApp(packageName: String, activityName: String? = null): Boolean {
    val intent = if (!activityName.isNullOrBlank()) {
      Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
        setClassName(packageName, activityName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    } else {
      context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    } ?: return false
    return runCatching {
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }

  private fun classifyApp(
    pkg: String,
    label: String,
    appInfo: ApplicationInfo?,
  ): AppCategory {
    val lowerPkg = pkg.lowercase()
    val lowerLabel = label.lowercase()
    return when {
      appInfo?.category == ApplicationInfo.CATEGORY_SOCIAL ||
        listOf("whatsapp", "messaging", "messages", "contacts", "dialer", "phone", "telegram", "discord", "mail", "gmail")
          .any { lowerPkg.contains(it) || lowerLabel.contains(it) } -> AppCategory.SOCIAL

      appInfo?.category in setOf(
        ApplicationInfo.CATEGORY_VIDEO,
        ApplicationInfo.CATEGORY_AUDIO,
        ApplicationInfo.CATEGORY_IMAGE,
        ApplicationInfo.CATEGORY_GAME,
      ) || listOf("youtube", "spotify", "music", "photos", "camera", "gallery", "netflix")
        .any { lowerPkg.contains(it) || lowerLabel.contains(it) } -> AppCategory.MEDIA

      appInfo?.category == ApplicationInfo.CATEGORY_PRODUCTIVITY ||
        listOf("calendar", "drive", "docs", "notes", "chrome", "browser", "maps", "gemini")
          .any { lowerPkg.contains(it) || lowerLabel.contains(it) } -> AppCategory.PRODUCTIVITY

      else -> AppCategory.TOOLS
    }
  }
}
