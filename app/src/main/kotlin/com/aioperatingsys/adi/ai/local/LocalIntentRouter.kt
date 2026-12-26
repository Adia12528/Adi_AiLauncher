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
  data class SetAccentTheme(val themeName: String) : LocalRouteResult
  data class ToggleFlashlight(val enabled: Boolean) : LocalRouteResult
  data class AdjustVolume(val action: String) : LocalRouteResult
  data class Compound(val steps: List<LocalRouteResult>) : LocalRouteResult
  data object OpenAdiLockScreen : LocalRouteResult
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
      "music", "lo-fi", "lofi" ->
        return LocalRouteResult.SearchYouTube("lo-fi beats")
      "alarm" ->
        return LocalRouteResult.SetAlarm(7, 0)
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
      "lock screen", "adi lock", "always on", "aod" ->
        return LocalRouteResult.OpenAdiLockScreen
      "theme aurora", "aurora theme" ->
        return LocalRouteResult.SetAccentTheme("AURORA")
      "theme emerald", "emerald theme" ->
        return LocalRouteResult.SetAccentTheme("EMERALD")
      "theme sunset", "sunset theme" ->
        return LocalRouteResult.SetAccentTheme("SUNSET")
      "theme ocean", "ocean theme" ->
        return LocalRouteResult.SetAccentTheme("OCEAN")
      "theme mono", "mono theme" ->
        return LocalRouteResult.SetAccentTheme("MONO")
      "adi settings", "launcher settings", "open adi settings", "settings kholo" ->
        return LocalRouteResult.OpenAdiSettings
      "focus chalu karo", "focus on karo", "focus shuru karo" ->
        return LocalRouteResult.ToggleFocusMode(true)
      "focus band karo", "focus off karo" ->
        return LocalRouteResult.ToggleFocusMode(false)
      "battery bachao", "eco chalu karo", "power saver chalu karo" ->
        return LocalRouteResult.ToggleBatterySaver(true)
      "lock karo", "screen lock karo" ->
        return LocalRouteResult.OpenAdiLockScreen
    }

    // Quick math & unit conversions (offline, <1ms)
    evaluateQuickMath(trimmed)?.let { return LocalRouteResult.QuickCalc(trimmed, it) }
    evaluateUnitConversion(trimmed)?.let { return LocalRouteResult.QuickCalc(trimmed, it) }

    // Instant hardware flashlight & volume toggles
    matchFlashlight(normalized)?.let { return it }
    matchVolume(normalized)?.let { return it }

    // Try compound/chained offline commands FIRST ("focus mode and open youtube", "flashlight on then eco mode")
    if (!isCloudOnlyQuestion(normalized)) {
      val parts = splitCompound(trimmed)
      if (parts.size in 2..4) {
        val routedSteps = parts.map { routeSingle(it, apps, contacts) }
        if (routedSteps.all { it !is LocalRouteResult.EscalateToCloud && it !is LocalRouteResult.Compound }) {
          return LocalRouteResult.Compound(routedSteps)
        }
      }
    }

    return routeSingle(trimmed, apps, contacts)
  }

  private fun routeSingle(
    trimmed: String,
    apps: List<AppInfo>,
    contacts: List<ContactInfo>,
  ): LocalRouteResult {
    val normalized = trimmed.lowercase()
    if (normalized.isEmpty()) return LocalRouteResult.EscalateToCloud(trimmed)

    // Repeat single-step keyword matches for compound steps
    when (normalized) {
      "focus", "focus mode", "start focus", "start focus mode", "enable focus mode", "turn on focus" ->
        return LocalRouteResult.ToggleFocusMode(true)
      "stop focus", "stop focus mode", "disable focus mode", "end focus", "turn off focus" ->
        return LocalRouteResult.ToggleFocusMode(false)
      "eco", "eco mode", "battery saver", "power saver", "low power", "ultra low power", "enable battery saver" ->
        return LocalRouteResult.ToggleBatterySaver(true)
      "disable battery saver", "normal power", "stop battery saver", "eco off" ->
        return LocalRouteResult.ToggleBatterySaver(false)
      "good night", "sleep mode", "bedtime" ->
        return LocalRouteResult.RunRoutine("good_night")
      "work mode", "study mode", "deep work" ->
        return LocalRouteResult.RunRoutine("work_mode")
      "normal mode", "morning", "good morning" ->
        return LocalRouteResult.RunRoutine("normal_mode")
      "lock screen", "adi lock", "always on", "aod", "lock" ->
        return LocalRouteResult.OpenAdiLockScreen
      "adi settings", "launcher settings", "open adi settings" ->
        return LocalRouteResult.OpenAdiSettings
      "theme aurora", "aurora theme" -> return LocalRouteResult.SetAccentTheme("AURORA")
      "theme emerald", "emerald theme" -> return LocalRouteResult.SetAccentTheme("EMERALD")
      "theme sunset", "sunset theme" -> return LocalRouteResult.SetAccentTheme("SUNSET")
      "theme ocean", "ocean theme" -> return LocalRouteResult.SetAccentTheme("OCEAN")
      "theme mono", "mono theme" -> return LocalRouteResult.SetAccentTheme("MONO")
    }

    evaluateQuickMath(trimmed)?.let { return LocalRouteResult.QuickCalc(trimmed, it) }
    evaluateUnitConversion(trimmed)?.let { return LocalRouteResult.QuickCalc(trimmed, it) }
    matchFlashlight(normalized)?.let { return it }
    matchVolume(normalized)?.let { return it }

    // Multi-step / cloud-only indicators escalate to Gemini planner
    if (isCloudOnlyQuestion(normalized) || normalized.contains(" and ") || normalized.contains(" then ") || normalized.contains(",")) {
      return LocalRouteResult.EscalateToCloud(trimmed)
    }

    // Quick system settings / direct intents
    val quickSystemIntent = matchSystemIntent(normalized.replace("wi-fi", "wifi"))
    if (quickSystemIntent != null) {
      return quickSystemIntent
    }

    // Single-step alarm: e.g. "set 7 am alarm", "set alarm for 7:30 pm"
    matchSimpleAlarm(normalized)?.let { return it }

    // Single-step YouTube search: e.g. "youtube lo-fi beats", "search youtube for ..."
    if (normalized.startsWith("youtube ") && !normalized.endsWith(" kholo") && !normalized.endsWith(" chalu karo")) {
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

    // Direct "open <app>" or Hinglish "<app> kholo" / exact/strong/fuzzy single-app name match
    val appQuery = normalized
      .removePrefix("open ")
      .removePrefix("launch ")
      .removePrefix("start ")
      .removeSuffix(" kholo")
      .removeSuffix(" chalu karo")
      .trim()

    val exact = apps.firstOrNull { it.label.equals(appQuery, ignoreCase = true) }
    if (exact != null) return LocalRouteResult.LaunchApp(exact)

    if (
      normalized.startsWith("open ") ||
      normalized.startsWith("launch ") ||
      normalized.startsWith("start ") ||
      normalized.endsWith(" kholo") ||
      normalized.endsWith(" chalu karo")
    ) {
      val best = matchSuggestions(appQuery, apps, limit = 1).firstOrNull()
      if (best != null) return LocalRouteResult.LaunchApp(best)
    }

    return LocalRouteResult.EscalateToCloud(trimmed)
  }

  private fun isCloudOnlyQuestion(normalized: String): Boolean {
    val markers = listOf(" summarize ", " message ", " send ", " after ", " explain ", " why ", " how ", " write ", " tell me ")
    return markers.any { normalized.contains(it) } || normalized.startsWith("summarize ") || normalized.startsWith("message ") || normalized.startsWith("send ")
  }

  private fun splitCompound(input: String): List<String> =
    input.split(COMPOUND_SPLIT_REGEX)
      .map { it.trim() }
      .filter { it.isNotEmpty() }

  private fun matchFlashlight(normalized: String): LocalRouteResult.ToggleFlashlight? = when (normalized) {
    "flashlight on", "torch on", "turn on flashlight", "turn on torch", "light on", "turn on light", "enable flashlight",
    "torch chalu karo", "torch on karo", "flashlight chalu karo", "light chalu karo" ->
      LocalRouteResult.ToggleFlashlight(true)
    "flashlight off", "torch off", "turn off flashlight", "turn off torch", "light off", "turn off light", "disable flashlight",
    "torch band karo", "torch off karo", "flashlight band karo", "light band karo" ->
      LocalRouteResult.ToggleFlashlight(false)
    else -> null
  }

  private fun matchVolume(normalized: String): LocalRouteResult.AdjustVolume? = when (normalized) {
    "volume up", "louder", "increase volume", "turn up volume" ->
      LocalRouteResult.AdjustVolume("up")
    "volume down", "quieter", "decrease volume", "turn down volume", "lower volume" ->
      LocalRouteResult.AdjustVolume("down")
    "mute", "mute volume", "silence", "silent volume" ->
      LocalRouteResult.AdjustVolume("mute")
    "max volume", "full volume" ->
      LocalRouteResult.AdjustVolume("max")
    else -> null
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

  fun evaluateUnitConversion(input: String): String? {
    val match = UNIT_REGEX.matchEntire(input.trim()) ?: return null
    val value = match.groupValues[1].toDoubleOrNull() ?: return null
    val from = match.groupValues[2].lowercase()
    val to = match.groupValues[3].lowercase()
    val converted = when (from to to) {
      "km" to "mi", "km" to "miles", "km" to "mile" -> value * 0.621371 to "mi"
      "mi" to "km", "miles" to "km", "mile" to "km" -> value * 1.60934 to "km"
      "m" to "ft", "m" to "feet" -> value * 3.28084 to "ft"
      "ft" to "cm", "feet" to "cm" -> value * 30.48 to "cm"
      "cm" to "in", "cm" to "inches" -> value / 2.54 to "in"
      "in" to "cm", "inches" to "cm" -> value * 2.54 to "cm"
      "kg" to "lb", "kg" to "lbs" -> value * 2.20462 to "lb"
      "lb" to "kg", "lbs" to "kg" -> value * 0.453592 to "kg"
      "c" to "f" -> ((value * 9.0 / 5.0) + 32.0) to "°F"
      "f" to "c" -> ((value - 32.0) * 5.0 / 9.0) to "°C"
      "h" to "min", "hr" to "min", "hrs" to "min", "hour" to "min", "hours" to "min" -> value * 60.0 to "min"
      "min" to "sec", "mins" to "sec" -> value * 60.0 to "sec"
      else -> return null
    }
    return "${formatNumber(converted.first)} ${converted.second}"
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
    // Fuzzy typo matching (Levenshtein distance <= 2 for queries >= 4 chars)
    if (query.length >= 4 && target.length >= 4) {
      val wordDist = target.split(" ")
        .minOfOrNull { levenshtein(query, it) } ?: Int.MAX_VALUE
      val dist = minOf(levenshtein(query, target), wordDist)
      if (dist == 1) return 52
      if (dist == 2 && query.length >= 5) return 32
    }
    return 0
  }

  private fun levenshtein(a: String, b: String): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length
    var prev = IntArray(b.length + 1) { it }
    var curr = IntArray(b.length + 1)
    for (i in a.indices) {
      curr[0] = i + 1
      for (j in b.indices) {
        val cost = if (a[i] == b[j]) 0 else 1
        curr[j + 1] = minOf(curr[j] + 1, prev[j + 1] + 1, prev[j] + cost)
      }
      val tmp = prev
      prev = curr
      curr = tmp
    }
    return prev[b.length]
  }

  companion object {
    private val COMPOUND_SPLIT_REGEX = Regex("""\s+(?:and\s+then|then|and|&)\s+|,\s+""", RegexOption.IGNORE_CASE)
    private val ALARM_REGEX = Regex("""\b(\d{1,2})(?::(\d{2}))?\s*(am|pm)?\b""")
    private val SIMPLE_CALC_REGEX = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*([+\-*xX×/÷])\s*(-?\d+(?:\.\d+)?)\s*$""")
    private val PERCENT_REGEX = Regex("""^\s*(\d+(?:\.\d+)?)\s*%\s*of\s*(-?\d+(?:\.\d+)?)\s*$""", RegexOption.IGNORE_CASE)
    private val UNIT_REGEX = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*(km|mi|miles?|m|ft|feet|cm|in|inches|kg|lbs?|c|f|hrs?|hours?|h|mins?)\s+(?:to|in)\s+(km|mi|miles?|m|ft|feet|cm|in|inches|kg|lbs?|c|f|min|sec)\s*$""", RegexOption.IGNORE_CASE)
  }
}
