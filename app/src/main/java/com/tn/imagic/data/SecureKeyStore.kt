package com.tn.imagic.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Stores all user API keys, tokens, provider URLs, and preferences securely using
 * Android Keystore + EncryptedSharedPreferences (AES256_SIV for keys, AES256_GCM for values).
 *
 * Security guarantees:
 * - Never logs any API key or token.
 * - Never writes plaintext secrets to disk.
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

    fun saveAiTierMode(mode: AiTierMode) {
        prefs?.edit()?.putString(KEY_AI_TIER_MODE, mode.name)?.apply()
    }

    fun getAiTierMode(): AiTierMode {
        val stored = prefs?.getString(KEY_AI_TIER_MODE, null)
        return stored?.let { runCatching { AiTierMode.valueOf(it) }.getOrNull() }
            ?: AiTierMode.FREE
    }

    // --- Gemini API (Paid Tier / optional free Vision prompt helper) ---
    fun saveGeminiApiKey(rawKey: String): Boolean {
        val sanitized = rawKey.trim()
        if (sanitized.isEmpty()) return false
        return prefs?.edit()?.putString(KEY_GEMINI_API_KEY, sanitized)?.commit() ?: false
    }

    fun getGeminiApiKey(): String? =
        prefs?.getString(KEY_GEMINI_API_KEY, null)?.takeIf { it.isNotBlank() }

    fun hasGeminiApiKey(): Boolean = getGeminiApiKey() != null

    fun getMaskedGeminiApiKey(): String = maskSecret(getGeminiApiKey().orEmpty())

    fun clearGeminiApiKey(): Boolean =
        prefs?.edit()?.remove(KEY_GEMINI_API_KEY)?.commit() ?: false

    // --- Hugging Face free token ---
    fun saveHfToken(rawToken: String): Boolean {
        val sanitized = rawToken.trim()
        if (sanitized.isEmpty()) return false
        return prefs?.edit()?.putString(KEY_HF_TOKEN, sanitized)?.commit() ?: false
    }

    fun getHfToken(): String? =
        prefs?.getString(KEY_HF_TOKEN, null)?.takeIf { it.isNotBlank() }

    fun hasHfToken(): Boolean = getHfToken() != null

    fun clearHfToken(): Boolean =
        prefs?.edit()?.remove(KEY_HF_TOKEN)?.commit() ?: false

    // --- Cloudflare Workers AI (10,000 Neurons/day free) ---
    fun saveCfWorkerConfig(url: String, apiKey: String): Boolean {
        val cleanUrl = url.trim().trimEnd('/')
        if (cleanUrl.isNotEmpty() && !cleanUrl.startsWith("https://")) return false
        return prefs?.edit()
            ?.putString(KEY_CF_WORKER_URL, cleanUrl)
            ?.putString(KEY_CF_API_KEY, apiKey.trim())
            ?.commit() ?: false
    }

    fun getCfWorkerUrl(): String =
        prefs?.getString(KEY_CF_WORKER_URL, "").orEmpty()

    fun getCfApiKey(): String? =
        prefs?.getString(KEY_CF_API_KEY, null)?.takeIf { it.isNotBlank() }

    fun hasCfWorker(): Boolean = getCfWorkerUrl().startsWith("https://")

    fun clearCfWorkerConfig(): Boolean =
        prefs?.edit()
            ?.remove(KEY_CF_WORKER_URL)
            ?.remove(KEY_CF_API_KEY)
            ?.commit() ?: false

    // --- Pollinations.ai optional key ---
    fun savePollinationsKey(rawKey: String): Boolean {
        val sanitized = rawKey.trim()
        if (sanitized.isEmpty()) return false
        return prefs?.edit()?.putString(KEY_POLLINATIONS_KEY, sanitized)?.commit() ?: false
    }

    fun getPollinationsKey(): String? =
        prefs?.getString(KEY_POLLINATIONS_KEY, null)?.takeIf { it.isNotBlank() }

    fun hasPollinationsKey(): Boolean = getPollinationsKey() != null

    fun clearPollinationsKey(): Boolean =
        prefs?.edit()?.remove(KEY_POLLINATIONS_KEY)?.commit() ?: false

    // --- Model Overrides ---
    fun saveImageModelOverride(model: String) {
        prefs?.edit()?.putString(KEY_IMAGE_MODEL_OVERRIDE, model.trim())?.apply()
    }

    fun getImageModelOverride(): String =
        prefs?.getString(KEY_IMAGE_MODEL_OVERRIDE, "").orEmpty()

    fun saveVideoModelOverride(model: String) {
        prefs?.edit()?.putString(KEY_VIDEO_MODEL_OVERRIDE, model.trim())?.apply()
    }

    fun getVideoModelOverride(): String =
        prefs?.getString(KEY_VIDEO_MODEL_OVERRIDE, "").orEmpty()

    private fun maskSecret(secret: String): String {
        if (secret.isEmpty()) return ""
        return if (secret.length <= 8) {
            "•".repeat(secret.length)
        } else {
            "${secret.take(4)}${"•".repeat((secret.length - 8).coerceAtMost(12))}${secret.takeLast(4)}"
        }
    }

    companion object {
        const val PREFS_FILE_NAME = "imagic_secure_prefs"
        private const val KEY_AI_TIER_MODE = "ai_tier_mode"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_HF_TOKEN = "hf_token"
        private const val KEY_CF_WORKER_URL = "cf_worker_url"
        private const val KEY_CF_API_KEY = "cf_api_key"
        private const val KEY_POLLINATIONS_KEY = "pollinations_key"
        private const val KEY_IMAGE_MODEL_OVERRIDE = "image_model_override"
        private const val KEY_VIDEO_MODEL_OVERRIDE = "video_model_override"
    }
}
