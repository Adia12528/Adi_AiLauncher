package com.aioperatingsys.adi.data.prefs

import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts sensitive BYOK credentials using an AndroidKeyStore AES-256-GCM key
 * before persisting them to SharedPreferences.
 */
class SecureKeyStore(private val prefs: SharedPreferences) {

  fun saveApiKey(rawKey: String) {
    val trimmed = rawKey.trim()
    if (trimmed.isEmpty()) {
      prefs.edit().remove(KEY_ENCRYPTED_API).remove(KEY_LEGACY_API).apply()
      return
    }
    val encrypted = encrypt(trimmed)
    prefs.edit()
      .putString(KEY_ENCRYPTED_API, encrypted)
      .remove(KEY_LEGACY_API)
      .apply()
  }

  fun loadApiKey(): String {
    val encrypted = prefs.getString(KEY_ENCRYPTED_API, null)
    if (!encrypted.isNullOrBlank()) {
      return decrypt(encrypted).orEmpty()
    }
    // Migrate legacy plaintext key if present
    val legacy = prefs.getString(KEY_LEGACY_API, null)?.trim().orEmpty()
    if (legacy.isNotEmpty()) {
      saveApiKey(legacy)
    }
    return legacy
  }

  fun saveProxyToken(rawToken: String) {
    val trimmed = rawToken.trim()
    if (trimmed.isEmpty()) {
      prefs.edit().remove(KEY_ENCRYPTED_PROXY_TOKEN).apply()
      return
    }
    prefs.edit()
      .putString(KEY_ENCRYPTED_PROXY_TOKEN, encrypt(trimmed))
      .apply()
  }

  fun loadProxyToken(): String {
    val encrypted = prefs.getString(KEY_ENCRYPTED_PROXY_TOKEN, null) ?: return ""
    return decrypt(encrypted).orEmpty()
  }

  private fun encrypt(plaintext: String): String {
    return try {
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
      val iv = cipher.iv
      val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
      val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
      val dataB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
      "$ivB64:$dataB64"
    } catch (e: Exception) {
      throw IllegalStateException("SecureKeyStore failed to encrypt credential; refusing plaintext storage.", e)
    }
  }

  private fun decrypt(payload: String): String? {
    val parts = payload.split(":", limit = 2)
    if (parts.size != 2) return null
    return runCatching {
      val iv = Base64.decode(parts[0], Base64.NO_WRAP)
      val data = Base64.decode(parts[1], Base64.NO_WRAP)
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
      String(cipher.doFinal(data), Charsets.UTF_8)
    }.getOrNull()
  }

  private fun getOrCreateSecretKey(): SecretKey {
    val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

    val spec = KeyGenParameterSpec.Builder(
      KEY_ALIAS,
      KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
    )
      .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
      .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
      .setKeySize(256)
      .build()

    val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    keyGen.init(spec)
    return keyGen.generateKey()
  }

  companion object {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "adi_gemini_key_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_ENCRYPTED_API = "gemini_api_key_enc"
    private const val KEY_LEGACY_API = "gemini_api_key"
    private const val KEY_ENCRYPTED_PROXY_TOKEN = "managed_proxy_token_enc"
  }
}
