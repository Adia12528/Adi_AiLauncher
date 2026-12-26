package com.aioperatingsys.adi.agent.intent

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import com.aioperatingsys.adi.data.apps.AppInfo
import com.aioperatingsys.adi.data.apps.AppRepository
import kotlin.math.roundToInt

sealed interface ActionExecutionResult {
  data class Success(val message: String) : ActionExecutionResult
  data class NeedsPermission(val message: String, val settingsIntent: Intent) : ActionExecutionResult
  data class Failure(val message: String) : ActionExecutionResult
}

/**
 * Executes direct Android Intents, system settings, and deep-link handoffs
 * for fast, reliable single- and multi-step orchestration.
 */
class IntentExecutor(
  private val context: Context,
  private val appRepository: AppRepository,
) {

  fun openApp(queryOrPackage: String, installedApps: List<AppInfo>): ActionExecutionResult {
    val byPkg = installedApps.firstOrNull { it.packageName.equals(queryOrPackage, ignoreCase = true) }
    val byLabel = installedApps.firstOrNull { it.label.equals(queryOrPackage, ignoreCase = true) }
      ?: installedApps.firstOrNull { it.label.contains(queryOrPackage, ignoreCase = true) }
    val target = byPkg ?: byLabel
      ?: return ActionExecutionResult.Failure("App not found: $queryOrPackage")

    return if (appRepository.launchApp(target.packageName)) {
      ActionExecutionResult.Success("Opened ${target.label}")
    } else {
      ActionExecutionResult.Failure("Failed to launch ${target.label}")
    }
  }

  fun setAlarm(hour: Int, minute: Int, message: String? = null): ActionExecutionResult {
    val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
      putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
      putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
      if (!message.isNullOrBlank()) {
        putExtra(AlarmClock.EXTRA_MESSAGE, message)
      }
      putExtra(AlarmClock.EXTRA_SKIP_UI, true)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return startIntent(intent, "Set alarm for %02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
  }

  fun setTimer(seconds: Int, message: String? = null): ActionExecutionResult {
    val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
      putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(1))
      if (!message.isNullOrBlank()) {
        putExtra(AlarmClock.EXTRA_MESSAGE, message)
      }
      putExtra(AlarmClock.EXTRA_SKIP_UI, true)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return startIntent(intent, "Started ${seconds}s timer")
  }

  fun setDnd(enabled: Boolean): ActionExecutionResult {
    val nm = context.getSystemService(NotificationManager::class.java)
    if (!nm.isNotificationPolicyAccessGranted) {
      val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      return ActionExecutionResult.NeedsPermission(
        message = "Grant Do Not Disturb access to toggle DND automatically.",
        settingsIntent = intent,
      )
    }
    val filter = if (enabled) {
      NotificationManager.INTERRUPTION_FILTER_PRIORITY
    } else {
      NotificationManager.INTERRUPTION_FILTER_ALL
    }
    nm.setInterruptionFilter(filter)
    return ActionExecutionResult.Success(if (enabled) "Turned on Do Not Disturb" else "Turned off Do Not Disturb")
  }

  fun setBrightness(percent: Int): ActionExecutionResult {
    if (!Settings.System.canWrite(context)) {
      val intent = Intent(
        Settings.ACTION_MANAGE_WRITE_SETTINGS,
        Uri.parse("package:${context.packageName}"),
      ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      return ActionExecutionResult.NeedsPermission(
        message = "Grant Modify System Settings to adjust brightness.",
        settingsIntent = intent,
      )
    }
    val clamped = percent.coerceIn(5, 100)
    val value = ((clamped / 100f) * 255f).roundToInt().coerceIn(1, 255)
    Settings.System.putInt(
      context.contentResolver,
      Settings.System.SCREEN_BRIGHTNESS_MODE,
      Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
    )
    Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
    return ActionExecutionResult.Success("Set brightness to $clamped%")
  }

  fun searchYouTube(query: String): ActionExecutionResult {
    val uri = Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return startIntent(intent, "Searched YouTube for \"$query\"")
  }

  fun navigateMaps(destination: String): ActionExecutionResult {
    val uri = Uri.parse("geo:0,0?q=${Uri.encode(destination)}")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
      setPackage("com.google.android.apps.maps")
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val result = startIntent(intent, "Opened Maps for \"$destination\"")
    if (result is ActionExecutionResult.Success) return result
    val fallback = Intent(Intent.ACTION_VIEW, uri).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    return startIntent(fallback, "Opened Maps for \"$destination\"")
  }

  fun createCalendarEvent(
    title: String,
    description: String? = null,
    startTimeMillis: Long? = null,
  ): ActionExecutionResult {
    val intent = Intent(Intent.ACTION_INSERT).apply {
      data = CalendarContract.Events.CONTENT_URI
      putExtra(CalendarContract.Events.TITLE, title)
      if (!description.isNullOrBlank()) {
        putExtra(CalendarContract.Events.DESCRIPTION, description)
      }
      if (startTimeMillis != null && startTimeMillis > 0L) {
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startTimeMillis)
      }
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return startIntent(intent, "Opened Calendar to add \"$title\"")
  }

  fun openWhatsAppMessage(recipientNameOrNumber: String, message: String): ActionExecutionResult {
    val digitsOnly = recipientNameOrNumber.filter { it.isDigit() || it == '+' }
    val intent = if (digitsOnly.length >= 7) {
      val clean = digitsOnly.removePrefix("+")
      val uri = Uri.parse("https://wa.me/$clean?text=${Uri.encode(message)}")
      Intent(Intent.ACTION_VIEW, uri).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    } else {
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        `package` = "com.whatsapp"
        putExtra(Intent.EXTRA_TEXT, message)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    }
    return startIntent(intent, "Opened WhatsApp draft for $recipientNameOrNumber (not sent yet)")
  }

  fun openSystemSettings(setting: String): ActionExecutionResult {
    val action = when (setting.lowercase().trim()) {
      "wifi", "wi-fi" -> Settings.ACTION_WIFI_SETTINGS
      "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
      "display" -> Settings.ACTION_DISPLAY_SETTINGS
      "sound" -> Settings.ACTION_SOUND_SETTINGS
      "battery" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
      else -> Settings.ACTION_SETTINGS
    }
    val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    return startIntent(intent, "Opened $setting settings")
  }

  fun searchWeb(query: String): ActionExecutionResult {
    val uri = Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return startIntent(intent, "Searched web for \"$query\"")
  }

  fun dialNumber(phoneNumber: String): ActionExecutionResult {
    val clean = phoneNumber.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
    if (clean.isEmpty()) return ActionExecutionResult.Failure("No valid phone number")
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return startIntent(intent, "Opened dialer for $clean (call not placed yet)")
  }

  fun launchIntent(intent: Intent): Boolean {
    return runCatching {
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }

  private fun startIntent(intent: Intent, successMessage: String): ActionExecutionResult {
    return runCatching {
      context.startActivity(intent)
      ActionExecutionResult.Success(successMessage)
    }.getOrElse { error ->
      ActionExecutionResult.Failure(error.localizedMessage ?: "Unable to launch action")
    }
  }
}
