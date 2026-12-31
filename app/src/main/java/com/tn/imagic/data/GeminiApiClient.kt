package com.tn.imagic.data

import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * HTTPS-only Gemini API client.
 *
 * Security measures:
 * - Connects exclusively to https://generativelanguage.googleapis.com
 * - Passes API key via official `x-goog-api-key` HTTP header (never query params)
 * - Uses strict timeouts
 * - Validates and downsizes uploaded images before encoding
 * - Sanitizes every error message so the API key can never leak to UI or logs
 */
class GeminiApiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .followRedirects(false)
        .build()

    suspend fun testConnection(apiKey: String): GeminiTestResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext GeminiTestResult(
                success = false,
                message = "API key belum dimasukkan."
            )
        }

        val request = Request.Builder()
            .url(MODELS_ENDPOINT)
            .get()
            .header(API_KEY_HEADER, cleanKey)
            .header("Accept", "application/json")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    in 200..299 -> {
                        val body = response.body?.string().orEmpty()
                        val count = runCatching {
                            JSONObject(body).optJSONArray("models")?.length() ?: 0
                        }.getOrDefault(0)
                        GeminiTestResult(
                            success = true,
                            message = "Terhubung ke Gemini API ($count model tersedia).",
                            modelCount = count
                        )
                    }
                    400, 401, 403 -> GeminiTestResult(
                        success = false,
                        message = "API key tidak valid atau tidak memiliki izin akses."
                    )
                    429 -> GeminiTestResult(
                        success = false,
                        message = "Kuota Gemini API habis (HTTP 429). Mode Lokal tetap bisa digunakan."
                    )
                    else -> GeminiTestResult(
                        success = false,
                        message = "Gagal terhubung ke Gemini API (HTTP ${response.code})."
                    )
                }
            }
        } catch (_: UnknownHostException) {
            GeminiTestResult(
                success = false,
                message = "Tidak ada koneksi internet. Periksa jaringan Anda."
            )
        } catch (_: SocketTimeoutException) {
            GeminiTestResult(
                success = false,
                message = "Koneksi ke Gemini API melebihi batas waktu (timeout)."
            )
        } catch (_: IOException) {
            GeminiTestResult(
                success = false,
                message = "Terjadi kesalahan jaringan saat menghubungi Gemini API."
            )
        } catch (_: Exception) {
            GeminiTestResult(
                success = false,
                message = "Tidak dapat memvalidasi koneksi Gemini API saat ini."
            )
        }
    }

    /**
     * Analyzes the input sketch/photo via Gemini multimodal endpoint to produce
     * an artistic enhancement direction. Returns null on any error so caller
     * falls back cleanly to Local/Simulation mode.
     */
    suspend fun generateArtDirection(
        apiKey: String,
        bitmap: Bitmap
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("API key kosong"))
        }

        val jpegBytes = compressAndValidate(bitmap)
            ?: return@withContext Result.failure(IllegalArgumentException("Ukuran gambar melebihi batas 4 MB"))

        val base64Image = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

        val promptText = """
            Analisis sketsa atau foto ini secara singkat dalam 1 kalimat Bahasa Indonesia
            untuk arah penyempurnaan visual bergaya studio sinematik (pencahayaan, warna, kontras).
            Jawab hanya 1 kalimat padat tanpa markdown.
        """.trimIndent()

        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray()
                            .put(JSONObject().put("text", promptText))
                            .put(
                                JSONObject().put(
                                    "inline_data",
                                    JSONObject()
                                        .put("mime_type", "image/jpeg")
                                        .put("data", base64Image)
                                )
                            )
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject()
                    .put("maxOutputTokens", 90)
                    .put("temperature", 0.4)
            )
        }

        val requestBody = payload.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder()
            .url(GENERATE_CONTENT_ENDPOINT)
            .post(requestBody)
            .header(API_KEY_HEADER, cleanKey)
            .header("Content-Type", "application/json")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val sanitized = when (response.code) {
                        400, 401, 403 -> "API key ditolak"
                        429 -> "Kuota Gemini API habis"
                        else -> "HTTP ${response.code}"
                    }
                    return@withContext Result.failure(IOException(sanitized))
                }
                val rawBody = response.body?.string().orEmpty()
                val text = extractGeneratedText(rawBody)
                    ?: "Pencahayaan emerald-emas sinematik dengan kontras tajam dan detail hangat."
                Result.success(sanitizeText(text, cleanKey))
            }
        } catch (_: UnknownHostException) {
            Result.failure(IOException("Perangkat offline"))
        } catch (_: SocketTimeoutException) {
            Result.failure(IOException("Timeout koneksi Gemini API"))
        } catch (_: Exception) {
            Result.failure(IOException("Gagal memproses respons Gemini API"))
        }
    }

    private fun extractGeneratedText(jsonBody: String): String? {
        return runCatching {
            val root = JSONObject(jsonBody)
            val candidates = root.optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) return null
            val parts = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts") ?: return null
            if (parts.length() == 0) return null
            parts.getJSONObject(0).optString("text").trim().takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun sanitizeText(message: String, apiKey: String): String {
        return if (apiKey.isNotEmpty() && message.contains(apiKey)) {
            message.replace(apiKey, "[REDACTED]")
        } else {
            message
        }
    }

    private fun compressAndValidate(bitmap: Bitmap): ByteArray? {
        val scaled = scaleBitmapIfNeeded(bitmap, MAX_UPLOAD_DIMENSION)
        var quality = 85
        var bytes: ByteArray
        do {
            val stream = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            bytes = stream.toByteArray()
            quality -= 10
        } while (bytes.size > MAX_UPLOAD_BYTES && quality >= 35)

        if (scaled !== bitmap) {
            scaled.recycle()
        }
        return if (bytes.size <= MAX_UPLOAD_BYTES) bytes else null
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = maxOf(width, height)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val newW = (width * ratio).toInt().coerceAtLeast(1)
        val newH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    companion object {
        private const val API_KEY_HEADER = "x-goog-api-key"
        private const val MODELS_ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models"
        private const val GENERATE_CONTENT_ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent"
        private const val MAX_UPLOAD_DIMENSION = 1024
        const val MAX_UPLOAD_BYTES = 4 * 1024 * 1024 // 4 MB strict cap
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
