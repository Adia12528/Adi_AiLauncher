package com.aioperatingsys.adi.data.memory

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdiMemoryStoreTest {

  @Test
  fun putGetUpdateDeleteAndClear_workCorrectly() {
    val store = AdiMemoryStore(FakeMemoryPrefs())

    store.put("Work", "focus mode and open chrome", "routine")
    assertEquals("focus mode and open chrome", store.get("work")?.value)

    // Overwrite existing key case-insensitively
    store.put("WORK", "eco mode", "routine")
    assertEquals(1, store.loadAll().size)
    assertEquals("eco mode", store.get("work")?.value)

    // Ignore blank key or value
    store.put("   ", "ignored")
    store.put("empty", "   ")
    assertEquals(1, store.loadAll().size)

    // Delete
    assertTrue(store.delete("work"))
    assertFalse(store.delete("work"))
    assertNull(store.get("work"))

    // Clear all
    store.put("a", "b")
    store.put("c", "d")
    store.clearAll()
    assertTrue(store.loadAll().isEmpty())
  }
}

private class FakeMemoryPrefs : SharedPreferences {
  private val data = mutableMapOf<String, Any?>()

  override fun getAll(): MutableMap<String, *> = data.toMutableMap()
  override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
  @Suppress("UNCHECKED_CAST")
  override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = data[key] as? MutableSet<String> ?: defValues
  override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
  override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
  override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
  override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
  override fun contains(key: String?): Boolean = data.containsKey(key)
  override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
    override fun putString(key: String?, value: String?) = apply { if (key != null) data[key] = value }
    override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) data[key] = values }
    override fun putInt(key: String?, value: Int) = apply { if (key != null) data[key] = value }
    override fun putLong(key: String?, value: Long) = apply { if (key != null) data[key] = value }
    override fun putFloat(key: String?, value: Float) = apply { if (key != null) data[key] = value }
    override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) data[key] = value }
    override fun remove(key: String?) = apply { data.remove(key) }
    override fun clear() = apply { data.clear() }
    override fun commit(): Boolean = true
    override fun apply() = Unit
  }
  override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
  override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
}
