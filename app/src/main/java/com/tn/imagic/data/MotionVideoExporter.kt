package com.tn.imagic.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders the Imagic short movie animation directly to an MP4 (H.264) file
 * using Android MediaCodec + MediaMuxer on a Canvas-locked input Surface,
 * then saves it via MediaStore and deletes the temporary cache file.
 */
object MotionVideoExporter {

    private const val VIDEO_WIDTH = 720
    private const val VIDEO_HEIGHT = 720
    private const val FRAME_RATE = 24
    private const val DURATION_SECONDS = 4
    private const val BIT_RATE = 2_500_000

    suspend fun exportMotionMp4(
        context: Context,
        bitmap: Bitmap,
        style: MotionStyle
    ): Result<String> = withContext(Dispatchers.Default) {
        val tempFile = File(context.cacheDir, "imagic_tmp_${System.currentTimeMillis()}.mp4")
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            val format = MediaFormat.createVideoFormat(
                MediaFormat.MIMETYPE_VIDEO_AVC,
                VIDEO_WIDTH,
                VIDEO_HEIGHT
            ).apply {
                setInteger(
                    MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
                )
                setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
                setInteger(MediaFormat.KEY_FRAME_RATE, FRAME_RATE)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()
            var trackIndex = -1
            val totalFrames = FRAME_RATE * DURATION_SECONDS

            val particleSeeds = List(22) { idx ->
                Triple(
                    (idx * 37 % 100) / 100f,
                    (idx * 53 % 100) / 100f,
                    3f + (idx % 4) * 2.2f
                )
            }

            for (frameIdx in 0 until totalFrames) {
                val progress = frameIdx.toFloat() / (totalFrames - 1).coerceAtLeast(1)
                val canvas = inputSurface.lockCanvas(null)
                try {
                    drawMotionFrame(canvas, bitmap, style, progress, particleSeeds)
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                val state = drainEncoder(encoder, muxer, bufferInfo, endOfStream = false, muxerStarted, trackIndex)
                muxerStarted = state.first
                trackIndex = state.second
            }

            encoder.signalEndOfInputStream()
            val finalState = drainEncoder(encoder, muxer, bufferInfo, endOfStream = true, muxerStarted, trackIndex)
            muxerStarted = finalState.first
            trackIndex = finalState.second

            if (trackIndex == -1 || !tempFile.exists() || tempFile.length() == 0L) {
                return@withContext Result.failure(Exception("Gagal merender frame video MP4."))
            }

            try {
                if (muxerStarted) muxer.stop()
            } catch (_: Exception) {
                // Ignore stop race
            }
            muxer.release()
            muxer = null
            encoder.stop()
            encoder.release()
            encoder = null

            MediaExportManager.saveVideoFile(context, tempFile)
        } catch (_: Exception) {
            if (tempFile.exists()) tempFile.delete()
            Result.failure(Exception("Ekspor MP4 tidak didukung di perangkat ini."))
        } finally {
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            if (tempFile.exists()) tempFile.delete()
        }
    }

    private fun drainEncoder(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        endOfStream: Boolean,
        initialStarted: Boolean,
        initialTrackIndex: Int
    ): Pair<Boolean, Int> {
        var started = initialStarted
        var trackIndex = initialTrackIndex
        while (true) {
            val status = encoder.dequeueOutputBuffer(bufferInfo, 10_000)
            when {
                status == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                }
                status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!started) {
                        trackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        started = true
                    }
                }
                status >= 0 -> {
                    val encodedData = encoder.getOutputBuffer(status)
                    if (encodedData != null && bufferInfo.size > 0 &&
                        (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                        started && trackIndex >= 0
                    ) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        runCatching {
                            muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                        }
                    }
                    encoder.releaseOutputBuffer(status, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
        return started to trackIndex
    }

    private fun drawMotionFrame(
        canvas: Canvas,
        bitmap: Bitmap,
        style: MotionStyle,
        progress: Float,
        particles: List<Triple<Float, Float, Float>>
    ) {
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()
        canvas.drawColor(Color.parseColor("#071628"))

        val scale: Float
        val translateX: Float
        val translateY: Float

        when (style) {
            MotionStyle.CINEMATIC_ZOOM -> {
                scale = 1.0f + 0.18f * progress
                translateX = 0f
                translateY = -14f * progress
            }
            MotionStyle.PAN_PARALLAX -> {
                scale = 1.18f
                translateX = (progress - 0.5f) * 86f
                translateY = sin(progress * PI).toFloat() * -18f
            }
            MotionStyle.FLOATING_PARTICLES -> {
                scale = 1.05f + 0.06f * sin(progress * PI).toFloat()
                translateX = cos(progress * 2 * PI).toFloat() * 14f
                translateY = sin(progress * 2 * PI).toFloat() * 10f
            }
        }

        canvas.save()
        canvas.translate(w / 2f + translateX, h / 2f + translateY)
        canvas.scale(scale, scale)
        val dst = Rect((-w / 2f).toInt(), (-h / 2f).toInt(), (w / 2f).toInt(), (h / 2f).toInt())
        canvas.drawBitmap(bitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.restore()

        // Golden floating particles
        val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val alphaBoost = if (style == MotionStyle.FLOATING_PARTICLES) 1.0f else 0.55f
        particles.forEachIndexed { idx, (seedX, seedY, radius) ->
            val px = ((seedX + progress * 0.12f * if (idx % 2 == 0) 1 else -1) % 1f + 1f) % 1f * w
            val py = ((seedY - progress * 0.22f) % 1f + 1f) % 1f * h
            val pulse = 0.45f + 0.55f * sin((progress * 4f + idx * 0.7f) * PI).toFloat().coerceAtLeast(0f)
            particlePaint.color = Color.argb(
                (170 * pulse * alphaBoost).toInt().coerceIn(0, 255),
                252, 211, 77
            )
            canvas.drawCircle(px, py, radius, particlePaint)
        }

        // Cinematic emerald-gold gradient vignette
        val overlay = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w / 2f, h / 2f, w * 0.72f,
                intArrayOf(Color.TRANSPARENT, Color.argb(115, 7, 22, 40)),
                floatArrayOf(0.58f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, overlay)

        // Subtle watermark pill
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, h - 56f, w, h,
                Color.argb(120, 15, 61, 46),
                Color.argb(140, 11, 31, 58),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, h - 56f, w, h, barPaint)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FCD34D")
            textSize = 22f
            isFakeBoldText = true
        }
        canvas.drawText("IMAGIC • ${style.displayName.uppercase()}", 28f, h - 20f, textPaint)
    }
}
