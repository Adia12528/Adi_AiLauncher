package com.aioperatingsys.adi.data.memory

import android.content.SharedPreferences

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
    if (raw.isBlank()) return emptyList()
    return raw.lineSequence()
      .mapNotNull { line ->
        val parts = line.split(FIELD_SEP, limit = 3)
        if (parts.size < 3) return@mapNotNull null
        val k = unescape(parts[0]).trim()
        val c = unescape(parts[1]).trim().ifEmpty { "shortcut" }
        val v = unescape(parts[2]).trim()
        if (k.isNotEmpty() && v.isNotEmpty()) AdiMemoryEntry(k, v, c) else null
      }
      .toList()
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
    val encoded = entries.joinToString("\n") { e ->
      listOf(escape(e.key), escape(e.category), escape(e.value)).joinToString(FIELD_SEP)
    }
    prefs.edit().putString(KEY_MEMORY, encoded).apply()
  }

  private fun escape(s: String): String =
    s.replace("\\", "\\\\").replace("\n", "\\n").replace(FIELD_SEP, "\\t")

  private fun unescape(s: String): String =
    s.replace("\\t", FIELD_SEP).replace("\\n", "\n").replace("\\\\", "\\")

  companion object {
    private const val KEY_MEMORY = "adi_user_memory_v1"
    private const val FIELD_SEP = "\t"
  }
}
