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
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * Multi-provider FREE AI failover client (HTTPS-only).
 *
 * Image failover chain (tries EVERY available free provider in priority order):
 * 1. Cloudflare Workers AI (if Worker URL configured — 10,000 Neurons/day free)
 * 2. Hugging Face Inference Router (if `hf_...` token configured — FLUX.1-schnell, SDXL)
 * 3. Pollinations.ai keyed API (if key configured — Z-Image Turbo)
 * 4. Pollinations.ai legacy no-key endpoint (zero config fallback)
 * 5. AI Horde anonymous key (0000000000 — zero config fallback)
 *
 * Video failover chain:
 * 1. Hugging Face Inference (if `hf_...` token configured — LTX-Video / SVD)
 */
class FreeAiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(65, TimeUnit.SECONDS)
        .writeTimeout(35, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .followRedirects(true)
        .build()

    data class FreeConfig(
        val cfWorkerUrl: String = "",
        val cfApiKey: String? = null,
        val hfToken: String? = null,
        val pollinationsKey: String? = null
    )

    suspend fun generateHyperRealisticImageFree(
        sourceBitmap: Bitmap,
        subjectDescription: String?,
        config: FreeConfig,
        onProgress: (String) -> Unit = {}
    ): Result<GeminiImageResult> = withContext(Dispatchers.IO) {
        val cleanSubject = subjectDescription?.trim().orEmpty()
        if (cleanSubject.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Objek foto belum bisa dibaca otomatis. Ketik deskripsi singkat isi foto di kolom 'Deskripsi Objek' di bawah (mis. 'ancient stone temple carving of a person riding a bicycle'), atau pastikan Gemini API key aktif di Pengaturan."
                )
            )
        }
        val basePrompt = buildPhotorealisticPrompt(cleanSubject)
        val errors = mutableListOf<String>()

        // 1. Cloudflare Workers AI (highest priority when configured)
        if (config.cfWorkerUrl.startsWith("https://")) {
            onProgress("Free AI [1/5]: Cloudflare Workers AI...")
            tryCloudflareWorkersAi(config.cfWorkerUrl, config.cfApiKey, basePrompt, sourceBitmap)
                .onSuccess { return@withContext Result.success(it) }
                .onFailure { errors.add("Cloudflare: ${it.message}") }
        }

        // 2. Hugging Face Inference Router (FLUX / SDXL)
        if (!config.hfToken.isNullOrBlank()) {
            for (model in HF_IMAGE_MODELS) {
                onProgress("Free AI [2/5]: Hugging Face ($model)...")
                tryHuggingFaceImage(config.hfToken, model, basePrompt)
                    .onSuccess { return@withContext Result.success(it) }
                    .onFailure { errors.add("HF ($model): ${it.message}") }
            }
        }

        // 3. Pollinations.ai keyed API (gen.pollinations.ai)
        if (!config.pollinationsKey.isNullOrBlank()) {
            onProgress("Free AI [3/5]: Pollinations.ai (Keyed)...")
            tryPollinationsKeyed(config.pollinationsKey, basePrompt)
                .onSuccess { return@withContext Result.success(it) }
                .onFailure { errors.add("Pollinations Key: ${it.message}") }
        }

        // 4. Pollinations.ai legacy no-key endpoint
        onProgress("Free AI [4/5]: Pollinations.ai (No-Key)...")
        tryPollinationsNoKey(basePrompt)
            .onSuccess { return@withContext Result.success(it) }
            .onFailure { errors.add("Pollinations Free: ${it.message}") }

        // 5. AI Horde anonymous key (0000000000)
        onProgress("Free AI [5/5]: AI Horde (Anonymous)...")
        tryAiHordeAnonymous(basePrompt, onProgress)
            .onSuccess { return@withContext Result.success(it) }
            .onFailure { errors.add("AI Horde: ${it.message}") }

        val summary = errors.joinToString("\n") { "• $it" }
        Result.failure(
            IOException(
                "Semua provider AI Gratis sedang sibuk/gagal:\n$summary\n\nTambahkan token gratis Cloudflare/Hugging Face di Pengaturan untuk prioritas lebih stabil."
            )
        )
    }

    suspend fun generateMotionVideoFree(
        context: Context,
        sourceBitmap: Bitmap,
        motionPrompt: String,
        config: FreeConfig,
        onProgress: (String) -> Unit = {}
    ): Result<GeminiVideoResult> = withContext(Dispatchers.IO) {
        if (config.hfToken.isNullOrBlank()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Video bergerak AI gratis membutuhkan Token Hugging Face (hf_...) di tab Pengaturan, atau alihkan mode ke AI Berbayar (Gemini API)."
                )
            )
        }

        val jpegBytes = bitmapToJpegBytes(sourceBitmap, maxDim = 768)
        val base64Image = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val errors = mutableListOf<String>()

        for (model in HF_VIDEO_MODELS) {
            onProgress("Free Video AI: Hugging Face ($model)...")
            val url = "https://router.huggingface.co/hf-inference/models/$model"
            val payload = JSONObject()
                .put("inputs", base64Image)
                .put(
                    "parameters",
                    JSONObject().put("prompt", motionPrompt.trim())
                )

            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header("Authorization", "Bearer ${config.hfToken.trim()}")
                .header("Accept", "video/mp4")
                .build()

            try {
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        val errBody = resp.body?.string().orEmpty()
                        errors.add("$model: HTTP ${resp.code} ${extractShortError(errBody)}")
                        return@use
                    }
                    val bytes = resp.body?.bytes()
                    if (bytes != null && bytes.size > 1024) {
                        val file = File(context.cacheDir, "imagic_tmp_motion_free_${System.currentTimeMillis()}.mp4")
                        FileOutputStream(file).use { it.write(bytes) }
                        return@withContext Result.success(
                            GeminiVideoResult(videoFile = file, modelUsed = "HF Free • $model")
                        )
                    } else {
                        errors.add("$model: Respons video kosong.")
                    }
                }
            } catch (_: UnknownHostException) {
                return@withContext Result.failure(IOException("Perangkat offline."))
            } catch (_: SocketTimeoutException) {
                errors.add("$model: Timeout.")
            } catch (_: IOException) {
                errors.add("$model: Kesalahan jaringan.")
            }
        }

        val summary = errors.joinToString("\n") { "• $it" }
        Result.failure(
            IOException(
                "Free Video AI gagal:\n$summary\n\nCatatan: Video bergerak AI gratis sering antre/dibatasi. Untuk hasil cepat & stabil, gunakan mode AI Berbayar."
            )
        )
    }

    private fun tryCloudflareWorkersAi(
        workerUrl: String,
        apiKey: String?,
        prompt: String,
        sourceBitmap: Bitmap
    ): Result<GeminiImageResult> {
        val jpegBytes = bitmapToJpegBytes(sourceBitmap, maxDim = 768)
        val payload = JSONObject()
            .put("prompt", prompt)
            .put("image", Base64.encodeToString(jpegBytes, Base64.NO_WRAP))

        val builder = Request.Builder()
            .url(workerUrl)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))

        if (!apiKey.isNullOrBlank()) {
            builder.header("Authorization", "Bearer ${apiKey.trim()}")
        }

        return try {
            client.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@use Result.failure(IOException("HTTP ${resp.code}"))
                }
                val contentType = resp.header("Content-Type").orEmpty()
                val bitmap: Bitmap? = if (contentType.contains("application/json")) {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val b64 = json.optString("image").ifBlank {
                        json.optJSONObject("result")?.optString("image").orEmpty()
                    }
                    if (b64.isNotBlank()) {
                        val decoded = Base64.decode(b64, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
                    } else null
                } else {
                    val bytes = resp.body?.bytes()
                    if (bytes != null && bytes.isNotEmpty()) {
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    } else null
                }

                if (bitmap != null) {
                    Result.success(
                        GeminiImageResult(
                            bitmap = bitmap,
                            modelUsed = "Free • Cloudflare Workers AI",
                            caption = "Dibuat dengan kuota gratis Cloudflare Workers AI (FLUX/SDXL)."
                        )
                    )
                } else {
                    Result.failure(IOException("Respons tidak berisi gambar valid."))
                }
            }
        } catch (_: UnknownHostException) {
            Result.failure(IOException("Offline."))
        } catch (_: SocketTimeoutException) {
            Result.failure(IOException("Timeout."))
        } catch (_: Exception) {
            Result.failure(IOException("Gagal terhubung ke Worker."))
        }
    }

    private fun tryHuggingFaceImage(
        token: String,
        model: String,
        prompt: String
    ): Result<GeminiImageResult> {
        val url = "https://router.huggingface.co/hf-inference/models/$model"
        val payload = JSONObject().put("inputs", prompt)

        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .header("Authorization", "Bearer ${token.trim()}")
            .header("Accept", "image/png")
            .build()

        return try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@use Result.failure(IOException("HTTP ${resp.code}"))
                }
                val bytes = resp.body?.bytes()
                val bitmap = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                if (bitmap != null) {
                    Result.success(
                        GeminiImageResult(
                            bitmap = bitmap,
                            modelUsed = "Free • HF ($model)",
                            caption = "Dibuat lewat kredit gratis Hugging Face."
                        )
                    )
                } else {
                    Result.failure(IOException("Respons bukan gambar valid."))
                }
            }
        } catch (_: UnknownHostException) {
            Result.failure(IOException("Offline."))
        } catch (_: SocketTimeoutException) {
            Result.failure(IOException("Timeout."))
        } catch (_: Exception) {
            Result.failure(IOException("Kesalahan jaringan."))
        }
    }

    private fun tryPollinationsKeyed(
        apiKey: String,
        prompt: String
    ): Result<GeminiImageResult> {
        val encoded = URLEncoder.encode(prompt.take(350), "UTF-8")
        val url = "https://gen.pollinations.ai/image/$encoded?model=zimage&width=768&height=768&nologo=true"
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .build()

        return executeSimpleImageGet(
            request = request,
            label = "Free • Pollinations.ai (Keyed)",
            caption = "Dibuat lewat Pollinations.ai API."
        )
    }

    private fun tryPollinationsNoKey(prompt: String): Result<GeminiImageResult> {
        val encoded = URLEncoder.encode(prompt.take(300), "UTF-8")
        val seed = (System.currentTimeMillis() % 100_000).toInt()
        val url = "https://image.pollinations.ai/prompt/$encoded?width=768&height=768&nologo=true&enhance=true&seed=$seed"
        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        return executeSimpleImageGet(
            request = request,
            label = "Free • Pollinations.ai (No-Key)",
            caption = "Dibuat tanpa API key via Pollinations.ai."
        )
    }

    private suspend fun tryAiHordeAnonymous(
        prompt: String,
        onProgress: (String) -> Unit
    ): Result<GeminiImageResult> {
        val payload = JSONObject()
            .put("prompt", prompt.take(300))
            .put(
                "params",
                JSONObject()
                    .put("width", 512)
                    .put("height", 512)
                    .put("steps", 20)
                    .put("n", 1)
            )
            .put("nsfw", false)
            .put("r2", true)

        val request = Request.Builder()
            .url("https://aihorde.net/api/v2/generate/async")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .header("apikey", "0000000000")
            .header("Client-Agent", "ImagicAndroid:1.3.0:community")
            .build()

        val id: String = try {
            client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return Result.failure(IOException("HTTP ${resp.code}"))
                }
                JSONObject(body).optString("id").takeIf { it.isNotBlank() }
                    ?: return Result.failure(IOException("Job ID kosong."))
            }
        } catch (_: Exception) {
            return Result.failure(IOException("Gagal mengirim job ke AI Horde."))
        }

        // Poll briefly (max ~36s so user isn't stuck waiting 25 minutes on anonymous queue)
        for (attempt in 1..6) {
            delay(6_000)
            onProgress("Free AI [5/5]: AI Horde antre (${attempt * 6}s)...")
            val checkReq = Request.Builder()
                .url("https://aihorde.net/api/v2/generate/check/$id")
                .get()
                .build()

            val done = runCatching {
                client.newCall(checkReq).execute().use { resp ->
                    if (!resp.isSuccessful) false
                    else JSONObject(resp.body?.string().orEmpty()).optBoolean("done", false)
                }
            }.getOrDefault(false)

            if (done) {
                val statusReq = Request.Builder()
                    .url("https://aihorde.net/api/v2/generate/status/$id")
                    .get()
                    .build()
                val imgUrlOrB64 = runCatching {
                    client.newCall(statusReq).execute().use { resp ->
                        val json = JSONObject(resp.body?.string().orEmpty())
                        json.optJSONArray("generations")
                            ?.optJSONObject(0)
                            ?.optString("img")
                    }
                }.getOrNull()

                if (!imgUrlOrB64.isNullOrBlank()) {
                    val bitmap = if (imgUrlOrB64.startsWith("https://")) {
                        client.newCall(Request.Builder().url(imgUrlOrB64).get().build()).execute().use { r ->
                            r.body?.bytes()?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                        }
                    } else {
                        val decoded = Base64.decode(imgUrlOrB64, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
                    }
                    if (bitmap != null) {
                        return Result.success(
                            GeminiImageResult(
                                bitmap = bitmap,
                                modelUsed = "Free • AI Horde (Anonymous)",
                                caption = "Dibuat lewat antrean gratis AI Horde."
                            )
                        )
                    }
                }
                break
            }
        }
        return Result.failure(IOException("Antrean gratis sedang penuh (timeout)."))
    }

    private fun executeSimpleImageGet(
        request: Request,
        label: String,
        caption: String
    ): Result<GeminiImageResult> {
        return try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val msg = when (resp.code) {
                        401 -> "Key diperlukan / tidak valid (HTTP 401)."
                        402, 429 -> "Batas gratis tercapai (HTTP ${resp.code})."
                        503 -> "Server sibuk (HTTP 503)."
                        else -> "HTTP ${resp.code}"
                    }
                    return@use Result.failure(IOException(msg))
                }
                val bytes = resp.body?.bytes()
                val bitmap = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                if (bitmap != null) {
                    Result.success(
                        GeminiImageResult(
                            bitmap = bitmap,
                            modelUsed = label,
                            caption = caption
                        )
                    )
                } else {
                    Result.failure(IOException("Respons bukan gambar valid."))
                }
            }
        } catch (_: UnknownHostException) {
            Result.failure(IOException("Offline."))
        } catch (_: SocketTimeoutException) {
            Result.failure(IOException("Timeout."))
        } catch (_: Exception) {
            Result.failure(IOException("Kesalahan jaringan."))
        }
    }

    private fun buildPhotorealisticPrompt(subjectDescription: String): String {
        return "Ultra hyper-realistic photograph of $subjectDescription, natural textures, physically accurate lighting, crisp focus, rich authentic colors, realistic shadows, no cartoon, no sketch lines, no phone UI, no watermark"
    }

    private fun bitmapToJpegBytes(bitmap: Bitmap, maxDim: Int): ByteArray {
        val longest = maxOf(bitmap.width, bitmap.height)
        val scaled = if (longest > maxDim) {
            val ratio = maxDim.toFloat() / longest.toFloat()
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(1),
                (bitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else bitmap

        val stream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, stream)
        if (scaled !== bitmap) scaled.recycle()
        return stream.toByteArray()
    }

    private fun extractShortError(body: String): String {
        return runCatching {
            JSONObject(body).optString("error").take(80)
        }.getOrDefault("")
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val HF_IMAGE_MODELS = listOf(
            "black-forest-labs/FLUX.1-schnell",
            "stabilityai/stable-diffusion-xl-base-1.0"
        )
        private val HF_VIDEO_MODELS = listOf(
            "Lightricks/LTX-Video",
            "stabilityai/stable-video-diffusion-img2vid-xt"
        )
    }
}
