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
    // Neutral Matte Charcoal Surfaces
    val BgMain = Color(0xFF0B0E14)
    val BgCard = Color(0xFF131720)
    val BgCardElevated = Color(0xFF1A202C)
    val BgInner = Color(0xFF0E121A)
    val GlassBar = Color(0xE0151A24)
    val GlassMenu = Color(0xEE181E2B)
    val GlassRimTop = Color(0x26FFFFFF)
    val GlassRimBottom = Color(0x08FFFFFF)

    val Border = Color(0xFF232A3B)
    val BorderSubtle = Color(0xFF1B2130)
    val BorderHover = Color(0xFF323C52)
    val RingTrack = Color(0xFF202636)

    val TextMain = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFFCBD5E1)
    val TextMuted = Color(0xFF8896AB)

    // Strict 3-Color Harmonious Palette:
    // 1. Sky Cyan (Primary)
    val Primary = Color(0xFF38BDF8)
    val PrimaryLight = Color(0xFF7DD3FC)
    val PrimaryDark = Color(0xFF0284C7)

    // 2. Mint Teal (Secondary / Healthy)
    val Secondary = Color(0xFF2DD4BF)
    val SecondaryLight = Color(0xFF5EEAD4)
    val SecondaryDark = Color(0xFF0D9488)

    // 3. Coral Red (Danger / Alert)
    val Danger = Color(0xFFF87171)
    val DangerDark = Color(0xFFDC2626)

    // Aliases mapped strictly to the 3-color palette (prevents rainbow clutter)
    val Cyan = Primary
    val CyanLight = Primary
    val CyanDark = PrimaryDark
    val Teal = Secondary
    val Blue = PrimaryDark
    val BlueLight = Primary
    val Purple = Primary
    val PurpleLight = Primary
    val PurpleDark = PrimaryDark
    val Green = Secondary
    val GreenLight = Secondary
    val Amber = PrimaryLight
    val AmberLight = PrimaryLight
    val Red = DangerDark
    val RedLight = Danger
}

private val CleanDarkScheme = darkColorScheme(
    primary = CyberColors.Primary,
    onPrimary = Color(0xFF05131A),
    primaryContainer = Color(0xFF10283A),
    onPrimaryContainer = CyberColors.Primary,
    secondary = CyberColors.Secondary,
    onSecondary = Color(0xFF051A17),
    secondaryContainer = Color(0xFF0F2B28),
    onSecondaryContainer = CyberColors.Secondary,
    tertiary = CyberColors.Secondary,
    onTertiary = Color(0xFF051A17),
    background = CyberColors.BgMain,
    onBackground = CyberColors.TextMain,
    surface = CyberColors.BgCard,
    onSurface = CyberColors.TextMain,
    surfaceVariant = CyberColors.BgInner,
    onSurfaceVariant = CyberColors.TextMuted,
    outline = CyberColors.Border,
    outlineVariant = CyberColors.BorderSubtle,
    error = CyberColors.Danger,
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
        colorScheme = CleanDarkScheme,
        typography = ProTypography,
        content = content
    )
}
