package com.tn.imagic.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.tn.imagic.ui.theme.ImagicColors

/**
 * Custom Imagic logo combining camera viewfinder corners, a four-point magic sparkle star,
 * and a centered play triangle with an Emerald-to-Gold gradient.
 */
@Composable
fun ImagicLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h) / 48f

        val gradient = Brush.linearGradient(
            colors = listOf(
                ImagicColors.Emerald,
                ImagicColors.EmeraldLight,
                ImagicColors.Gold,
                ImagicColors.GoldLight
            ),
            start = Offset(7f * s, 7f * s),
            end = Offset(41f * s, 41f * s)
        )

        val cornerStroke = Stroke(
            width = 3.2f * s,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        // Top-left viewfinder corner
        drawPath(
            path = Path().apply {
                moveTo(7f * s, 16f * s)
                lineTo(7f * s, 10f * s)
                quadraticTo(7f * s, 7f * s, 10f * s, 7f * s)
                lineTo(16f * s, 7f * s)
            },
            brush = gradient,
            style = cornerStroke
        )
        // Top-right viewfinder corner
        drawPath(
            path = Path().apply {
                moveTo(32f * s, 7f * s)
                lineTo(38f * s, 7f * s)
                quadraticTo(41f * s, 7f * s, 41f * s, 10f * s)
                lineTo(41f * s, 16f * s)
            },
            brush = gradient,
            style = cornerStroke
        )
        // Bottom-right viewfinder corner
        drawPath(
            path = Path().apply {
                moveTo(41f * s, 32f * s)
                lineTo(41f * s, 38f * s)
                quadraticTo(41f * s, 41f * s, 38f * s, 41f * s)
                lineTo(32f * s, 41f * s)
            },
            brush = gradient,
            style = cornerStroke
        )
        // Bottom-left viewfinder corner
        drawPath(
            path = Path().apply {
                moveTo(16f * s, 41f * s)
                lineTo(10f * s, 41f * s)
                quadraticTo(7f * s, 41f * s, 7f * s, 38f * s)
                lineTo(7f * s, 32f * s)
            },
            brush = gradient,
            style = cornerStroke
        )

        // 4-point magic sparkle star
        val starPath = Path().apply {
            moveTo(24f * s, 9f * s)
            lineTo(27.6f * s, 19.4f * s)
            lineTo(38f * s, 24f * s)
            lineTo(27.6f * s, 28.6f * s)
            lineTo(24f * s, 39f * s)
            lineTo(20.4f * s, 28.6f * s)
            lineTo(10f * s, 24f * s)
            lineTo(20.4f * s, 19.4f * s)
            close()
        }
        drawPath(path = starPath, brush = gradient)

        // Center play triangle
        val playPath = Path().apply {
            moveTo(21.8f * s, 19.5f * s)
            lineTo(29.2f * s, 24f * s)
            lineTo(21.8f * s, 28.5f * s)
            close()
        }
        drawPath(path = playPath, color = ImagicColors.NavyBlue)

        // Mini gold accent sparkle
        val miniSparkle = Path().apply {
            moveTo(34.5f * s, 11f * s)
            lineTo(35.5f * s, 13.5f * s)
            lineTo(38f * s, 14.5f * s)
            lineTo(35.5f * s, 15.5f * s)
            lineTo(34.5f * s, 18f * s)
            lineTo(33.5f * s, 15.5f * s)
            lineTo(31f * s, 14.5f * s)
            lineTo(33.5f * s, 13.5f * s)
            close()
        }
        drawPath(path = miniSparkle, color = ImagicColors.GoldLight)
    }
}
