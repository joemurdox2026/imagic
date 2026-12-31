package com.tn.imagic.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tn.imagic.ui.components.ImagicLogo
import com.tn.imagic.ui.theme.ImagicColors

private data class ImagicHomeCard(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    hasApiKey: Boolean,
    hasActiveImage: Boolean,
    onOpenCameraScan: () -> Unit,
    onPickGalleryUri: (android.net.Uri) -> Unit,
    onOpenImageStudio: () -> Unit,
    onOpenMotionStudio: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickGalleryUri(uri)
        }
    }

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            ImagicColors.CorporateDarkGreen.copy(alpha = 0.72f),
            ImagicColors.DeepNavy,
            ImagicColors.NavyBlue
        )
    )

    val cards = listOf(
        ImagicHomeCard(
            title = "Scan Realistic",
            subtitle = "Kamera live → buat gambar realistis AI",
            icon = Icons.Rounded.CenterFocusStrong,
            accentColor = ImagicColors.EmeraldLight,
            onClick = onOpenCameraScan
        ),
        ImagicHomeCard(
            title = "Upload Galeri",
            subtitle = "Pilih foto lewat Photo Picker sistem",
            icon = Icons.Rounded.PhotoLibrary,
            accentColor = ImagicColors.GoldLight,
            onClick = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        ),
        ImagicHomeCard(
            title = "Image Studio",
            subtitle = if (hasActiveImage) "Bandingkan Before/After & simpan PNG"
            else "Scan atau upload foto terlebih dahulu",
            icon = Icons.Rounded.AutoFixHigh,
            accentColor = ImagicColors.Emerald,
            onClick = onOpenImageStudio
        ),
        ImagicHomeCard(
            title = "Motion Studio",
            subtitle = if (hasActiveImage) "Buat Short Movie & ekspor MP4"
            else "Siapkan gambar untuk dijadikan video",
            icon = Icons.Rounded.MovieCreation,
            accentColor = ImagicColors.Gold,
            onClick = onOpenMotionStudio
        )
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Header mirroring whouare HomeScreen
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ImagicColors.DeepNavy.copy(alpha = 0.9f))
                        .border(1.dp, ImagicColors.Emerald.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                ) {
                    ImagicLogo(modifier = Modifier.size(34.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Imagic",
                        color = ImagicColors.TextPrimary,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp
                    )
                    Text(
                        text = "Image & Motion Studio",
                        color = ImagicColors.GoldLight.copy(alpha = 0.92f),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onOpenAbout,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(ImagicColors.SurfaceCard)
                        .border(1.dp, Color.White.copy(alpha = 0.09f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Tentang Imagic",
                        tint = ImagicColors.TextPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Box(contentAlignment = Alignment.TopEnd) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(ImagicColors.SurfaceCard)
                            .border(1.dp, Color.White.copy(alpha = 0.09f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Pengaturan AI",
                            tint = ImagicColors.TextPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp, end = 8.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (hasApiKey) ImagicColors.EmeraldLight else ImagicColors.Gold)
                            .border(1.5.dp, ImagicColors.DeepNavy, CircleShape)
                    )
                }
            }
        }

        // Welcome / Workflow Status Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            ImagicColors.Emerald.copy(alpha = 0.16f),
                            ImagicColors.Gold.copy(alpha = 0.14f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = ImagicColors.Gold.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(20.dp)
                )
                .clickable(onClick = onOpenCameraScan)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ImagicColors.DeepNavy.copy(alpha = 0.85f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.CenterFocusStrong,
                    contentDescription = null,
                    tint = ImagicColors.EmeraldLight,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Scan → Realistis → Motion",
                    color = ImagicColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (hasApiKey) {
                        "Gemini AI aktif. Ketuk Scan Realistic untuk mulai."
                    } else {
                        "Mode Lokal aktif. Atur Gemini API di Pengaturan untuk generasi realistis penuh."
                    },
                    color = ImagicColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }

        // 2x2 Menu Grid mirroring whouare HomeMenuCard
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            cards.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    rowItems.forEach { item ->
                        HomeMenuCard(
                            item = item,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Imagic v1.1.0 • Tidak ada gambar default. Semua proses dari foto Anda sendiri.",
            color = ImagicColors.TextMuted,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun HomeMenuCard(
    item: ImagicHomeCard,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(152.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(ImagicColors.SurfaceCard.copy(alpha = 0.94f))
            .border(
                width = 1.dp,
                color = item.accentColor.copy(alpha = 0.28f),
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(onClick = item.onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(item.accentColor.copy(alpha = 0.16f))
                .border(
                    width = 1.dp,
                    color = item.accentColor.copy(alpha = 0.34f),
                    shape = RoundedCornerShape(14.dp)
                )
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.title,
                tint = item.accentColor,
                modifier = Modifier.size(24.dp)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = item.title,
                color = ImagicColors.TextPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.subtitle,
                color = ImagicColors.TextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
