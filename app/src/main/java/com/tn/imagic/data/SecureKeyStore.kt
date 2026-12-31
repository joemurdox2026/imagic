package com.tn.imagic.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Stores the user's Gemini API key and optional model overrides securely using
 * Android Keystore + EncryptedSharedPreferences (AES256_SIV for keys, AES256_GCM for values).
 *
 * Security guarantees:
 * - Never logs the API key.
 * - Never writes plaintext keys to SharedPreferences or disk.
 * - Excluded from Android Auto Backup via backup_rules.xml and data_extraction_rules.xml.
 */
class SecureKeyStore(context: Context) {

    private val appContext = context.applicationContext

    private val prefs: SharedPreferences? = try {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            appContext,
            PREFS_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Exception) {
        null
    }

    fun isEncryptionAvailable(): Boolean = prefs != null

    fun saveGeminiApiKey(rawKey: String): Boolean {
        val sanitized = rawKey.trim()
        if (sanitized.isEmpty()) return false
        val editor = prefs?.edit() ?: return false
        return editor
            .putString(KEY_GEMINI_API_KEY, sanitized)
            .commit()
    }

    fun getGeminiApiKey(): String? {
        return prefs?.getString(KEY_GEMINI_API_KEY, null)?.takeIf { it.isNotBlank() }
    }

    fun hasGeminiApiKey(): Boolean = getGeminiApiKey() != null

    fun getMaskedGeminiApiKey(): String {
        val key = getGeminiApiKey() ?: return ""
        return if (key.length <= 8) {
            "•".repeat(key.length)
        } else {
            "${key.take(4)}${"•".repeat((key.length - 8).coerceAtMost(12))}${key.takeLast(4)}"
        }
    }

    fun clearGeminiApiKey(): Boolean {
        val editor = prefs?.edit() ?: return false
        return editor
            .remove(KEY_GEMINI_API_KEY)
            .commit()
    }

    fun saveImageModelOverride(model: String) {
        prefs?.edit()?.putString(KEY_IMAGE_MODEL_OVERRIDE, model.trim())?.apply()
    }

    fun getImageModelOverride(): String {
        return prefs?.getString(KEY_IMAGE_MODEL_OVERRIDE, "").orEmpty()
    }

    fun saveVideoModelOverride(model: String) {
        prefs?.edit()?.putString(KEY_VIDEO_MODEL_OVERRIDE, model.trim())?.apply()
    }

    fun getVideoModelOverride(): String {
        return prefs?.getString(KEY_VIDEO_MODEL_OVERRIDE, "").orEmpty()
    }

    companion object {
        const val PREFS_FILE_NAME = "imagic_secure_prefs"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_IMAGE_MODEL_OVERRIDE = "image_model_override"
        private const val KEY_VIDEO_MODEL_OVERRIDE = "video_model_override"
    }
}
