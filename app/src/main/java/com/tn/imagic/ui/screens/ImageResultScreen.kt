package com.tn.imagic.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tn.imagic.data.ImagicUiState
import com.tn.imagic.data.MotionPreset
import com.tn.imagic.ui.components.BeforeAfterSlider
import com.tn.imagic.ui.theme.ImagicColors

@Composable
fun ImageResultScreen(
    uiState: ImagicUiState,
    onCustomSubjectPromptChanged: (String) -> Unit,
    onMotionPresetSelected: (MotionPreset) -> Unit,
    onRetryImage: () -> Unit,
    onDownloadImage: () -> Unit,
    onProceedToMotion: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val beforeBitmap = uiState.sourceBitmap
    val afterBitmap = uiState.generatedBitmap

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // AI status header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ImagicColors.SurfaceCard)
                .border(
                    1.dp,
                    when {
                        afterBitmap != null -> ImagicColors.EmeraldLight.copy(alpha = 0.7f)
                        uiState.imageError != null -> ImagicColors.Danger.copy(alpha = 0.7f)
                        else -> ImagicColors.Gold.copy(alpha = 0.65f)
                    },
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
                    imageVector = if (uiState.imageError != null) Icons.Rounded.ErrorOutline
                    else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = when {
                        afterBitmap != null -> ImagicColors.EmeraldLight
                        uiState.imageError != null -> ImagicColors.Danger
                        else -> ImagicColors.GoldLight
                    },
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = when {
                            uiState.isGeneratingImage -> uiState.processingMessage.ifBlank { "Membuat image hyper-realistik..." }
                            afterBitmap != null -> "Hyper-Realistic AI • ${uiState.generatedImageModel ?: "Gemini"}"
                            uiState.imageError != null -> "Gagal Generate Hyper-Realistic AI"
                            else -> "Siap dibuatkan gambar hyper-realistik"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ImagicColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!uiState.aiCaption.isNullOrBlank()) {
                        Text(
                            text = uiState.aiCaption,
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

        // Main preview area: Before/After when real AI image exists, clear Error/Loading state otherwise
        if (uiState.isGeneratingImage) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ImagicColors.NavyBlue)
                    .border(1.dp, ImagicColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = ImagicColors.GoldLight,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = uiState.processingMessage.ifBlank { "Membuat image hyper-realistik..." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = ImagicColors.GoldLight
                    )
                }
            }
        } else if (beforeBitmap != null && afterBitmap != null) {
            BeforeAfterSlider(
                beforeBitmap = beforeBitmap,
                afterBitmap = afterBitmap
            )
        } else {
            // Show original photo + explicit error card (NO fake color filter fallback!)
            if (beforeBitmap != null) {
                Image(
                    bitmap = remember(beforeBitmap) { beforeBitmap.asImageBitmap() },
                    contentDescription = "Foto asli hasil scan",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, ImagicColors.OutlineSubtle, RoundedCornerShape(18.dp))
                )
            }
            if (!uiState.imageError.isNullOrBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ImagicColors.DangerContainer.copy(alpha = 0.72f))
                        .border(1.dp, ImagicColors.Danger.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Error Gemini Image AI",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFCA5A5)
                    )
                    Text(
                        text = uiState.imageError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ImagicColors.TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRetryImage,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ImagicColors.Gold,
                                contentColor = Color(0xFF1F1400)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Coba Lagi", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onOpenSettings,
                            border = BorderStroke(1.dp, ImagicColors.EmeraldLight),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ImagicColors.EmeraldLight),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pengaturan")
                        }
                    }
                }
            }
        }

        // Editable Subject Description (for Free AI text-to-image accuracy)
        if (uiState.aiTierMode == com.tn.imagic.data.AiTierMode.FREE) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ImagicColors.SurfaceCard)
                    .border(1.dp, ImagicColors.Emerald.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Deskripsi Objek (Mode AI Gratis)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = ImagicColors.EmeraldLight
                )
                OutlinedTextField(
                    value = uiState.customSubjectPrompt,
                    onValueChange = onCustomSubjectPromptChanged,
                    placeholder = {
                        Text("Mis: ancient stone temple carving of a person riding a bicycle")
                    },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ImagicColors.EmeraldLight,
                        unfocusedBorderColor = ImagicColors.OutlineSubtle,
                        focusedTextColor = ImagicColors.TextPrimary,
                        unfocusedTextColor = ImagicColors.TextPrimary,
                        focusedContainerColor = ImagicColors.DeepNavy,
                        unfocusedContainerColor = ImagicColors.DeepNavy
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = onRetryImage,
                    enabled = !uiState.isGeneratingImage && beforeBitmap != null,
                    border = BorderStroke(1.dp, ImagicColors.GoldLight),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ImagicColors.GoldLight),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Buat Ulang Gambar dari Deskripsi", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Download Image (PNG) button — only enabled for genuine AI hyper-realistic image
        OutlinedButton(
            onClick = onDownloadImage,
            enabled = !uiState.isExportingImage && afterBitmap != null,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                1.2.dp,
                if (afterBitmap != null) ImagicColors.EmeraldLight else ImagicColors.OutlineSubtle
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = ImagicColors.CorporateDarkGreen.copy(alpha = 0.55f),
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
                    tint = if (afterBitmap != null) ImagicColors.EmeraldLight else ImagicColors.TextMuted,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Download Image (PNG)",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Prominent Gold-Bordered AI Motion CTA Card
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
                .border(1.8.dp, ImagicColors.Gold, RoundedCornerShape(16.dp))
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
                        text = "Gerakkan Gambar dengan AI!",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ImagicColors.GoldLight
                    )
                    Text(
                        text = "Pilih gaya gerakan nyata (Image-to-Video AI):",
                        style = MaterialTheme.typography.labelSmall,
                        color = ImagicColors.TextSecondary
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MotionPreset.entries.forEach { preset ->
                    val isSelected = uiState.selectedMotionPreset == preset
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
                            .clickable { onMotionPresetSelected(preset) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = preset.displayName,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) ImagicColors.GoldLight else ImagicColors.TextPrimary
                            )
                            Text(
                                text = preset.subtitle,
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
                    text = "Lanjut ke Motion AI (Video Bergerak)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}
