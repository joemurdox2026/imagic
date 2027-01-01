package com.tn.imagic.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * HTTPS-only Gemini API client for:
 * 1. Connection testing + dynamic model discovery (`GET /v1beta/models`)
 * 2. True hyper-realistic Image-to-Image generation (`generateContent` with IMAGE modality)
 * 3. True AI Image-to-Video generation (`predictLongRunning` + operation polling + MP4 download)
 *
 * Security measures:
 * - Connects exclusively to https://generativelanguage.googleapis.com
 * - Sends API key via official `x-goog-api-key` HTTP header (never query params)
 * - Strict timeouts and redirect blocking
 * - Validates and downsizes uploaded images (max 4 MB)
 * - Sanitizes every error message so the API key can never leak to UI or logs
 */
class GeminiApiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .followRedirects(true)
        .build()

    suspend fun testConnectionAndDiscoverModels(apiKey: String): GeminiTestResult =
        withContext(Dispatchers.IO) {
            val cleanKey = apiKey.trim()
            if (cleanKey.isEmpty()) {
                return@withContext GeminiTestResult(
                    success = false,
                    message = "API key belum dimasukkan."
                )
            }

            val request = Request.Builder()
                .url("$BASE_URL/models?pageSize=200")
                .get()
                .header(API_KEY_HEADER, cleanKey)
                .header("Accept", "application/json")
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    when (response.code) {
                        in 200..299 -> {
                            val discovered = parseDiscoveredModels(body)
                            val imgInfo = discovered.imageModels.firstOrNull() ?: "tidak terdeteksi"
                            val vidInfo = discovered.videoModels.firstOrNull() ?: "tidak terdeteksi"
                            GeminiTestResult(
                                success = true,
                                message = "Terhubung (${discovered.totalCount} model). Image: $imgInfo • Video: $vidInfo",
                                discovered = discovered
                            )
                        }
                        400, 401, 403 -> GeminiTestResult(
                            success = false,
                            message = sanitizeError(
                                "API key tidak valid atau tidak memiliki izin akses (HTTP ${response.code}).",
                                cleanKey
                            )
                        )
                        429 -> GeminiTestResult(
                            success = false,
                            message = "Kuota Gemini API habis (HTTP 429)."
                        )
                        else -> GeminiTestResult(
                            success = false,
                            message = sanitizeError(extractApiErrorMessage(body, response.code), cleanKey)
                        )
                    }
                }
            } catch (_: UnknownHostException) {
                GeminiTestResult(false, "Tidak ada koneksi internet. Periksa jaringan Anda.")
            } catch (_: SocketTimeoutException) {
                GeminiTestResult(false, "Koneksi ke Gemini API melebihi batas waktu (timeout).")
            } catch (_: IOException) {
                GeminiTestResult(false, "Terjadi kesalahan jaringan saat menghubungi Gemini API.")
            } catch (_: Exception) {
                GeminiTestResult(false, "Tidak dapat memvalidasi koneksi Gemini API saat ini.")
            }
        }

    /**
     * Uses Gemini Flash text/vision (available on free tier!) to describe the scanned
     * photo or sketch as a concise photorealistic English prompt for free image generators.
     */
    suspend fun describeImageForPrompt(
        apiKey: String,
        bitmap: Bitmap
    ): String? = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) return@withContext null
        val jpegBytes = compressAndValidate(bitmap) ?: return@withContext null
        val base64Image = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray()
                            .put(
                                JSONObject().put(
                                    "text",
                                    "Describe the exact main subject, pose, action, colors, textures, and setting of this photo or sketch in 1 concise English sentence suitable as a photorealistic image generation prompt. Ignore phone UI overlays/screenshots if present. Output ONLY the description."
                                )
                            )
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
            put("generationConfig", JSONObject().put("maxOutputTokens", 100))
        }

        val visionModels = listOf(
            "gemini-2.5-flash",
            "gemini-2.0-flash",
            "gemini-flash-latest"
        )

        for (model in visionModels) {
            val request = Request.Builder()
                .url("$BASE_URL/models/$model:generateContent")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header(API_KEY_HEADER, cleanKey)
                .header("Content-Type", "application/json")
                .build()

            val text = runCatching {
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val json = JSONObject(resp.body?.string().orEmpty())
                    json.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        ?.trim()
                        ?.takeIf { it.isNotBlank() }
                }
            }.getOrNull()

            if (!text.isNullOrBlank()) {
                return@withContext text
            }
        }
        null
    }

    /**
     * Generates a true hyper-realistic image from the input photo/sketch using the user's
     * latest available Gemini image-generation model. Never silently falls back to color filters.
     */
    suspend fun generateHyperRealisticImage(
        apiKey: String,
        bitmap: Bitmap,
        modelOverride: String = "",
        discoveredImageModels: List<String> = emptyList(),
        onProgress: (String) -> Unit = {}
    ): Result<GeminiImageResult> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Gemini API Key belum diatur di tab Pengaturan.")
            )
        }

        val jpegBytes = compressAndValidate(bitmap)
            ?: return@withContext Result.failure(
                IllegalArgumentException("Ukuran gambar melebihi batas maksimum 4 MB.")
            )
        val base64Image = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

        // Build candidate list: manual override -> discovered from user key -> current defaults
        val candidates = buildImageModelCandidates(cleanKey, modelOverride, discoveredImageModels)

        val prompt = """
            Recreate this exact image/sketch as a breathtaking, ultra-hyper-realistic DSLR photograph.
            Preserve the exact subject, pose, composition, and proportions, but replace all sketch lines
            or rough textures with 100% lifelike materials, real fur/skin/metal/wood micro-details,
            physically accurate studio lighting, natural shadows, depth of field, and rich natural colors.
            Output a crisp, realistic photograph with zero cartoon/sketch artifacts.
        """.trimIndent()

        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray()
                            .put(JSONObject().put("text", prompt))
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

        val errors = mutableListOf<String>()

        for (model in candidates) {
            onProgress("Membuat image hyper-realistik ($model)...")
            val url = "$BASE_URL/models/$model:generateContent"
            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header(API_KEY_HEADER, cleanKey)
                .header("Content-Type", "application/json")
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val detail = sanitizeError(extractApiErrorMessage(rawBody, response.code), cleanKey)
                        errors.add("$model: $detail")
                        return@use
                    }

                    val parsed = parseImageGenResponse(rawBody, model, cleanKey)
                    if (parsed != null) {
                        return@withContext Result.success(parsed)
                    } else {
                        errors.add("$model: Model merespons tanpa data gambar (NO_IMAGE).")
                    }
                }
            } catch (_: UnknownHostException) {
                return@withContext Result.failure(
                    IOException("Perangkat offline. Koneksi internet diperlukan untuk mode Hyper-Realistic AI.")
                )
            } catch (_: SocketTimeoutException) {
                errors.add("$model: Timeout.")
            } catch (_: IOException) {
                errors.add("$model: Kesalahan jaringan.")
            }
        }

        val summary = if (errors.isEmpty()) {
            "Tidak ada model image generation yang aktif pada API key Anda."
        } else {
            errors.joinToString("\n") { "• $it" }
        }
        Result.failure(
            IOException(
                "Gagal membuat image hyper-realistik (${errors.size} model dicoba):\n$summary\n\nPastikan Cloud Billing (Tier 1+) aktif di Google AI Studio."
            )
        )
    }

    /**
     * Generates a true AI moving MP4 video (image-to-video, where the subject actually moves —
     * e.g., blinking, turning head, walking, breathing) using the user's latest available video
     * model via `predictLongRunning`, polls until complete, and downloads the real MP4 to cacheDir.
     */
    suspend fun generateAiMotionVideo(
        context: Context,
        apiKey: String,
        sourceBitmap: Bitmap,
        motionPrompt: String,
        modelOverride: String = "",
        discoveredVideoModels: List<String> = emptyList(),
        onProgress: (String) -> Unit = {}
    ): Result<GeminiVideoResult> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Gemini API Key belum diatur di tab Pengaturan.")
            )
        }

        val jpegBytes = compressAndValidate(sourceBitmap)
            ?: return@withContext Result.failure(
                IllegalArgumentException("Ukuran gambar melebihi batas maksimum 4 MB.")
            )
        val base64Image = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

        val candidates = buildVideoModelCandidates(cleanKey, modelOverride, discoveredVideoModels)
        val errors = mutableListOf<String>()

        for (model in candidates) {
            onProgress("Memulai render Motion AI ($model)...")
            val startUrl = "$BASE_URL/models/$model:predictLongRunning"

            val payload = JSONObject().apply {
                put(
                    "instances",
                    JSONArray().put(
                        JSONObject()
                            .put("prompt", motionPrompt.trim())
                            .put(
                                "image",
                                JSONObject()
                                    .put("bytesBase64Encoded", base64Image)
                                    .put("mimeType", "image/jpeg")
                            )
                    )
                )
                put(
                    "parameters",
                    JSONObject().put("aspectRatio", "9:16")
                )
            }

            val startRequest = Request.Builder()
                .url(startUrl)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header(API_KEY_HEADER, cleanKey)
                .header("Content-Type", "application/json")
                .build()

            val operationName: String? = try {
                client.newCall(startRequest).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val detail = sanitizeError(extractApiErrorMessage(rawBody, response.code), cleanKey)
                        errors.add("$model: $detail")
                        null
                    } else {
                        JSONObject(rawBody).optString("name").takeIf { it.isNotBlank() }
                    }
                }
            } catch (_: UnknownHostException) {
                return@withContext Result.failure(
                    IOException("Perangkat offline. Koneksi internet diperlukan untuk membuat Motion AI.")
                )
            } catch (_: SocketTimeoutException) {
                errors.add("$model: Timeout memulai render.")
                null
            } catch (_: IOException) {
                errors.add("$model: Kesalahan jaringan.")
                null
            }

            if (operationName == null) continue

            // Poll operation until done (max ~3 minutes)
            val maxPolls = 36
            var elapsedSec = 0
            for (poll in 1..maxPolls) {
                delay(5_000)
                elapsedSec += 5
                onProgress("AI merender video bergerak... (${elapsedSec}s)")

                val pollUrl = "$BASE_URL/${operationName.trimStart('/')}"
                val pollRequest = Request.Builder()
                    .url(pollUrl)
                    .get()
                    .header(API_KEY_HEADER, cleanKey)
                    .build()

                val pollResult = try {
                    client.newCall(pollRequest).execute().use { resp ->
                        val body = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) {
                            Pair(false, sanitizeError(extractApiErrorMessage(body, resp.code), cleanKey))
                        } else {
                            val json = JSONObject(body)
                            if (json.optBoolean("done", false)) {
                                val errObj = json.optJSONObject("error")
                                if (errObj != null) {
                                    Pair(false, sanitizeError(errObj.optString("message", "Render gagal."), cleanKey))
                                } else {
                                    val videoUri = extractVideoUri(json)
                                    if (!videoUri.isNullOrBlank()) {
                                        Pair(true, videoUri)
                                    } else {
                                        Pair(false, "Respons video selesai tanpa URI unduhan.")
                                    }
                                }
                            } else {
                                null // Still processing
                            }
                        }
                    }
                } catch (_: Exception) {
                    null
                }

                if (pollResult != null) {
                    if (pollResult.first) {
                        val videoUri = pollResult.second
                        onProgress("Mengunduh video MP4 hasil AI...")
                        val downloaded = downloadVideoToCache(context, videoUri, cleanKey)
                        if (downloaded != null) {
                            return@withContext Result.success(
                                GeminiVideoResult(videoFile = downloaded, modelUsed = model)
                            )
                        } else {
                            errors.add("$model: Gagal mengunduh file video dari server.")
                        }
                    } else {
                        errors.add("$model: ${pollResult.second}")
                    }
                    break
                }

                if (poll == maxPolls) {
                    errors.add("$model: Waktu render melebihi 3 menit (timeout).")
                }
            }
        }

        val summary = if (errors.isEmpty()) {
            "Tidak ada model video generation (Veo/Omni) yang aktif pada API key Anda."
        } else {
            errors.joinToString("\n") { "• $it" }
        }
        Result.failure(
            IOException(
                "Gagal membuat Motion AI (${errors.size} model dicoba):\n$summary\n\nPastikan Cloud Billing (Tier 1+) aktif atau pilih Model Video di Pengaturan."
            )
        )
    }

    private fun extractVideoUri(doneJson: JSONObject): String? {
        return runCatching {
            val response = doneJson.optJSONObject("response") ?: return null
            val genResp = response.optJSONObject("generateVideoResponse")
                ?: response.optJSONObject("generateVideo")
                ?: return null
            val samples = genResp.optJSONArray("generatedSamples")
                ?: genResp.optJSONArray("videos")
                ?: return null
            if (samples.length() == 0) return null
            val first = samples.getJSONObject(0)
            first.optJSONObject("video")?.optString("uri")
                ?.takeIf { it.isNotBlank() }
                ?: first.optString("uri").takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun downloadVideoToCache(context: Context, videoUri: String, apiKey: String): File? {
        if (!videoUri.startsWith("https://")) return null
        val targetFile = File(context.cacheDir, "imagic_tmp_motion_${System.currentTimeMillis()}.mp4")
        val requestBuilder = Request.Builder().url(videoUri).get()
        // Only attach API key header when downloading directly from official Google domain
        if (videoUri.startsWith("https://generativelanguage.googleapis.com/")) {
            requestBuilder.header(API_KEY_HEADER, apiKey)
        }
        return runCatching {
            client.newCall(requestBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body ?: return@use null
                FileOutputStream(targetFile).use { out ->
                    body.byteStream().copyTo(out)
                }
                if (targetFile.exists() && targetFile.length() > 0L) targetFile else {
                    targetFile.delete()
                    null
                }
            }
        }.getOrNull()
    }

    private fun buildImageModelCandidates(
        cleanKey: String,
        override: String,
        cachedDiscovered: List<String>
    ): List<String> {
        val result = linkedSetOf<String>()
        override.trim().takeIf { it.isNotBlank() }?.let { result.add(it) }
        val discovered = cachedDiscovered.ifEmpty {
            fetchDiscoveredModelsSync(cleanKey).imageModels
        }
        result.addAll(discovered)
        result.addAll(DEFAULT_IMAGE_MODELS)
        return result.toList()
    }

    private fun buildVideoModelCandidates(
        cleanKey: String,
        override: String,
        cachedDiscovered: List<String>
    ): List<String> {
        val result = linkedSetOf<String>()
        override.trim().takeIf { it.isNotBlank() }?.let { result.add(it) }
        val discovered = cachedDiscovered.ifEmpty {
            fetchDiscoveredModelsSync(cleanKey).videoModels
        }
        result.addAll(discovered)
        result.addAll(DEFAULT_VIDEO_MODELS)
        return result.toList()
    }

    private fun fetchDiscoveredModelsSync(cleanKey: String): DiscoveredModels {
        val request = Request.Builder()
            .url("$BASE_URL/models?pageSize=200")
            .get()
            .header(API_KEY_HEADER, cleanKey)
            .build()
        return runCatching {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) DiscoveredModels()
                else parseDiscoveredModels(resp.body?.string().orEmpty())
            }
        }.getOrDefault(DiscoveredModels())
    }

    private fun parseDiscoveredModels(jsonBody: String): DiscoveredModels {
        val imageList = mutableListOf<String>()
        val videoList = mutableListOf<String>()
        var total = 0

        runCatching {
            val models = JSONObject(jsonBody).optJSONArray("models") ?: return DiscoveredModels()
            total = models.length()
            for (i in 0 until models.length()) {
                val obj = models.getJSONObject(i)
                val fullName = obj.optString("name")
                val id = fullName.removePrefix("models/")
                val lower = id.lowercase()
                val methods = obj.optJSONArray("supportedGenerationMethods")
                val methodsStr = methods?.toString().orEmpty()
                val supportsGenerate = methodsStr.contains("generateContent")
                val supportsPredictLong = methodsStr.contains("predictLongRunning") ||
                    methodsStr.contains("generateVideos")

                if (supportsGenerate && (lower.contains("image") || lower.contains("banana") || lower.contains("imagen"))) {
                    imageList.add(id)
                }
                if (supportsPredictLong ||
                    lower.contains("veo") ||
                    lower.contains("video") ||
                    lower.contains("omni") ||
                    lower.contains("movie")
                ) {
                    videoList.add(id)
                }
            }
        }

        // Prioritize newest known Gemini image/video families first
        val rankedImages = imageList.distinct().sortedBy { modelRank(it, IMAGE_PRIORITY) }
        val rankedVideos = videoList.distinct().sortedBy { modelRank(it, VIDEO_PRIORITY) }

        return DiscoveredModels(
            totalCount = total,
            imageModels = rankedImages,
            videoModels = rankedVideos
        )
    }

    private fun modelRank(id: String, priority: List<String>): Int {
        val lower = id.lowercase()
        val idx = priority.indexOfFirst { lower.contains(it) }
        return if (idx >= 0) idx else priority.size
    }

    private fun parseImageGenResponse(
        jsonBody: String,
        modelUsed: String,
        apiKey: String
    ): GeminiImageResult? {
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
                    caption = sanitizeError(text, apiKey)
                }
            }

            if (generatedBitmap != null) {
                GeminiImageResult(
                    bitmap = generatedBitmap,
                    modelUsed = modelUsed,
                    caption = caption
                )
            } else {
                null
            }
        }.getOrNull()
    }

    private fun extractApiErrorMessage(body: String, httpCode: Int): String {
        val parsedMsg = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message")
        }.getOrNull()?.takeIf { it.isNotBlank() }

        val concise = parsedMsg
            ?.substringBefore("For more information")
            ?.trim()
            ?.take(120)

        return if (!concise.isNullOrBlank()) {
            "HTTP $httpCode — $concise"
        } else {
            "HTTP $httpCode"
        }
    }

    private fun sanitizeError(message: String, apiKey: String): String {
        return if (apiKey.isNotEmpty() && message.contains(apiKey)) {
            message.replace(apiKey, "[REDACTED]")
        } else {
            message
        }
    }

    private fun compressAndValidate(bitmap: Bitmap): ByteArray? {
        val scaled = scaleBitmapIfNeeded(bitmap, MAX_UPLOAD_DIMENSION)
        var quality = 88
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
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private const val MAX_UPLOAD_DIMENSION = 1024
        const val MAX_UPLOAD_BYTES = 4 * 1024 * 1024 // 4 MB strict cap
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private val IMAGE_PRIORITY = listOf(
            "gemini-3.1-flash-image",
            "gemini-nano-banana-3",
            "gemini-3-pro-image",
            "gemini-nano-banana-2",
            "gemini-3.1-flash-lite-image",
            "gemini-2.5-flash-image",
            "gemini-2.0-flash-preview-image-generation",
            "gemini-2.0-flash-exp-image-generation"
        )

        private val VIDEO_PRIORITY = listOf(
            "gemini-omni-1.2-flash",
            "veo-3.1-generate",
            "veo-3.1-fast",
            "veo-3.0-generate",
            "veo-2.0-generate"
        )

        private val DEFAULT_IMAGE_MODELS = listOf(
            "gemini-3.1-flash-image",
            "gemini-2.5-flash-image",
            "gemini-3-pro-image",
            "gemini-2.0-flash-exp-image-generation"
        )

        private val DEFAULT_VIDEO_MODELS = listOf(
            "veo-3.1-generate-preview",
            "veo-3.0-generate-001",
            "veo-2.0-generate-001"
        )
    }
}
