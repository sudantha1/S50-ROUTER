package com.zlt.s50pro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object CyberColors {
    val BgMain = Color(0xFF090D16)
    val BgCard = Color(0xFF111827)
    val BgCardElevated = Color(0xFF161F30)
    val BgInner = Color(0xFF0C1220)
    val Border = Color(0xFF1E293B)
    val BorderSubtle = Color(0xFF172033)
    val BorderHover = Color(0xFF334155)

    val TextMain = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFFCBD5E1)
    val TextMuted = Color(0xFF8B9AB0)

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
    onPrimary = Color(0xFF06131A),
    secondary = CyberColors.Purple,
    onSecondary = Color.White,
    tertiary = CyberColors.Green,
    background = CyberColors.BgMain,
    onBackground = CyberColors.TextMain,
    surface = CyberColors.BgCard,
    onSurface = CyberColors.TextMain,
    surfaceVariant = CyberColors.BgInner,
    onSurfaceVariant = CyberColors.TextMuted,
    outline = CyberColors.Border,
    error = CyberColors.Red
)

@Composable
fun ZltS50ProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkCyberScheme,
        content = content
    )
}
