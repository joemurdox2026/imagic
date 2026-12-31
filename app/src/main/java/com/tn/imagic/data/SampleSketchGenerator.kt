package com.tn.imagic.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader

/**
 * Generates realistic hand-drawn sketch presets for quick testing without a camera.
 */
object SampleSketchGenerator {

    private const val WIDTH = 960
    private const val HEIGHT = 960

    fun createSketch(preset: SketchPreset): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Warm sketch paper background with subtle grain lines
        canvas.drawColor(Color.parseColor("#F5F2E8"))
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5E0D0")
            strokeWidth = 2f
        }
        var y = 60f
        while (y < HEIGHT) {
            canvas.drawLine(0f, y, WIDTH.toFloat(), y, gridPaint)
            y += 60f
        }

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2A2F36")
            style = Paint.Style.STROKE
            strokeWidth = 9f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val lightStroke = Paint(strokePaint).apply {
            color = Color.parseColor("#6B7280")
            strokeWidth = 5f
        }

        when (preset) {
            SketchPreset.COFFEE -> drawCoffeeSketch(canvas, strokePaint, lightStroke)
            SketchPreset.CAR -> drawCarSketch(canvas, strokePaint, lightStroke)
            SketchPreset.CAT -> drawCatSketch(canvas, strokePaint, lightStroke)
        }

        // Paper label stamp
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9CA3AF")
            textSize = 30f
            isFakeBoldText = true
        }
        canvas.drawText("SKETSA • ${preset.title.uppercase()}", 56f, HEIGHT - 54f, labelPaint)

        return bitmap
    }

    fun createEnhancedPreset(preset: SketchPreset): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        when (preset) {
            SketchPreset.COFFEE -> drawEnhancedCoffee(canvas)
            SketchPreset.CAR -> drawEnhancedCar(canvas)
            SketchPreset.CAT -> drawEnhancedCat(canvas)
        }
        return bitmap
    }

    private fun drawCoffeeSketch(canvas: Canvas, stroke: Paint, light: Paint) {
        // Saucer
        canvas.drawOval(RectF(170f, 650f, 790f, 765f), stroke)
        canvas.drawOval(RectF(230f, 670f, 730f, 735f), light)

        // Cup body
        val cupPath = Path().apply {
            moveTo(275f, 385f)
            lineTo(315f, 670f)
            quadTo(480f, 730f, 645f, 670f)
            lineTo(685f, 385f)
        }
        canvas.drawPath(cupPath, stroke)
        canvas.drawOval(RectF(275f, 345f, 685f, 425f), stroke)
        canvas.drawOval(RectF(300f, 360f, 660f, 412f), light)

        // Handle
        val handle = Path().apply {
            moveTo(676f, 440f)
            cubicTo(815f, 430f, 815f, 600f, 656f, 605f)
        }
        canvas.drawPath(handle, stroke)
        val innerHandle = Path().apply {
            moveTo(672f, 470f)
            cubicTo(765f, 465f, 765f, 570f, 659f, 575f)
        }
        canvas.drawPath(innerHandle, light)

        // Steam curls
        listOf(390f, 480f, 570f).forEachIndexed { idx, x ->
            val steam = Path().apply {
                moveTo(x, 315f)
                cubicTo(x - 36f, 255f, x + 36f, 200f, x - (idx % 2) * 18f, 130f)
            }
            canvas.drawPath(steam, light)
        }

        // Cross-hatching shade
        for (i in 0..7) {
            val sx = 325f + i * 24f
            canvas.drawLine(sx, 480f, sx - 18f, 640f, light)
        }
    }

    private fun drawCarSketch(canvas: Canvas, stroke: Paint, light: Paint) {
        // Road line
        canvas.drawLine(80f, 650f, 880f, 650f, light)

        // Body silhouette
        val body = Path().apply {
            moveTo(120f, 575f)
            lineTo(145f, 475f)
            quadTo(260f, 440f, 310f, 435f)
            quadTo(445f, 305f, 610f, 325f)
            quadTo(705f, 375f, 765f, 435f)
            quadTo(855f, 455f, 855f, 575f)
            close()
        }
        canvas.drawPath(body, stroke)

        // Window
        val window = Path().apply {
            moveTo(335f, 430f)
            quadTo(450f, 330f, 595f, 348f)
            lineTo(715f, 430f)
            close()
        }
        canvas.drawPath(window, light)
        canvas.drawLine(510f, 340f, 515f, 430f, light)

        // Wheels
        listOf(295f, 685f).forEach { cx ->
            canvas.drawCircle(cx, 585f, 74f, stroke)
            canvas.drawCircle(cx, 585f, 42f, light)
            canvas.drawCircle(cx, 585f, 12f, stroke)
        }

        // Speed lines
        canvas.drawLine(70f, 420f, 170f, 420f, light)
        canvas.drawLine(45f, 460f, 125f, 460f, light)
    }

    private fun drawCatSketch(canvas: Canvas, stroke: Paint, light: Paint) {
        // Tail
        val tail = Path().apply {
            moveTo(620f, 700f)
            cubicTo(780f, 680f, 810f, 490f, 725f, 430f)
        }
        canvas.drawPath(tail, stroke)

        // Body
        canvas.drawOval(RectF(315f, 490f, 645f, 770f), stroke)

        // Head
        canvas.drawCircle(480f, 375f, 155f, stroke)

        // Ears
        val leftEar = Path().apply {
            moveTo(355f, 290f)
            lineTo(320f, 165f)
            lineTo(435f, 240f)
        }
        val rightEar = Path().apply {
            moveTo(605f, 290f)
            lineTo(640f, 165f)
            lineTo(525f, 240f)
        }
        canvas.drawPath(leftEar, stroke)
        canvas.drawPath(rightEar, stroke)

        // Eyes & nose
        canvas.drawOval(RectF(405f, 345f, 445f, 385f), stroke)
        canvas.drawOval(RectF(515f, 345f, 555f, 385f), stroke)
        val nose = Path().apply {
            moveTo(465f, 405f)
            lineTo(495f, 405f)
            lineTo(480f, 428f)
            close()
        }
        canvas.drawPath(nose, stroke)

        // Whiskers
        canvas.drawLine(255f, 385f, 370f, 400f, light)
        canvas.drawLine(255f, 425f, 370f, 420f, light)
        canvas.drawLine(590f, 400f, 705f, 385f, light)
        canvas.drawLine(590f, 420f, 705f, 425f, light)
    }

    private fun drawEnhancedCoffee(canvas: Canvas) {
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                intArrayOf(
                    Color.parseColor("#0B1F3A"),
                    Color.parseColor("#0F3D2E"),
                    Color.parseColor("#1B2A24")
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bg)

        // Golden backlight glow
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                480f, 410f, 380f,
                intArrayOf(Color.parseColor("#99F59E0B"), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(480f, 410f, 380f, glow)

        // Table surface
        val table = Paint().apply {
            shader = LinearGradient(
                0f, 620f, 0f, HEIGHT.toFloat(),
                Color.parseColor("#1E293B"),
                Color.parseColor("#090D16"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 640f, WIDTH.toFloat(), HEIGHT.toFloat(), table)

        // Saucer
        val saucerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                170f, 650f, 790f, 765f,
                Color.parseColor("#FDE68A"),
                Color.parseColor("#92400E"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawOval(RectF(165f, 650f, 795f, 770f), saucerPaint)
        canvas.drawOval(
            RectF(230f, 668f, 730f, 735f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2A1D12") }
        )

        // Cup body
        val cupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                275f, 380f, 685f, 680f,
                intArrayOf(
                    Color.parseColor("#ECFDF5"),
                    Color.parseColor("#D1FAE5"),
                    Color.parseColor("#065F46")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val cupPath = Path().apply {
            moveTo(275f, 385f)
            lineTo(315f, 675f)
            quadTo(480f, 735f, 645f, 675f)
            lineTo(685f, 385f)
            close()
        }
        canvas.drawPath(cupPath, cupPaint)

        // Handle
        val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FCD34D")
            style = Paint.Style.STROKE
            strokeWidth = 26f
            strokeCap = Paint.Cap.ROUND
        }
        val handle = Path().apply {
            moveTo(676f, 445f)
            cubicTo(815f, 430f, 815f, 600f, 656f, 605f)
        }
        canvas.drawPath(handle, handlePaint)

        // Espresso rim & latte art
        canvas.drawOval(
            RectF(275f, 342f, 685f, 428f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEF3C7") }
        )
        canvas.drawOval(
            RectF(295f, 355f, 665f, 415f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#78350F") }
        )
        val foam = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFBEB") }
        canvas.drawCircle(460f, 384f, 26f, foam)
        canvas.drawCircle(500f, 384f, 26f, foam)
        val heartTip = Path().apply {
            moveTo(436f, 388f)
            lineTo(480f, 412f)
            lineTo(524f, 388f)
            close()
        }
        canvas.drawPath(heartTip, foam)

        // Golden steam ribbons
        val steamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#88FDE68A")
            style = Paint.Style.STROKE
            strokeWidth = 14f
            strokeCap = Paint.Cap.ROUND
        }
        listOf(395f, 480f, 565f).forEachIndexed { idx, x ->
            val p = Path().apply {
                moveTo(x, 315f)
                cubicTo(x - 36f, 250f, x + 36f, 195f, x - (idx % 2) * 16f, 120f)
            }
            canvas.drawPath(p, steamPaint)
        }
    }

    private fun drawEnhancedCar(canvas: Canvas) {
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, HEIGHT.toFloat(),
                intArrayOf(
                    Color.parseColor("#0B1F3A"),
                    Color.parseColor("#0F3D2E"),
                    Color.parseColor("#050A14")
                ),
                floatArrayOf(0f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bg)

        // Emerald/Gold horizon flare
        val flare = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                760f, 470f, 420f,
                intArrayOf(Color.parseColor("#8810B981"), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(760f, 470f, 420f, flare)

        // Asphalt reflection
        canvas.drawRect(
            0f, 645f, WIDTH.toFloat(), HEIGHT.toFloat(),
            Paint().apply { color = Color.parseColor("#090F1C") }
        )

        // Headlight beam
        val beam = Path().apply {
            moveTo(845f, 515f)
            lineTo(960f, 465f)
            lineTo(960f, 625f)
            lineTo(845f, 545f)
            close()
        }
        canvas.drawPath(
            beam,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    845f, 530f, 960f, 530f,
                    Color.parseColor("#CCFCD34D"),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
        )

        // Coupe body gradient
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                120f, 340f, 855f, 600f,
                intArrayOf(
                    Color.parseColor("#34D399"),
                    Color.parseColor("#059669"),
                    Color.parseColor("#0F3D2E")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val body = Path().apply {
            moveTo(120f, 575f)
            lineTo(145f, 475f)
            quadTo(260f, 440f, 310f, 435f)
            quadTo(445f, 305f, 610f, 325f)
            quadTo(705f, 375f, 765f, 435f)
            quadTo(855f, 455f, 855f, 575f)
            close()
        }
        canvas.drawPath(body, bodyPaint)

        // Glass cabin
        val window = Path().apply {
            moveTo(335f, 430f)
            quadTo(450f, 330f, 595f, 348f)
            lineTo(715f, 430f)
            close()
        }
        canvas.drawPath(
            window,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    335f, 330f, 715f, 430f,
                    Color.parseColor("#38BDF8"),
                    Color.parseColor("#0B1F3A"),
                    Shader.TileMode.CLAMP
                )
            }
        )

        // Gold trim stripe
        canvas.drawLine(
            160f, 520f, 835f, 515f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FCD34D")
                strokeWidth = 7f
                strokeCap = Paint.Cap.ROUND
            }
        )

        // Wheels
        listOf(295f, 685f).forEach { cx ->
            canvas.drawCircle(cx, 585f, 78f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111827") })
            canvas.drawCircle(cx, 585f, 46f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F59E0B") })
            canvas.drawCircle(cx, 585f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B1F3A") })
        }
    }

    private fun drawEnhancedCat(canvas: Canvas) {
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                intArrayOf(
                    Color.parseColor("#0B1F3A"),
                    Color.parseColor("#134E4A"),
                    Color.parseColor("#0F3D2E")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bg)

        // Halo glow
        canvas.drawCircle(
            480f, 420f, 360f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    480f, 420f, 360f,
                    intArrayOf(Color.parseColor("#88FCD34D"), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )

        val fur = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                300f, 220f, 660f, 770f,
                intArrayOf(
                    Color.parseColor("#FDE68A"),
                    Color.parseColor("#F59E0B"),
                    Color.parseColor("#B45309")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }

        // Tail
        val tail = Path().apply {
            moveTo(615f, 700f)
            cubicTo(780f, 680f, 810f, 490f, 725f, 430f)
        }
        canvas.drawPath(
            tail,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D97706")
                style = Paint.Style.STROKE
                strokeWidth = 34f
                strokeCap = Paint.Cap.ROUND
            }
        )

        // Body & head
        canvas.drawOval(RectF(315f, 490f, 645f, 770f), fur)
        canvas.drawCircle(480f, 375f, 155f, fur)

        // Ears
        val leftEar = Path().apply {
            moveTo(355f, 290f)
            lineTo(320f, 160f)
            lineTo(435f, 240f)
            close()
        }
        val rightEar = Path().apply {
            moveTo(605f, 290f)
            lineTo(640f, 160f)
            lineTo(525f, 240f)
            close()
        }
        canvas.drawPath(leftEar, fur)
        canvas.drawPath(rightEar, fur)

        // Emerald eyes
        val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#10B981") }
        val pupilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B1F3A") }
        val glintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

        listOf(425f, 535f).forEach { cx ->
            canvas.drawCircle(cx, 365f, 26f, eyePaint)
            canvas.drawCircle(cx, 365f, 13f, pupilPaint)
            canvas.drawCircle(cx - 8f, 357f, 6f, glintPaint)
        }

        // Nose & whiskers
        val nose = Path().apply {
            moveTo(465f, 405f)
            lineTo(495f, 405f)
            lineTo(480f, 428f)
            close()
        }
        canvas.drawPath(nose, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#7C2D12") })

        val whisker = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FEF3C7")
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(255f, 385f, 370f, 400f, whisker)
        canvas.drawLine(255f, 425f, 370f, 420f, whisker)
        canvas.drawLine(590f, 400f, 705f, 385f, whisker)
        canvas.drawLine(590f, 420f, 705f, 425f, whisker)
    }
}
