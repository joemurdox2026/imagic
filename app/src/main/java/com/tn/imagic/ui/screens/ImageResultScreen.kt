package com.tn.imagic.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tn.imagic.data.AiEngineMode
import com.tn.imagic.data.ImagicUiState
import com.tn.imagic.data.MotionStyle
import com.tn.imagic.ui.components.BeforeAfterSlider
import com.tn.imagic.ui.theme.ImagicColors

@Composable
fun ImageResultScreen(
    uiState: ImagicUiState,
    onMotionStyleSelected: (MotionStyle) -> Unit,
    onDownloadImage: () -> Unit,
    onProceedToMotion: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val beforeBitmap = uiState.sourceBitmap
    val afterBitmap = uiState.enhancedBitmap ?: beforeBitmap

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // AI engine status banner + optional shortcut to Settings
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ImagicColors.SurfaceCard)
                .border(
                    1.dp,
                    if (uiState.lastEngineUsed == AiEngineMode.GEMINI_API) ImagicColors.Gold.copy(alpha = 0.65f)
                    else ImagicColors.Emerald.copy(alpha = 0.45f),
                    RoundedCornerShape(12.dp)
                )
                .clickable(onClick = onOpenSettings)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = if (uiState.lastEngineUsed == AiEngineMode.GEMINI_API) ImagicColors.GoldLight
                    else ImagicColors.EmeraldLight,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = when {
                            uiState.lastUsedImageGen -> "Mode Realistis • Dibuat oleh Gemini AI"
                            uiState.lastEngineUsed == AiEngineMode.GEMINI_API -> "Mode Realistis • Dipandu Gemini AI"
                            uiState.lastUsedFallback -> "Fallback: Mode Realistis Lokal (Offline)"
                            else -> "Mode Realistis Lokal (Offline)"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ImagicColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!uiState.aiArtDirection.isNullOrBlank()) {
                        Text(
                            text = uiState.aiArtDirection,
                            style = MaterialTheme.typography.labelSmall,
                            color = ImagicColors.GoldLight,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "Pengaturan AI",
                tint = ImagicColors.TextMuted,
                modifier = Modifier.size(16.dp)
            )
        }

        // Before / After Interactive Slider
        if (beforeBitmap != null && afterBitmap != null) {
            BeforeAfterSlider(
                beforeBitmap = beforeBitmap,
                afterBitmap = afterBitmap
            )
        }

        // Download Image (PNG) button
        OutlinedButton(
            onClick = onDownloadImage,
            enabled = !uiState.isExportingImage && afterBitmap != null,
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.2.dp, ImagicColors.EmeraldLight),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = ImagicColors.CorporateDarkGreen.copy(alpha = 0.65f),
                contentColor = ImagicColors.TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            if (uiState.isExportingImage) {
                CircularProgressIndicator(
                    color = ImagicColors.EmeraldLight,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Menyimpan PNG...")
            } else {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = ImagicColors.EmeraldLight,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Download Image (PNG)",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Prominent Gold-Bordered Motion CTA Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ImagicColors.GoldContainer.copy(alpha = 0.85f),
                            ImagicColors.NavyBlue
                        )
                    )
                )
                .border(
                    width = 1.8.dp,
                    color = ImagicColors.Gold,
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.MovieCreation,
                    contentDescription = null,
                    tint = ImagicColors.GoldLight,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Hidupkan Gambar Ini!",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ImagicColors.GoldLight
                    )
                    Text(
                        text = "Pilih gaya animasi sinematik untuk Short Movie:",
                        style = MaterialTheme.typography.labelSmall,
                        color = ImagicColors.TextSecondary
                    )
                }
            }

            // Animation Style Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MotionStyle.entries.forEach { style ->
                    val isSelected = uiState.selectedMotionStyle == style
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) ImagicColors.Gold.copy(alpha = 0.2f)
                                else ImagicColors.DeepNavy.copy(alpha = 0.6f)
                            )
                            .border(
                                width = if (isSelected) 1.4.dp else 1.dp,
                                color = if (isSelected) ImagicColors.GoldLight
                                else ImagicColors.OutlineSubtle,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onMotionStyleSelected(style) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = style.displayName,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) ImagicColors.GoldLight else ImagicColors.TextPrimary
                            )
                            Text(
                                text = style.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = ImagicColors.TextMuted
                            )
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(ImagicColors.GoldLight)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onProceedToMotion,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ImagicColors.Gold,
                    contentColor = Color(0xFF1F1400)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MovieCreation,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Ya, Buat Motion / Short Movie",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}
