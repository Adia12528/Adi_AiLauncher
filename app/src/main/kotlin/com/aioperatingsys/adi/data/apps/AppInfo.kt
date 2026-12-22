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
  FINANCE("Finance"),
  GAMES("Games"),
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
    fun hasAny(keywords: List<String>) = keywords.any { lowerPkg.contains(it) || lowerLabel.contains(it) }

    return when {
      appInfo?.category == ApplicationInfo.CATEGORY_GAME ||
        hasAny(listOf("game", "chess", "pubg", "bgmi", "roblox", "minecraft", "candy", "clash", "freefire", "codm", "play.games", "gaming")) ->
        AppCategory.GAMES

      appInfo?.category == ApplicationInfo.CATEGORY_SOCIAL ||
        hasAny(listOf("whatsapp", "messaging", "messages", "contacts", "dialer", "phone", "telegram", "discord", "mail", "gmail", "outlook", "instagram", "facebook", "twitter", "x.android", "snapchat", "linkedin", "reddit", "signal", "slack", "teams", "zoom", "meet", "messenger", "threads")) ->
        AppCategory.SOCIAL

      appInfo?.category in setOf(
        ApplicationInfo.CATEGORY_VIDEO,
        ApplicationInfo.CATEGORY_AUDIO,
        ApplicationInfo.CATEGORY_IMAGE,
      ) || hasAny(listOf("youtube", "spotify", "music", "photos", "camera", "gallery", "netflix", "prime", "hotstar", "jio", "vlc", "podcast", "audio", "video", "mxplayer", "capcut", "snapseed", "lightroom", "twitch")) ->
        AppCategory.MEDIA

      hasAny(listOf("vending", "playstore")) ->
        AppCategory.TOOLS

      hasAny(listOf("pay", "bank", "upi", "wallet", "paytm", "phonepe", "gpay", "amazon", "flipkart", "myntra", "meesho", "zomato", "swiggy", "uber", "ola", "shop", "cred", "groww", "zerodha", "finance", "money")) ->
        AppCategory.FINANCE

      appInfo?.category == ApplicationInfo.CATEGORY_PRODUCTIVITY ||
        hasAny(listOf("calendar", "drive", "docs", "sheets", "slides", "notes", "keep", "notion", "chrome", "browser", "firefox", "brave", "edge", "maps", "gemini", "chatgpt", "claude", "pdf", "office", "word", "excel", "classroom", "study", "kindle", "tasks")) ->
        AppCategory.PRODUCTIVITY

      else -> AppCategory.TOOLS
    }
  }
}
