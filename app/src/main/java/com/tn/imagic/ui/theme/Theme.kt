package com.tn.imagic.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object ImagicColors {
    val DeepNavy = Color(0xFF071628)
    val NavyBlue = Color(0xFF0B1F3A)
    val CorporateDarkGreen = Color(0xFF0F3D2E)
    val SurfaceCard = Color(0xFF102840)
    val SurfaceElevated = Color(0xFF13334F)
    val Emerald = Color(0xFF10B981)
    val EmeraldLight = Color(0xFF34D399)
    val EmeraldContainer = Color(0xFF0E4A36)
    val Gold = Color(0xFFF59E0B)
    val GoldLight = Color(0xFFFCD34D)
    val GoldContainer = Color(0xFF3D2E0F)
    val TextPrimary = Color(0xFFF3F6FA)
    val TextSecondary = Color(0xFFA8BACD)
    val TextMuted = Color(0xFF7B93AC)
    val OutlineSubtle = Color(0xFF23415E)
    val Danger = Color(0xFFEF4444)
    val DangerContainer = Color(0xFF3F1D24)
}

private val ImagicDarkColorScheme = darkColorScheme(
    primary = ImagicColors.Emerald,
    onPrimary = Color(0xFF032318),
    primaryContainer = ImagicColors.EmeraldContainer,
    onPrimaryContainer = ImagicColors.EmeraldLight,
    secondary = ImagicColors.Gold,
    onSecondary = Color(0xFF241800),
    secondaryContainer = ImagicColors.GoldContainer,
    onSecondaryContainer = ImagicColors.GoldLight,
    background = ImagicColors.DeepNavy,
    onBackground = ImagicColors.TextPrimary,
    surface = ImagicColors.NavyBlue,
    onSurface = ImagicColors.TextPrimary,
    surfaceVariant = ImagicColors.SurfaceCard,
    onSurfaceVariant = ImagicColors.TextSecondary,
    outline = ImagicColors.OutlineSubtle,
    error = ImagicColors.Danger,
    onError = Color.White
)

private val ImagicTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        color = ImagicColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = ImagicColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = ImagicColors.TextSecondary
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun ImagicTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ImagicDarkColorScheme,
        typography = ImagicTypography,
        content = content
    )
}
