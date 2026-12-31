package com.tn.imagic.ui.screens

import android.net.Uri
import android.widget.VideoView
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
import androidx.compose.material.icons.rounded.Movie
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.tn.imagic.data.ImagicUiState
import com.tn.imagic.data.MotionPreset
import com.tn.imagic.ui.theme.ImagicColors

@Composable
fun MotionStudioScreen(
    uiState: ImagicUiState,
    onMotionPresetSelected: (MotionPreset) -> Unit,
    onCustomPromptChanged: (String) -> Unit,
    onGenerateMotion: () -> Unit,
    onDownloadVideo: () -> Unit,
    onDownloadImage: () -> Unit,
    onOpenSettings: () -> Unit,
    onBackToScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val startBitmap = uiState.generatedBitmap ?: uiState.sourceBitmap
    val videoFile = uiState.generatedVideoFile?.takeIf { it.exists() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Real AI Video Player Stage (VideoView looping real generated MP4 — NOT Canvas pan/zoom!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ImagicColors.DeepNavy)
                .border(
                    width = 1.6.dp,
                    color = if (videoFile != null) ImagicColors.Gold else ImagicColors.OutlineSubtle,
                    shape = RoundedCornerShape(18.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                uiState.isGeneratingVideo -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(20.dp)
                    ) {
                        CircularProgressIndicator(
                            color = ImagicColors.GoldLight,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = uiState.processingMessage.ifBlank { "AI sedang merender video bergerak..." },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ImagicColors.GoldLight
                        )
                        Text(
                            text = "Proses video AI (Veo/Omni) biasanya memakan waktu 20–90 detik.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ImagicColors.TextMuted
                        )
                    }
                }

                videoFile != null -> {
                    AndroidView(
                        factory = { context ->
                            VideoView(context).apply {
                                setVideoURI(Uri.fromFile(videoFile))
                                setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    mp.start()
                                }
                            }
                        },
                        update = { view ->
                            val targetUri = Uri.fromFile(videoFile)
                            if (view.tag != targetUri.toString()) {
                                view.tag = targetUri.toString()
                                view.setVideoURI(targetUri)
                                view.setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    mp.start()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(ImagicColors.DeepNavy.copy(alpha = 0.85f))
                            .border(1.dp, ImagicColors.Gold.copy(alpha = 0.7f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "MOTION AI • ${uiState.generatedVideoModel ?: "MP4"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ImagicColors.GoldLight
                        )
                    }
                }

                startBitmap != null -> {
                    Image(
                        bitmap = remember(startBitmap) { startBitmap.asImageBitmap() },
                        contentDescription = "Frame awal untuk Motion AI",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(ImagicColors.DeepNavy.copy(alpha = 0.86f))
                            .border(1.dp, ImagicColors.Emerald.copy(alpha = 0.6f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Frame awal siap — tekan Generate Motion AI",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ImagicColors.EmeraldLight
                        )
                    }
                }

                else -> {
                    Text(
                        text = "Belum ada gambar untuk dijadikan video bergerak.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ImagicColors.TextMuted
                    )
                }
            }
        }

        // Explicit Error Card if Video AI fails (NO fake Ken Burns fallback!)
        if (!uiState.videoError.isNullOrBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ImagicColors.DangerContainer.copy(alpha = 0.72f))
                    .border(1.dp, ImagicColors.Danger.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = Color(0xFFFCA5A5),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Error Motion AI",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFCA5A5)
                    )
                }
                Text(
                    text = uiState.videoError,
                    style = MaterialTheme.typography.labelSmall,
                    color = ImagicColors.TextPrimary
                )
                OutlinedButton(
                    onClick = onOpenSettings,
                    border = BorderStroke(1.dp, ImagicColors.EmeraldLight),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ImagicColors.EmeraldLight),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cek API Key & Model Video di Pengaturan")
                }
            }
        }

        // Motion preset selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MotionPreset.entries.forEach { preset ->
                val selected = uiState.selectedMotionPreset == preset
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
                        .clickable { onMotionPresetSelected(preset) }
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = preset.displayName,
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

        // Optional custom movement prompt
        OutlinedTextField(
            value = uiState.customMotionPrompt,
            onValueChange = onCustomPromptChanged,
            label = { Text("Instruksi gerakan tambahan (opsional)") },
            placeholder = { Text("Contoh: kucing berkedip, menggerakkan kepala & ekor") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ImagicColors.GoldLight,
                unfocusedBorderColor = ImagicColors.OutlineSubtle,
                focusedLabelColor = ImagicColors.GoldLight,
                unfocusedLabelColor = ImagicColors.TextMuted,
                focusedTextColor = ImagicColors.TextPrimary,
                unfocusedTextColor = ImagicColors.TextPrimary,
                focusedContainerColor = ImagicColors.SurfaceCard,
                unfocusedContainerColor = ImagicColors.SurfaceCard
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        // Primary CTA: Generate Motion AI (Video Bergerak)
        Button(
            onClick = onGenerateMotion,
            enabled = !uiState.isGeneratingVideo && startBitmap != null,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ImagicColors.Gold,
                contentColor = Color(0xFF1F1400)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (uiState.isGeneratingVideo) {
                CircularProgressIndicator(
                    color = Color(0xFF1F1400),
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Merender Video Bergerak...", fontWeight = FontWeight.Bold)
            } else {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (videoFile != null) "Generate Ulang Motion AI" else "Generate Motion AI (Video Bergerak)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
        }

        // Download Video (MP4)
        OutlinedButton(
            onClick = onDownloadVideo,
            enabled = !uiState.isExportingVideo && videoFile != null,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                1.2.dp,
                if (videoFile != null) ImagicColors.GoldLight else ImagicColors.OutlineSubtle
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = ImagicColors.GoldContainer.copy(alpha = 0.45f),
                contentColor = ImagicColors.GoldLight
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (uiState.isExportingVideo) "Menyimpan MP4..." else "Download Video (MP4)",
                fontWeight = FontWeight.Bold
            )
        }

        // Secondary row: Download Image (PNG) + Scan Ulang
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDownloadImage,
                enabled = !uiState.isExportingImage && uiState.generatedBitmap != null,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ImagicColors.EmeraldLight),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ImagicColors.CorporateDarkGreen.copy(alpha = 0.55f),
                    contentColor = ImagicColors.EmeraldLight
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Image (PNG)", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onBackToScan,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ImagicColors.OutlineSubtle),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ImagicColors.SurfaceCard,
                    contentColor = ImagicColors.TextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Scan Ulang", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}
