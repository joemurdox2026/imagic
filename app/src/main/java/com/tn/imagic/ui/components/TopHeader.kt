package com.tn.imagic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tn.imagic.data.AiEngineMode
import com.tn.imagic.ui.theme.ImagicColors

@Composable
fun TopHeader(
    activeEngine: AiEngineMode,
    hasApiKey: Boolean,
    isSettingsSelected: Boolean,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    listOf(
                        ImagicColors.CorporateDarkGreen.copy(alpha = 0.85f),
                        ImagicColors.NavyBlue.copy(alpha = 0.95f)
                    )
                )
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ImagicColors.DeepNavy.copy(alpha = 0.85f))
                    .border(
                        width = 1.dp,
                        color = ImagicColors.Emerald.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                ImagicLogo(modifier = Modifier.size(30.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Imagic",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.3.sp
                    ),
                    color = ImagicColors.TextPrimary
                )
                Text(
                    text = "Image & Motion",
                    style = MaterialTheme.typography.labelSmall,
                    color = ImagicColors.GoldLight.copy(alpha = 0.9f)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val isAiLive = activeEngine == AiEngineMode.GEMINI_API && hasApiKey
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (isAiLive) ImagicColors.GoldContainer
                        else ImagicColors.EmeraldContainer.copy(alpha = 0.7f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (isAiLive) ImagicColors.Gold else ImagicColors.Emerald.copy(alpha = 0.6f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onSettingsClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Status AI",
                    tint = if (isAiLive) ImagicColors.GoldLight else ImagicColors.EmeraldLight,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isAiLive) "Gemini" else "Lokal",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isAiLive) ImagicColors.GoldLight else ImagicColors.EmeraldLight
                )
            }

            IconButton(
                onClick = onAboutClick,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "Tentang Imagic",
                    tint = ImagicColors.TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSettingsSelected) ImagicColors.EmeraldContainer
                        else ImagicColors.DeepNavy.copy(alpha = 0.35f)
                    )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Pengaturan",
                    tint = if (isSettingsSelected) ImagicColors.EmeraldLight else ImagicColors.TextSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
