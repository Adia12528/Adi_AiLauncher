package com.aioperatingsys.adi.ai.local

import android.provider.AlarmClock
import android.provider.Settings
import com.aioperatingsys.adi.data.apps.AppInfo
import com.aioperatingsys.adi.data.contacts.ContactInfo

sealed interface LocalRouteResult {
  data class LaunchApp(val app: AppInfo) : LocalRouteResult
  data class SystemIntent(val title: String, val action: String) : LocalRouteResult
  data class SetAlarm(val hour: Int, val minute: Int) : LocalRouteResult
  data class SearchYouTube(val query: String) : LocalRouteResult
  data class NavigateMaps(val destination: String) : LocalRouteResult
  data class WebSearch(val query: String) : LocalRouteResult
  data class DialContact(val contact: ContactInfo) : LocalRouteResult
  data class SaveNote(val text: String) : LocalRouteResult
  data class QuickCalc(val expression: String, val result: String) : LocalRouteResult
  data class ToggleFocusMode(val enabled: Boolean) : LocalRouteResult
  data class ToggleBatterySaver(val enabled: Boolean) : LocalRouteResult
  data class RunRoutine(val name: String) : LocalRouteResult
  data object OpenAdiSettings : LocalRouteResult
  data class EscalateToCloud(val prompt: String) : LocalRouteResult
}

/**
 * Fast (<10ms) deterministic local intent and fuzzy app matcher.
 * Handles direct app launches, common system intents, alarms, YouTube/web search,
 * and Maps navigation offline, escalating multi-step or ambiguous prompts to Gemini.
 */
class LocalIntentRouter {

  fun matchSuggestions(query: String, apps: List<AppInfo>, limit: Int = 5): List<AppInfo> {
    val cleaned = query.trim().lowercase()
      .removePrefix("open ")
      .removePrefix("launch ")
      .removePrefix("start ")
      .trim()
    if (cleaned.isEmpty()) return emptyList()

    return apps
      .mapNotNull { app ->
        val score = scoreMatch(cleaned, app.label.lowercase())
        if (score > 0) app to score else null
      }
      .sortedByDescending { it.second }
      .take(limit)
      .map { it.first }
  }

  fun matchContacts(query: String, contacts: List<ContactInfo>, limit: Int = 3): List<ContactInfo> {
    val cleaned = query.trim().lowercase()
      .removePrefix("call ")
      .removePrefix("dial ")
      .trim()
    if (cleaned.length < 2) return emptyList()

    return contacts
      .mapNotNull { contact ->
        val score = scoreMatch(cleaned, contact.name.lowercase())
        if (score > 0) contact to score else null
      }
      .sortedByDescending { it.second }
      .take(limit)
      .map { it.first }
  }

  fun route(
    prompt: String,
    apps: List<AppInfo>,
    contacts: List<ContactInfo> = emptyList(),
  ): LocalRouteResult {
    val trimmed = prompt.trim()
    val normalized = trimmed.lowercase()
    if (normalized.isEmpty()) return LocalRouteResult.EscalateToCloud(prompt)

    // Local quick notes (zero-latency, zero-battery)
    if (normalized.startsWith("note ") || normalized.startsWith("note: ") || normalized.startsWith("remember ")) {
      val noteText = trimmed
        .removePrefix("note:").removePrefix("Note:")
        .removePrefix("note ").removePrefix("Note ")
        .removePrefix("remember ").removePrefix("Remember ")
        .trim()
      if (noteText.isNotEmpty()) return LocalRouteResult.SaveNote(noteText)
    }

    // Unique local mode switches
    when (normalized) {
      "focus", "focus mode", "start focus", "start focus mode", "enable focus mode" ->
        return LocalRouteResult.ToggleFocusMode(true)
      "stop focus", "stop focus mode", "disable focus mode", "end focus" ->
        return LocalRouteResult.ToggleFocusMode(false)
      "battery saver", "power saver", "low power", "ultra low power", "enable battery saver" ->
        return LocalRouteResult.ToggleBatterySaver(true)
      "disable battery saver", "normal power", "stop battery saver" ->
        return LocalRouteResult.ToggleBatterySaver(false)
      "good night", "sleep mode", "bedtime" ->
        return LocalRouteResult.RunRoutine("good_night")
      "work mode", "study mode", "deep work" ->
        return LocalRouteResult.RunRoutine("work_mode")
      "normal mode", "morning", "good morning" ->
        return LocalRouteResult.RunRoutine("normal_mode")
      "adi settings", "launcher settings", "open adi settings" ->
        return LocalRouteResult.OpenAdiSettings
    }

    // Quick math evaluation (offline, <1ms)
    evaluateQuickMath(trimmed)?.let { return LocalRouteResult.QuickCalc(trimmed, it) }

    // Multi-step indicators always escalate to Gemini planner
    val multiStepMarkers = listOf(" and ", " then ", ",", " after ", " summarize ", " message ", " send ")
    if (multiStepMarkers.any { normalized.contains(it) }) {
      return LocalRouteResult.EscalateToCloud(prompt)
    }

    // Quick system settings / direct intents
    val quickSystemIntent = matchSystemIntent(normalized.replace("wi-fi", "wifi"))
    if (quickSystemIntent != null) {
      return quickSystemIntent
    }

    // Single-step alarm: e.g. "set 7 am alarm", "set alarm for 7:30 pm"
    matchSimpleAlarm(normalized)?.let { return it }

    // Single-step YouTube search: e.g. "youtube lo-fi beats", "search youtube for ..."
    if (normalized.startsWith("youtube ")) {
      val q = trimmed.substring(8).trim()
      if (q.isNotEmpty()) return LocalRouteResult.SearchYouTube(q)
    }
    if (normalized.startsWith("search youtube for ")) {
      val q = trimmed.substring(19).trim()
      if (q.isNotEmpty()) return LocalRouteResult.SearchYouTube(q)
    }

    // Single-step Maps navigation: e.g. "navigate to coffee shop", "maps airport"
    if (normalized.startsWith("navigate to ")) {
      val dest = trimmed.substring(12).trim()
      if (dest.isNotEmpty()) return LocalRouteResult.NavigateMaps(dest)
    }

    // Single-step Web search: e.g. "search weather today", "google kotlin"
    if (normalized.startsWith("search ")) {
      val q = trimmed.substring(7).trim()
      if (q.isNotEmpty()) return LocalRouteResult.WebSearch(q)
    }
    if (normalized.startsWith("google ")) {
      val q = trimmed.substring(7).trim()
      if (q.isNotEmpty()) return LocalRouteResult.WebSearch(q)
    }

    // Single-step Call contact: e.g. "call rahul", "dial mom"
    if (normalized.startsWith("call ") || normalized.startsWith("dial ")) {
      val contactQuery = normalized.removePrefix("call ").removePrefix("dial ").trim()
      val match = matchContacts(contactQuery, contacts, limit = 1).firstOrNull()
      if (match != null) return LocalRouteResult.DialContact(match)
    }

    // Direct "open <app>" or exact/strong single-app name match
    val appQuery = normalized
      .removePrefix("open ")
      .removePrefix("launch ")
      .removePrefix("start ")
      .trim()

    val exact = apps.firstOrNull { it.label.equals(appQuery, ignoreCase = true) }
    if (exact != null) return LocalRouteResult.LaunchApp(exact)

    if (normalized.startsWith("open ") || normalized.startsWith("launch ") || normalized.startsWith("start ")) {
      val best = matchSuggestions(appQuery, apps, limit = 1).firstOrNull()
      if (best != null) return LocalRouteResult.LaunchApp(best)
    }

    return LocalRouteResult.EscalateToCloud(prompt)
  }

