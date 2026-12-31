package com.tn.imagic.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.tn.imagic.ui.theme.ImagicColors
import kotlin.math.roundToInt

/**
 * Interactive Before/After comparison slider comparing the scanned sketch
 * (BEFORE) with the enhanced result (AFTER (IMAGE)).
 */
@Composable
fun BeforeAfterSlider(
    beforeBitmap: Bitmap,
    afterBitmap: Bitmap,
    modifier: Modifier = Modifier
) {
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    var containerWidthPx by remember { mutableIntStateOf(1) }

    val beforeImage = remember(beforeBitmap) { beforeBitmap.asImageBitmap() }
    val afterImage = remember(afterBitmap) { afterBitmap.asImageBitmap() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(290.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(ImagicColors.NavyBlue)
            .border(1.dp, ImagicColors.Emerald.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            .clipToBounds()
            .onSizeChanged { size ->
                containerWidthPx = size.width.coerceAtLeast(1)
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    splitFraction = (offset.x / containerWidthPx.toFloat()).coerceIn(0.06f, 0.94f)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    splitFraction =
                        (change.position.x / containerWidthPx.toFloat()).coerceIn(0.06f, 0.94f)
                }
            }
    ) {
        // AFTER (IMAGE) full background
        Image(
            bitmap = afterImage,
            contentDescription = "Hasil Image yang disempurnakan",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // BEFORE clipped on the left side
        Canvas(modifier = Modifier.fillMaxSize()) {
            val splitX = size.width * splitFraction
            clipRect(left = 0f, top = 0f, right = splitX, bottom = size.height) {
                drawImage(
                    image = beforeImage,
                    dstSize = androidx.compose.ui.unit.IntSize(
                        size.width.roundToInt(),
                        size.height.roundToInt()
                    )
                )
            }

            // Divider line
            drawLine(
                color = ImagicColors.GoldLight,
                start = Offset(splitX, 0f),
                end = Offset(splitX, size.height),
                strokeWidth = 5f
            )
        }

        // Draggable handle knob
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset {
                    IntOffset(
                        x = (containerWidthPx * splitFraction).roundToInt() - 20.dp.roundToPx(),
                        y = 0
                    )
                }
                .size(40.dp)
                .clip(CircleShape)
                .background(ImagicColors.Gold)
                .border(2.dp, ImagicColors.DeepNavy, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Code,
                contentDescription = "Geser Before After",
                tint = Color(0xFF1F1400),
                modifier = Modifier.size(20.dp)
            )
        }

        // BEFORE badge
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(50))
                .background(ImagicColors.DeepNavy.copy(alpha = 0.82f))
                .border(1.dp, ImagicColors.OutlineSubtle, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = "BEFORE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = ImagicColors.TextPrimary
            )
        }

        // AFTER (IMAGE) badge
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(50))
                .background(ImagicColors.CorporateDarkGreen.copy(alpha = 0.9f))
                .border(1.dp, ImagicColors.EmeraldLight, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = "AFTER (IMAGE)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = ImagicColors.EmeraldLight
            )
        }

        // Subtle hint at bottom center
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .width(170.dp)
                .clip(RoundedCornerShape(50))
                .background(ImagicColors.DeepNavy.copy(alpha = 0.72f))
                .padding(vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Geser untuk bandingkan",
                style = MaterialTheme.typography.labelSmall,
                color = ImagicColors.GoldLight
            )
        }
    }
}
