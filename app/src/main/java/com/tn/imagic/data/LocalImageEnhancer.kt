package com.tn.imagic.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader

/**
 * Applies cinematic studio enhancement locally (Offline / Simulation mode
 * or when Gemini API returns art direction or falls back).
 */
object LocalImageEnhancer {

    fun enhance(source: Bitmap, presetIfUsed: SketchPreset? = null): Bitmap {
        // For built-in sketch presets, produce the rich studio illustration directly.
        if (presetIfUsed != null) {
            val base = SampleSketchGenerator.createEnhancedPreset(presetIfUsed)
            return applyCinematicPolish(base)
        }

        // For camera captures or gallery uploads, apply studio color grading & emerald-gold lighting.
        val targetW = source.width.coerceAtMost(1280)
        val ratio = targetW.toFloat() / source.width.coerceAtLeast(1).toFloat()
        val targetH = (source.height * ratio).toInt().coerceAtLeast(1)

        val scaled = if (source.width != targetW) {
            Bitmap.createScaledBitmap(source, targetW, targetH, true)
        } else {
            source
        }

        val output = Bitmap.createBitmap(scaled.width, scaled.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val matrix = ColorMatrix().apply {
            setSaturation(1.28f)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.14f, 0f, 0f, 0f, 10f,
                        0f, 1.18f, 0f, 0f, 8f,
                        0f, 0f, 1.06f, 0f, -4f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(scaled, 0f, 0f, paint)

        if (scaled !== source) {
            scaled.recycle()
        }

        return applyCinematicPolish(output)
    }

    private fun applyCinematicPolish(bitmap: Bitmap): Bitmap {
        val result = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        val w = result.width.toFloat()
        val h = result.height.toFloat()

        // Subtle emerald-to-gold rim light overlay
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w, h,
                Color.argb(30, 16, 185, 129),
                Color.argb(34, 245, 158, 11),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, rimPaint)

        // Cinematic soft vignette
        val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w / 2f, h / 2f, maxOf(w, h) * 0.68f,
                intArrayOf(Color.TRANSPARENT, Color.argb(95, 7, 22, 40)),
                floatArrayOf(0.62f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, vignettePaint)

        return result
    }
}