  private fun matchSimpleAlarm(normalized: String): LocalRouteResult.SetAlarm? {
    if (!normalized.contains("alarm")) return null
    val match = ALARM_REGEX.find(normalized) ?: return null
    var hour = match.groupValues[1].toIntOrNull() ?: return null
    val minute = match.groupValues[2].toIntOrNull() ?: 0
    val meridiem = match.groupValues[3].lowercase()
    if (hour !in 0..23 || minute !in 0..59) return null
    if (meridiem == "pm" && hour in 1..11) hour += 12
    if (meridiem == "am" && hour == 12) hour = 0
    return LocalRouteResult.SetAlarm(hour, minute)
  }

  private fun matchSystemIntent(normalized: String): LocalRouteResult.SystemIntent? {
    val (title, action) = when {
      normalized in setOf("wifi", "open wifi", "wifi settings") ->
        "Wi-Fi Settings" to Settings.ACTION_WIFI_SETTINGS
      normalized in setOf("bluetooth", "open bluetooth", "bluetooth settings") ->
        "Bluetooth Settings" to Settings.ACTION_BLUETOOTH_SETTINGS
      normalized in setOf("settings", "open settings", "device settings") ->
        "Settings" to Settings.ACTION_SETTINGS
      normalized in setOf("dnd", "do not disturb", "open dnd") ->
        "Do Not Disturb Settings" to Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
      normalized in setOf("alarms", "open alarms", "show alarms") ->
        "Alarms" to AlarmClock.ACTION_SHOW_ALARMS
      else -> return null
    }
    return LocalRouteResult.SystemIntent(title, action)
  }

  fun evaluateQuickMath(input: String): String? {
    val trimmed = input.trim()
    val percentMatch = PERCENT_REGEX.matchEntire(trimmed)
    if (percentMatch != null) {
      val pct = percentMatch.groupValues[1].toDoubleOrNull() ?: return null
      val base = percentMatch.groupValues[2].toDoubleOrNull() ?: return null
      return formatNumber((pct / 100.0) * base)
    }
    val calcMatch = SIMPLE_CALC_REGEX.matchEntire(trimmed) ?: return null
    val a = calcMatch.groupValues[1].toDoubleOrNull() ?: return null
    val op = calcMatch.groupValues[2]
    val b = calcMatch.groupValues[3].toDoubleOrNull() ?: return null
    val result = when (op) {
      "+" -> a + b
      "-" -> a - b
      "*", "x", "X", "×" -> a * b
      "/", "÷" -> if (b == 0.0) return null else a / b
      else -> return null
    }
    return formatNumber(result)
  }

  private fun formatNumber(value: Double): String {
    val rounded = if (value % 1.0 == 0.0) value.toLong().toString() else "%.4f".format(java.util.Locale.US, value).trimEnd('0').trimEnd('.')
    return rounded
  }

  private fun scoreMatch(query: String, target: String): Int {
    if (target == query) return 100
    if (target.startsWith(query)) return 80
    if (target.split(" ").any { it.startsWith(query) }) return 60
    if (target.contains(query)) return 40
    return 0
  }

  companion object {
    private val ALARM_REGEX = Regex("""\b(\d{1,2})(?::(\d{2}))?\s*(am|pm)?\b""")
    private val SIMPLE_CALC_REGEX = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*([+\-*xX×/÷])\s*(-?\d+(?:\.\d+)?)\s*$""")
    private val PERCENT_REGEX = Regex("""^\s*(\d+(?:\.\d+)?)\s*%\s*of\s*(-?\d+(?:\.\d+)?)\s*$""", RegexOption.IGNORE_CASE)
  }
}
