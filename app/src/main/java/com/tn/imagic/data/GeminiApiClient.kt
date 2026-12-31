package com.tn.imagic.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
 * HTTPS-only Gemini API client supporting:
 * 1. Connection verification (`GET /v1beta/models`)
 * 2. Photorealistic image-to-image generation (`generateContent` with IMAGE modality)
 * 3. Multimodal art-direction fallback (`gemini-2.0-flash`)
 *
 * Security measures:
 * - Connects exclusively to https://generativelanguage.googleapis.com
 * - Passes API key via official `x-goog-api-key` HTTP header (never query params)
 * - Uses strict timeouts
 * - Validates and downsizes uploaded images before encoding (max 4 MB)
 * - Sanitizes every error message so the API key can never leak to UI or logs
 */
class GeminiApiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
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
     * Generates a photorealistic image from the scanned sketch/photo using Gemini image generation.
     * Falls back cleanly to a short art-direction text response if the key does not have image-gen access.
     */
    suspend fun generateRealisticImage(
        apiKey: String,
        bitmap: Bitmap
    ): Result<GeminiRealisticResult> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("API key kosong"))
        }

        val jpegBytes = compressAndValidate(bitmap)
            ?: return@withContext Result.failure(IllegalArgumentException("Ukuran gambar melebihi batas 4 MB"))

        val base64Image = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

        // 1. Try Gemini image-to-image photorealistic generation
        val realisticPrompt = """
            Transform this scanned sketch or photo into an ultra-realistic, high-resolution,
            studio-lit photograph with natural textures, realistic lighting, crisp details,
            and subtle cinematic depth of field. Preserve the exact main subject and composition.
        """.trimIndent()

        val imageGenPayload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray()
                            .put(JSONObject().put("text", realisticPrompt))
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
                JSONObject().put(
                    "responseModalities",
                    JSONArray().put("TEXT").put("IMAGE")
                )
            )
        }

        for (endpoint in IMAGE_GEN_ENDPOINTS) {
            val imageGenAttempt = executeImageGenRequest(cleanKey, endpoint, imageGenPayload)
            if (imageGenAttempt != null && imageGenAttempt.generatedBitmap != null) {
                return@withContext Result.success(imageGenAttempt)
            }
        }

        // 2. Graceful fallback: request cinematic art direction from Gemini text/vision model
        val directionResult = generateArtDirection(cleanKey, base64Image)
        directionResult.map { direction ->
            GeminiRealisticResult(
                generatedBitmap = null,
                caption = direction,
                usedImageGenModel = false
            )
        }
    }

    private fun executeImageGenRequest(
        cleanKey: String,
        endpoint: String,
        payload: JSONObject
    ): GeminiRealisticResult? {
        val request = Request.Builder()
            .url(endpoint)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .header(API_KEY_HEADER, cleanKey)
            .header("Content-Type", "application/json")
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val rawBody = response.body?.string().orEmpty()
                parseImageGenResponse(rawBody, cleanKey)
            }
        }.getOrNull()
    }

    private fun parseImageGenResponse(jsonBody: String, apiKey: String): GeminiRealisticResult? {
        return runCatching {
            val root = JSONObject(jsonBody)
            val candidates = root.optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) return null
            val parts = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts") ?: return null

            var generatedBitmap: Bitmap? = null
            var caption: String? = null

            for (i in 0 until parts.length()) {
                val part = parts.getJSONObject(i)
                val inlineData = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data")
                if (inlineData != null && generatedBitmap == null) {
                    val data = inlineData.optString("data")
                    if (data.isNotBlank()) {
                        val bytes = Base64.decode(data, Base64.DEFAULT)
                        generatedBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    }
                }
                val text = part.optString("text").trim()
                if (text.isNotBlank() && caption == null) {
                    caption = sanitizeText(text, apiKey)
                }
            }

            if (generatedBitmap != null) {
                GeminiRealisticResult(
                    generatedBitmap = generatedBitmap,
                    caption = caption ?: "Gambar realistis dibuat oleh Gemini AI.",
                    usedImageGenModel = true
                )
            } else {
                null
            }
        }.getOrNull()
    }

    private fun generateArtDirection(
        cleanKey: String,
        base64Image: String
    ): Result<String> {
        val promptText = """
            Analisis sketsa atau foto ini secara singkat dalam 1 kalimat Bahasa Indonesia
            untuk arah penyempurnaan visual bergaya realistis studio (pencahayaan, tekstur, warna).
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

        val request = Request.Builder()
            .url(GENERATE_CONTENT_ENDPOINT)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .header(API_KEY_HEADER, cleanKey)
            .header("Content-Type", "application/json")
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val sanitized = when (response.code) {
                        400, 401, 403 -> "API key ditolak"
                        429 -> "Kuota Gemini API habis"
                        else -> "HTTP ${response.code}"
                    }
                    return Result.failure(IOException(sanitized))
                }
                val rawBody = response.body?.string().orEmpty()
                val text = extractGeneratedText(rawBody)
                    ?: "Pencahayaan realistis studio dengan kontras tajam dan detail alami."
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
        private val IMAGE_GEN_ENDPOINTS = listOf(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash-exp-image-generation:generateContent",
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-image-preview:generateContent"
        )
        private const val GENERATE_CONTENT_ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent"
        private const val MAX_UPLOAD_DIMENSION = 1024
        const val MAX_UPLOAD_BYTES = 4 * 1024 * 1024 // 4 MB strict cap
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
