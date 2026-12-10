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
    val BgMain = Color(0xFF0A0E17)
    val BgCard = Color(0xFF121927)
    val BgCardElevated = Color(0xFF192235)
    val BgInner = Color(0xFF0D1320)
    val Border = Color(0xFF222E44)
    val BorderSubtle = Color(0xFF182235)
    val BorderHover = Color(0xFF334155)

    val TextMain = Color(0xFFF3F6FC)
    val TextSecondary = Color(0xFFCBD5E1)
    val TextMuted = Color(0xFF8A99B2)

    val Cyan = Color(0xFF22D3EE)
    val CyanDark = Color(0xFF0284C7)
    val Blue = Color(0xFF3B82F6)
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

private val DarkCyberScheme = darkColorScheme(
    primary = CyberColors.Cyan,
    onPrimary = Color(0xFF05131A),
    primaryContainer = Color(0xFF0E293B),
    onPrimaryContainer = CyberColors.Cyan,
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
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.2.sp,
        color = CyberColors.TextMain
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        color = CyberColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.4.sp,
        color = CyberColors.TextMuted
    )
)

@Composable
fun ZltS50ProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkCyberScheme,
        typography = ProTypography,
        content = content
    )
}
