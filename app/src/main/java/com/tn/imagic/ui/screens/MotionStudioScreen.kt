package com.tn.imagic.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.tn.imagic.data.ImagicUiState
import com.tn.imagic.data.MotionStyle
import com.tn.imagic.ui.theme.ImagicColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun MotionStudioScreen(
    uiState: ImagicUiState,
    onMotionStyleSelected: (MotionStyle) -> Unit,
    onDownloadVideo: () -> Unit,
    onDownloadImage: () -> Unit,
    onBackToScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBitmap = uiState.enhancedBitmap ?: uiState.sourceBitmap
    var isPlaying by remember { mutableStateOf(true) }
    var frozenProgress by remember { mutableFloatStateOf(0.25f) }

    val transition = rememberInfiniteTransition(label = "imagic_motion")
    val animProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "motion_progress"
    )
    val progress = if (isPlaying) {
        frozenProgress = animProgress
        animProgress
    } else {
        frozenProgress
    }

    val particles = remember {
        List(24) { idx ->
            Triple(
                (idx * 37 % 100) / 100f,
                (idx * 53 % 100) / 100f,
                3f + (idx % 4) * 2.2f
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Short Movie Player Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(290.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ImagicColors.DeepNavy)
                .border(1.6.dp, ImagicColors.Gold.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                .clipToBounds()
        ) {
            if (activeBitmap != null) {
                val imageBitmap = remember(activeBitmap) { activeBitmap.asImageBitmap() }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    val scale: Float
                    val tx: Float
                    val ty: Float
                    when (uiState.selectedMotionStyle) {
                        MotionStyle.CINEMATIC_ZOOM -> {
                            scale = 1.0f + 0.18f * progress
                            tx = 0f
                            ty = -14f * progress
                        }
                        MotionStyle.PAN_PARALLAX -> {
                            scale = 1.18f
                            tx = (progress - 0.5f) * 80f
                            ty = sin(progress * PI).toFloat() * -16f
                        }
                        MotionStyle.FLOATING_PARTICLES -> {
                            scale = 1.05f + 0.06f * sin(progress * PI).toFloat()
                            tx = cos(progress * 2 * PI).toFloat() * 14f
                            ty = sin(progress * 2 * PI).toFloat() * 10f
                        }
                    }

                    withTransform({
                        translate(left = tx, top = ty)
                        scale(scaleX = scale, scaleY = scale, pivot = center)
                    }) {
                        drawImage(
                            image = imageBitmap,
                            dstSize = IntSize(w.roundToInt(), h.roundToInt())
                        )
                    }

                    // Golden light particles overlay
                    val boost = if (uiState.selectedMotionStyle == MotionStyle.FLOATING_PARTICLES) 1.0f else 0.55f
                    particles.forEachIndexed { idx, (seedX, seedY, radius) ->
                        val px = (((seedX + progress * 0.12f * if (idx % 2 == 0) 1f else -1f) % 1f) + 1f) % 1f * w
                        val py = (((seedY - progress * 0.24f) % 1f) + 1f) % 1f * h
                        val pulse = 0.4f + 0.6f * sin((progress * 4f + idx * 0.7f) * PI).toFloat().coerceAtLeast(0f)
                        drawCircle(
                            color = ImagicColors.GoldLight.copy(alpha = (0.72f * pulse * boost).coerceIn(0f, 1f)),
                            radius = radius,
                            center = Offset(px, py)
                        )
                    }

                    // Soft vignette
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, ImagicColors.DeepNavy.copy(alpha = 0.52f)),
                            center = center,
                            radius = maxOf(w, h) * 0.72f
                        )
                    )
                }
            }

            // Style badge
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ImagicColors.DeepNavy.copy(alpha = 0.82f))
                    .border(1.dp, ImagicColors.Gold.copy(alpha = 0.7f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "SHORT MOVIE • ${uiState.selectedMotionStyle.displayName.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ImagicColors.GoldLight
                )
            }

            // Playback controls bar
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, ImagicColors.DeepNavy.copy(alpha = 0.9f))
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = { isPlaying = !isPlaying },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ImagicColors.Gold)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Jeda" else "Putar",
                        tint = Color(0xFF1F1400),
                        modifier = Modifier.size(20.dp)
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = ImagicColors.GoldLight,
                    trackColor = ImagicColors.OutlineSubtle,
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                )
                Text(
                    text = "${(progress * 4f).roundToInt()}s / 4s",
                    style = MaterialTheme.typography.labelSmall,
                    color = ImagicColors.TextPrimary
                )
            }
        }

        // Quick style switcher pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MotionStyle.entries.forEach { style ->
                val selected = uiState.selectedMotionStyle == style
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) ImagicColors.GoldContainer else ImagicColors.SurfaceCard
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) ImagicColors.GoldLight else ImagicColors.OutlineSubtle,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onMotionStyleSelected(style) }
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = style.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) ImagicColors.GoldLight else ImagicColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Primary action: Download Short Movie (MP4/WebM)
        Button(
            onClick = onDownloadVideo,
            enabled = !uiState.isExportingVideo && activeBitmap != null,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ImagicColors.Gold,
                contentColor = Color(0xFF1F1400)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (uiState.isExportingVideo) {
                CircularProgressIndicator(
                    color = Color(0xFF1F1400),
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Merender Short Movie (MP4)...",
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Movie,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Download Short Movie (MP4/WebM)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
        }

        // Secondary action row: Download Image (PNG) + Scan Ulang
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDownloadImage,
                enabled = !uiState.isExportingImage && activeBitmap != null,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, ImagicColors.EmeraldLight),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ImagicColors.CorporateDarkGreen.copy(alpha = 0.55f),
                    contentColor = ImagicColors.EmeraldLight
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Image (PNG)",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onBackToScan,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, ImagicColors.OutlineSubtle),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ImagicColors.SurfaceCard,
                    contentColor = ImagicColors.TextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Scan Ulang",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}
