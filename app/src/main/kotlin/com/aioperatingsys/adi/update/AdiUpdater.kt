package com.aioperatingsys.adi.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
  val versionCode: Int,
  val versionName: String,
  val apkUrl: String,
  val changelog: String,
)

sealed interface UpdateCheckResult {
  data class Available(val info: AppUpdateInfo) : UpdateCheckResult
  data class UpToDate(val currentVersionName: String, val currentVersionCode: Int) : UpdateCheckResult
  data class Error(val message: String) : UpdateCheckResult
}

/**
 * Lightweight GitHub-backed auto-updater for sideloaded Adi builds.
 * Checks version.json on GitHub main (battery-friendly: throttled to every 12h
 * automatically, or anytime manually) and installs via FileProvider + Android's
 * official package installer.
 */
object AdiUpdater {

  const val VERSION_JSON_URL =
    "https://raw.githubusercontent.com/Adia12528/Adi_AiLauncher/main/version.json"
  private const val PREFS_NAME = "adi_secure_prefs"
  private const val KEY_LAST_UPDATE_CHECK = "last_update_check_ms"
  private const val AUTO_CHECK_INTERVAL_MS = 12 * 60 * 60 * 1000L // 12 hours

  fun getCurrentVersionCode(context: Context): Int {
    return runCatching {
      val info = context.packageManager.getPackageInfo(context.packageName, 0)
      info.longVersionCode.toInt()
    }.getOrDefault(1)
  }

  fun getCurrentVersionName(context: Context): String {
    return runCatching {
      context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }.getOrDefault("1.0")
  }

  fun shouldRunAutoCheck(context: Context): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val last = prefs.getLong(KEY_LAST_UPDATE_CHECK, 0L)
    return System.currentTimeMillis() - last >= AUTO_CHECK_INTERVAL_MS
  }

  fun isUpdateAvailable(currentVersionCode: Int, remoteVersionCode: Int): Boolean =
    remoteVersionCode > currentVersionCode

  suspend fun checkForUpdate(
    context: Context,
    markChecked: Boolean = true,
  ): UpdateCheckResult = withContext(Dispatchers.IO) {
    val currentCode = getCurrentVersionCode(context)
    val currentName = getCurrentVersionName(context)
    runCatching {
      val conn = (URL(VERSION_JSON_URL).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 10_000
        readTimeout = 15_000
        useCaches = false
      }
      val code = conn.responseCode
      val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
      conn.disconnect()
      if (code !in 200..299) {
        error("Update check failed (HTTP $code)")
      }
      if (markChecked) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
          .edit()
          .putLong(KEY_LAST_UPDATE_CHECK, System.currentTimeMillis())
          .apply()
      }
      val obj = JSONObject(raw)
      val info = AppUpdateInfo(
        versionCode = obj.getInt("versionCode"),
        versionName = obj.optString("versionName", "1.0"),
        apkUrl = obj.getString("apkUrl"),
        changelog = obj.optString("changelog", ""),
      )
      if (isUpdateAvailable(currentCode, info.versionCode)) {
        UpdateCheckResult.Available(info)
      } else {
        UpdateCheckResult.UpToDate(currentName, currentCode)
      }
    }.getOrElse { err ->
      UpdateCheckResult.Error(err.message ?: "Could not check for updates")
    }
  }

  suspend fun downloadApk(
    context: Context,
    apkUrl: String,
    onProgress: (Float) -> Unit = {},
  ): Result<File> = withContext(Dispatchers.IO) {
    runCatching {
      val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.cacheDir
      if (!dir.exists()) dir.mkdirs()
      val outFile = File(dir, "adi-update.apk")
      if (outFile.exists()) outFile.delete()

      val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        instanceFollowRedirects = true
        connectTimeout = 15_000
        readTimeout = 60_000
      }
      val code = conn.responseCode
      if (code !in 200..299) {
        conn.disconnect()
        error("Download failed (HTTP $code)")
      }

      val totalBytes = conn.contentLengthLong.coerceAtLeast(1L)
      var downloaded = 0L
      conn.inputStream.use { input ->
        FileOutputStream(outFile).use { output ->
          val buffer = ByteArray(16 * 1024)
          while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            output.write(buffer, 0, read)
            downloaded += read
            if (conn.contentLengthLong > 0) {
              onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
            }
          }
          output.flush()
        }
      }
      conn.disconnect()
      onProgress(1f)
      outFile
    }
  }

  fun launchInstaller(context: Context, apkFile: File): Result<Unit> = runCatching {
    require(apkFile.exists() && apkFile.length() > 50_000L) {
      "Downloaded update file is missing or incomplete. Please download again."
    }

    if (!context.packageManager.canRequestPackageInstalls()) {
      val permIntent = Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}"),
      ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      context.startActivity(permIntent)
      error("NEEDS_PERMISSION")
    }

    val apkUri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      apkFile,
    )
    val installIntent = Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(apkUri, "application/vnd.android.package-archive")
      clipData = android.content.ClipData.newRawUri("adi-update", apkUri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
    // Do NOT gate on queryIntentActivities (Android 11+ package visibility can hide the system installer)
    context.startActivity(installIntent)
  }
}
