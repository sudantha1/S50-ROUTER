package com.zlt.s50pro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object CyberColors {
    val BgMain = Color(0xFF0C0F15)
    val BgCard = Color(0xFF151923)
    val BgCardElevated = Color(0xFF1D2230)
    val BgInner = Color(0xFF10131C)
    val GlassTop = Color(0xCC11151F)
    val GlassBar = Color(0xDC161B26)
    val GlassRimTop = Color(0x28FFFFFF)
    val GlassRimBottom = Color(0x0AFFFFFF)

    val Border = Color(0xFF262D3F)
    val BorderSubtle = Color(0xFF1E2434)
    val BorderHover = Color(0xFF364059)
    val RingTrack = Color(0xFF23293A)

    val TextMain = Color(0xFFF4F7FD)
    val TextSecondary = Color(0xFFD1DAE8)
    val TextMuted = Color(0xFF8F9BB3)

    val Cyan = Color(0xFF06B6D4)
    val CyanLight = Color(0xFF22D3EE)
    val CyanDark = Color(0xFF0891B2)
    val Teal = Color(0xFF14B8A6)
    val Blue = Color(0xFF2563EB)
    val BlueLight = Color(0xFF60A5FA)
    val Purple = Color(0xFFA855F7)
    val PurpleLight = Color(0xFFC084FC)
    val PurpleDark = Color(0xFF7C3AED)
    val Green = Color(0xFF10B981)
    val GreenLight = Color(0xFF34D399)
    val Amber = Color(0xFFF59E0B)
    val AmberLight = Color(0xFFFBBF24)
    val Red = Color(0xFFEF4444)
    val RedLight = Color(0xFFF87171)
}

private val DarkMatteScheme = darkColorScheme(
    primary = CyberColors.CyanLight,
    onPrimary = Color(0xFF05131A),
    primaryContainer = Color(0xFF0E293B),
    onPrimaryContainer = CyberColors.CyanLight,
    secondary = CyberColors.Purple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF261742),
    onSecondaryContainer = CyberColors.PurpleLight,
    tertiary = CyberColors.Green,
    onTertiary = Color(0xFF051A13),
    background = CyberColors.BgMain,
    onBackground = CyberColors.TextMain,
    surface = CyberColors.BgCard,
    onSurface = CyberColors.TextMain,
    surfaceVariant = CyberColors.BgInner,
    onSurfaceVariant = CyberColors.TextMuted,
    outline = CyberColors.Border,
    outlineVariant = CyberColors.BorderSubtle,
    error = CyberColors.Red,
    onError = Color.White
)

private val ProTypography = Typography(
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.2.sp,
        color = CyberColors.TextMain
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        color = CyberColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.35.sp,
        color = CyberColors.TextMuted
    )
)

@Composable
fun ZltS50ProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkMatteScheme,
        typography = ProTypography,
        content = content
    )
}
