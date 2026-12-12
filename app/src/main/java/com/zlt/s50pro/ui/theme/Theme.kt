package com.zlt.s50pro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Flagship dark palette.
 * - OLED-friendly charcoal / slate surfaces
 * - Translucent 1dp borders (white at low alpha) so they adapt to any surface under them
 * - Four crisp accents: Cyan (primary), Emerald (secondary / healthy), Amber (warning), Violet (special)
 * - Coral red reserved for danger / destructive actions
 */
object CyberColors {
    // ---- Surfaces (OLED friendly) ----
    val BgMain = Color(0xFF07090D)
    val BgCard = Color(0xFF0F1319)
    val BgCardElevated = Color(0xFF161B24)
    val BgInner = Color(0xFF0A0D12)
    val GlassBar = Color(0xE6111620)
    val GlassMenu = Color(0xF0141A25)
    val GlassRimTop = Color(0x2EFFFFFF)
    val GlassRimBottom = Color(0x0AFFFFFF)

    // ---- Translucent hairlines ----
    val Border = Color(0x1FFFFFFF)
    val BorderSubtle = Color(0x12FFFFFF)
    val BorderHover = Color(0x33FFFFFF)
    val RingTrack = Color(0xFF1B212C)

    // ---- Text ----
    val TextMain = Color(0xFFF3F6FA)
    val TextSecondary = Color(0xFFC3CCD9)
    val TextMuted = Color(0xFF7F8A9C)

    // ---- 1. Cyan (primary) ----
    val Primary = Color(0xFF22D3EE)
    val PrimaryLight = Color(0xFF67E8F9)
    val PrimaryDark = Color(0xFF0891B2)

    // ---- 2. Emerald (secondary / healthy) ----
    val Secondary = Color(0xFF34D399)
    val SecondaryLight = Color(0xFF6EE7B7)
    val SecondaryDark = Color(0xFF059669)

    // ---- 3. Amber (warning / attention) ----
    val Warning = Color(0xFFFBBF24)
    val WarningLight = Color(0xFFFCD34D)
    val WarningDark = Color(0xFFD97706)

    // ---- 4. Violet (special / V2Ray / advanced) ----
    val Violet = Color(0xFFA78BFA)
    val VioletLight = Color(0xFFC4B5FD)
    val VioletDark = Color(0xFF7C3AED)

    // ---- Coral red (danger) ----
    val Danger = Color(0xFFF87171)
    val DangerDark = Color(0xFFDC2626)

    // ---- Aliases kept for source compatibility ----
    val Cyan = Primary
    val CyanLight = PrimaryLight
    val CyanDark = PrimaryDark
    val Teal = Secondary
    val Blue = PrimaryDark
    val BlueLight = Primary
    val Purple = Violet
    val PurpleLight = VioletLight
    val PurpleDark = VioletDark
    val Green = Secondary
    val GreenLight = SecondaryLight
    val Amber = Warning
    val AmberLight = WarningLight
    val Red = DangerDark
    val RedLight = Danger
}

/** Shared geometry so every screen uses the same radii and spacing rhythm. */
object ZltDims {
    val CardRadius = 20.dp
    val InnerRadius = 12.dp
    val PillRadius = 999.dp
    val ScreenGutter = 16.dp
    val CardGap = 14.dp
    val MinTouch = 48.dp
}

/** Apply to any numeric text: `style = ZltText.Tnum`. */
object ZltText {
    val Tnum = TextStyle(fontFeatureSettings = "tnum")
}

private val CleanDarkScheme = darkColorScheme(
    primary = CyberColors.Primary,
    onPrimary = Color(0xFF031317),
    primaryContainer = Color(0xFF0B2A33),
    onPrimaryContainer = CyberColors.PrimaryLight,
    secondary = CyberColors.Secondary,
    onSecondary = Color(0xFF03150F),
    secondaryContainer = Color(0xFF0C2B22),
    onSecondaryContainer = CyberColors.SecondaryLight,
    tertiary = CyberColors.Violet,
    onTertiary = Color(0xFF120A2B),
    tertiaryContainer = Color(0xFF241A45),
    onTertiaryContainer = CyberColors.VioletLight,
    background = CyberColors.BgMain,
    onBackground = CyberColors.TextMain,
    surface = CyberColors.BgCard,
    onSurface = CyberColors.TextMain,
    surfaceVariant = CyberColors.BgInner,
    onSurfaceVariant = CyberColors.TextMuted,
    surfaceTint = Color.Transparent,
    outline = Color(0xFF2B3342),
    outlineVariant = Color(0xFF1B212C),
    error = CyberColors.Danger,
    onError = Color.White
)

private const val TNUM = "tnum"

/**
 * Every style carries `tnum` (tabular figures). Because MaterialTheme provides bodyLarge as the
 * default LocalTextStyle, every Text() in the app gets aligned, non-jittering digits for free —
 * live speeds, SINR / RSRP / RSRQ / RSSI and counters will no longer wobble as values change.
 */
private val ProTypography = Typography(
    displayLarge = TextStyle(fontSize = 52.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = TNUM),
    displayMedium = TextStyle(fontSize = 42.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = TNUM),
    displaySmall = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = TNUM),
    headlineLarge = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = TNUM),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = TNUM),
    headlineSmall = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = TNUM),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = TNUM),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.2.sp,
        color = CyberColors.TextMain,
        fontFeatureSettings = TNUM
    ),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TNUM),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal,
        fontFeatureSettings = TNUM
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        color = CyberColors.TextSecondary,
        fontFeatureSettings = TNUM
    ),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = TNUM),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TNUM),
    labelMedium = TextStyle(
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.35.sp,
        color = CyberColors.TextMuted,
        fontFeatureSettings = TNUM
    ),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = TNUM)
)

/** Subtle top-lit card surface used by CyberCard and friends. */
val CyberCardBrush: Brush
    get() = Brush.verticalGradient(
        listOf(Color(0xFF131822), CyberColors.BgCard)
    )

@Composable
fun ZltS50ProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CleanDarkScheme,
        typography = ProTypography,
        content = content
    )
}
