package com.aioperatingsys.adi.data.memory

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class AdiMemoryEntry(
  val key: String,
  val value: String,
  val category: String = "shortcut", // "contact" | "routine" | "shortcut"
)

/**
 * User-controlled, 100% on-device memory for favorite contacts, custom aliases,
 * and personal routines. Never uploaded automatically to cloud services.
 * Users can view, add, update, or delete every entry.
 */
class AdiMemoryStore(private val prefs: SharedPreferences) {

  fun loadAll(): List<AdiMemoryEntry> {
    val raw = prefs.getString(KEY_MEMORY, null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          val k = obj.optString("key", "").trim()
          val v = obj.optString("value", "").trim()
          val c = obj.optString("category", "shortcut").trim()
          if (k.isNotEmpty() && v.isNotEmpty()) {
            add(AdiMemoryEntry(key = k, value = v, category = c))
          }
        }
      }
    }.getOrDefault(emptyList())
  }

  fun put(key: String, value: String, category: String = "shortcut") {
    val cleanKey = key.trim().lowercase().take(40)
    val cleanValue = value.trim().take(200)
    if (cleanKey.isEmpty() || cleanValue.isEmpty()) return
    val current = loadAll().filterNot { it.key.equals(cleanKey, ignoreCase = true) }.toMutableList()
    current.add(AdiMemoryEntry(key = cleanKey, value = cleanValue, category = category))
    saveAll(current)
  }

  fun get(key: String): AdiMemoryEntry? {
    val clean = key.trim().lowercase()
    return loadAll().firstOrNull { it.key.equals(clean, ignoreCase = true) }
  }

  fun delete(key: String): Boolean {
    val current = loadAll()
    val filtered = current.filterNot { it.key.equals(key.trim(), ignoreCase = true) }
    if (filtered.size == current.size) return false
    saveAll(filtered)
    return true
  }

  fun clearAll() {
    prefs.edit().remove(KEY_MEMORY).apply()
  }

  private fun saveAll(entries: List<AdiMemoryEntry>) {
    val arr = JSONArray()
    entries.forEach { entry ->
      arr.put(
        JSONObject()
          .put("key", entry.key)
          .put("value", entry.value)
          .put("category", entry.category),
      )
    }
    prefs.edit().putString(KEY_MEMORY, arr.toString()).apply()
  }

  companion object {
    private const val KEY_MEMORY = "adi_user_memory_json"
  }
}
