package com.zlt.s50pro.ui.components

import android.graphics.Paint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zlt.s50pro.data.AppTab
import com.zlt.s50pro.ui.theme.CyberColors
import kotlinx.coroutines.delay
import java.util.Locale

/* ==================== Scrollable Page Header with Telegram-Style Glass Search Button ==================== */

@Composable
fun ScrollPageHeader(
    title: String,
    subtitle: String,
    badgeText: String? = null,
    badgeColor: Color = CyberColors.Primary,
    onSearchClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 52.dp), // Keeps exact 8dp gap beside stationary top-right 3-dots circle
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    color = CyberColors.TextMain,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.3.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!badgeText.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(badgeColor.copy(alpha = 0.14f))
                            .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeText,
                            color = badgeColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                color = CyberColors.TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (onSearchClick != null) {
            Spacer(modifier = Modifier.width(8.dp))
            // Glass circular Search button — matches 3-dots style, scrolls smoothly with page
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                CyberColors.GlassBar.copy(alpha = 0.92f),
                                Color(0xE610141D)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.06f))
                        ),
                        shape = CircleShape
                    )
                    .clickable { onSearchClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = CyberColors.TextMain,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/* ==================== Floating Telegram-Style 3-Dots Glass Menu ==================== */

@Composable
fun FloatingGlassMenuOverlay(
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenReboot: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        if (expanded) {
            val scrimInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null
                    ) { expanded = false }
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 10.dp, end = 14.dp),
            horizontalAlignment = Alignment.End
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                CyberColors.GlassBar.copy(alpha = 0.92f),
                                Color(0xE610141D)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.06f))
                        ),
                        shape = CircleShape
                    )
                    .clickable { expanded = !expanded },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Menu",
                    tint = CyberColors.TextMain,
                    modifier = Modifier.size(23.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(140)) + scaleIn(
                    initialScale = 0.92f,
                    transformOrigin = TransformOrigin(1f, 0f),
                    animationSpec = tween(150)
                ),
                exit = fadeOut(tween(110)) + scaleOut(
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(1f, 0f),
                    animationSpec = tween(110)
                )
            ) {
                Column(
                    modifier = Modifier
                        .width(196.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    CyberColors.GlassMenu,
                                    Color(0xF5111622)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.06f))
                            ),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(vertical = 6.dp)
                ) {
                    GlassMenuActionRow("Refresh", Icons.Rounded.Refresh, CyberColors.TextMain) {
                        expanded = false
                        onRefresh()
                    }
                    GlassMenuActionRow("Settings", Icons.Rounded.Settings, CyberColors.TextMain) {
                        expanded = false
                        onOpenSettings()
                    }
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    GlassMenuActionRow("Reboot Router", Icons.Rounded.PowerSettingsNew, CyberColors.Danger) {
                        expanded = false
                        onOpenReboot()
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassMenuActionRow(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/* ==================== Telegram-Style Floating Curved Glass Bottom Bar ==================== */

@Composable
fun TelegramFloatingBottomBar(
    selectedTab: AppTab,
    unreadSms: Int,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(34.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CyberColors.GlassBar.copy(alpha = 0.90f),
                            Color(0xE610141E)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.White.copy(alpha = 0.05f)
                        )
                    ),
                    shape = RoundedCornerShape(34.dp)
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                val accent = CyberColors.Primary
                val icon = when (tab) {
                    AppTab.HOME -> Icons.Rounded.Dashboard
                    AppTab.NETWORK -> Icons.Rounded.Hub
                    AppTab.DEVICE -> Icons.Rounded.DeveloperBoard
                    AppTab.SMS -> Icons.Rounded.Sms
                    AppTab.V2RAY -> Icons.Rounded.VpnKey
                }

                val pillBg by animateColorAsState(
                    targetValue = if (selected) accent.copy(alpha = 0.18f) else Color.Transparent,
                    animationSpec = tween(140),
                    label = "pillBg"
                )
                val pillBorder by animateColorAsState(
                    targetValue = if (selected) accent.copy(alpha = 0.34f) else Color.Transparent,
                    animationSpec = tween(140),
                    label = "pillBorder"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (selected) accent else CyberColors.TextSecondary,
                    animationSpec = tween(140),
                    label = "fgColor"
                )

                val interaction = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(26.dp))
                        .background(pillBg)
                        .border(1.dp, pillBorder, RoundedCornerShape(26.dp))
                        .clickable(
                            interactionSource = interaction,
                            indication = null
                        ) { onSelectTab(tab) }
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (tab == AppTab.SMS && unreadSms > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = CyberColors.Primary,
                                    contentColor = Color(0xFF05131A)
                                ) {
                                    Text(
                                        text = if (unreadSms > 99) "99+" else "$unreadSms",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        ) {
                            Icon(icon, contentDescription = tab.label, tint = fgColor, modifier = Modifier.size(25.dp))
                        }
                    } else {
                        Icon(icon, contentDescription = tab.label, tint = fgColor, modifier = Modifier.size(25.dp))
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        color = fgColor,
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/* ==================== Matte Charcoal Containers & Clean 3-Color Controls ==================== */

@Composable
fun CyberCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CyberColors.Border,
    bgColor: Color = CyberColors.BgCard,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun SectionHeader(
    title: String,
    icon: ImageVector,
    iconTint: Color = CyberColors.Primary,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.13f))
                    .border(1.dp, iconTint.copy(alpha = 0.26f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                color = CyberColors.TextMain,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun GradientActionButton(
    text: String,
    icon: ImageVector? = null,
    colors: List<Color> = listOf(CyberColors.PrimaryDark, CyberColors.Primary),
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.horizontalGradient(colors))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Text(
                text = text,
                color = Color.White,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    dotColor: Color,
    textColor: Color = CyberColors.TextMain,
    bgColor: Color = CyberColors.BgCardElevated,
    borderColor: Color = CyberColors.Border
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.5.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = text,
            color = textColor,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/* ==================== Draw-Phase Animated Circular Ring Gauge ==================== */

@Composable
fun CircularRingGauge(
    label: String,
    valueText: String,
    unitText: String,
    progress: Float,
    ringColor: Color,
    modifier: Modifier = Modifier,
    topTitle: String? = null,
    topTitleColor: Color = CyberColors.TextSecondary,
    subText: String? = null,
    ringSize: Dp = 114.dp,
    strokeWidth: Dp = 8.dp
) {
    val animProgressState = animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "ringGaugeProgress"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (!topTitle.isNullOrBlank()) {
            Text(
                text = topTitle,
                color = topTitleColor,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        Box(
            modifier = Modifier.size(ringSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(ringSize)) {
                val p = animProgressState.value
                val strokePx = strokeWidth.toPx()
                val pad = strokePx / 2f + 2.dp.toPx()
                val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                val topLeft = Offset(pad, pad)

                drawArc(
                    color = CyberColors.RingTrack,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                val sweep = (p * 360f).coerceAtLeast(if (p > 0f) 4f else 0f)
                if (sweep > 0f) {
                    drawArc(
                        color = ringColor.copy(alpha = 0.18f),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx + 3.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                if (label.isNotEmpty()) {
                    Text(
                        text = label,
                        color = CyberColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        maxLines = 1
                    )
                }
                Text(
                    text = valueText,
                    color = CyberColors.TextMain,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = unitText,
                    color = CyberColors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
                if (!subText.isNullOrBlank()) {
                    Text(
                        text = subText,
                        color = ringColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
fun FilterChipPill(
    label: String,
    selected: Boolean,
    accent: Color = CyberColors.Primary,
    onClick: () -> Unit
) {
    val border = if (selected) accent.copy(alpha = 0.55f) else CyberColors.Border
    val bg = if (selected) accent.copy(alpha = 0.16f) else CyberColors.BgInner
    val txt = if (selected) accent else CyberColors.TextSecondary

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = txt,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/* ==================== Non-Truncating Segmented Tab Row ==================== */

@Composable
fun SegmentedTabRow(
    items: List<Pair<String, ImageVector?>>,
    selectedIndex: Int,
    accent: Color = CyberColors.Primary,
    scrollable: Boolean = false,
    onSelect: (Int) -> Unit
) {
    val rowMod = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(CyberColors.BgInner)
        .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(14.dp))
        .padding(4.dp)

    val stackVertical = items.size >= 4

    if (scrollable) {
        Row(
            modifier = rowMod.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEachIndexed { idx, (label, icon) ->
                SegmentItem(label, icon, idx == selectedIndex, accent, false, Modifier) { onSelect(idx) }
            }
        }
    } else {
        Row(
            modifier = rowMod,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEachIndexed { idx, (label, icon) ->
                SegmentItem(label, icon, idx == selectedIndex, accent, stackVertical, Modifier.weight(1f)) { onSelect(idx) }
            }
        }
    }
}

@Composable
private fun SegmentItem(
    label: String,
    icon: ImageVector?,
    selected: Boolean,
    accent: Color,
    stackVertical: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected) accent.copy(alpha = 0.16f) else Color.Transparent
    val border = if (selected) accent.copy(alpha = 0.45f) else Color.Transparent
    val fg = if (selected) accent else CyberColors.TextSecondary

    if (stackVertical) {
        Column(
            modifier = modifier
                .clip(RoundedCornerShape(10.dp))
                .background(bg)
                .border(1.dp, border, RoundedCornerShape(10.dp))
                .clickable { onClick() }
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
                Spacer(modifier = Modifier.height(3.dp))
            }
            Text(
                text = label,
                color = fg,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    } else {
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(10.dp))
                .background(bg)
                .border(1.dp, border, RoundedCornerShape(10.dp))
                .clickable { onClick() }
                .padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                color = fg,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun AnimatedMetricBar(
    percent: Int,
    colorStart: Color,
    colorEnd: Color,
    modifier: Modifier = Modifier
) {
    val animFracState = animateFloatAsState(
        targetValue = (percent.coerceIn(0, 100) / 100f),
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "metricBar"
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(9.dp)
            .clip(RoundedCornerShape(999.dp))
    ) {
        val r = size.height / 2f
        drawRoundRect(
            color = CyberColors.RingTrack,
            cornerRadius = CornerRadius(r, r)
        )
        val fillW = (size.width * animFracState.value).coerceIn(size.height, size.width)
        if (animFracState.value > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(colorStart, colorEnd)),
                size = Size(fillW, size.height),
                cornerRadius = CornerRadius(r, r)
            )
        }
    }
}

@Composable
fun KeyValueRow(
    label: String,
    value: String,
    valueColor: Color = CyberColors.TextMain,
    monospace: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(11.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = CyberColors.TextMuted,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value.ifBlank { "-" },
            color = valueColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CopyableKeyValueRow(
    label: String,
    value: String,
    valueColor: Color = CyberColors.TextMain
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1200)
            copied = false
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(11.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = CyberColors.TextMuted, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
        Spacer(modifier = Modifier.width(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Text(
                text = value.ifBlank { "-" },
                color = valueColor,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (value.isNotBlank() && value != "-") {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (copied) CyberColors.Secondary.copy(alpha = 0.16f) else CyberColors.BgCardElevated)
                        .border(
                            1.dp,
                            if (copied) CyberColors.Secondary.copy(alpha = 0.45f) else CyberColors.Border,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            clipboard.setText(AnnotatedString(value))
                            copied = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = "Copy",
                        tint = if (copied) CyberColors.Secondary else CyberColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SettingSwitchRow(
    title: String,
    subtitle: String? = null,
    subtitleColor: Color = CyberColors.TextMuted,
    checked: Boolean,
    enabled: Boolean = true,
    accent: Color = CyberColors.Primary,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = CyberColors.TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = subtitleColor, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = CyberColors.RingTrack
            )
        )
    }
}

@Composable
fun SelectorDropdownRow(
    label: String,
    selectedValue: String,
    options: List<Pair<String, String>>,
    accent: Color = CyberColors.Primary,
    onSelected: (String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val displayLabel = options.firstOrNull { it.first == selectedValue }?.second ?: selectedValue

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = CyberColors.TextMuted, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(CyberColors.BgMain)
                .border(1.dp, CyberColors.Border, RoundedCornerShape(11.dp))
                .clickable { open = true }
                .padding(horizontal = 13.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = displayLabel,
                color = CyberColors.TextMain,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = CyberColors.TextSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            containerColor = CyberColors.BgCard,
            title = { Text(label, color = accent, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    options.forEach { (value, text) ->
                        val isSel = value == selectedValue
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (isSel) accent.copy(alpha = 0.14f) else CyberColors.BgInner)
                                .border(
                                    1.dp,
                                    if (isSel) accent.copy(alpha = 0.45f) else CyberColors.BorderSubtle,
                                    RoundedCornerShape(11.dp)
                                )
                                .clickable {
                                    onSelected(value)
                                    open = false
                                }
                                .padding(horizontal = 13.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isSel) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isSel) accent else CyberColors.TextMuted,
                                modifier = Modifier.size(21.dp)
                            )
                            Text(
                                text = text,
                                color = if (isSel) Color.White else CyberColors.TextSecondary,
                                fontSize = 14.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text("Close", color = CyberColors.TextMuted, fontSize = 14.sp) }
            }
        )
    }
}

@Composable
fun cyberInputColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CyberColors.Primary,
    unfocusedBorderColor = CyberColors.Border,
    focusedTextColor = CyberColors.TextMain,
    unfocusedTextColor = CyberColors.TextMain,
    focusedPlaceholderColor = CyberColors.TextMuted,
    unfocusedPlaceholderColor = CyberColors.TextMuted,
    focusedLabelColor = CyberColors.Primary,
    unfocusedLabelColor = CyberColors.TextMuted,
    focusedContainerColor = CyberColors.BgMain,
    unfocusedContainerColor = CyberColors.BgMain,
    cursorColor = CyberColors.Primary
)

@Composable
fun SignalBarsIndicator(
    level: Int,
    modifier: Modifier = Modifier,
    barWidth: Dp = 4.5.dp,
    maxHeight: Dp = 22.dp
) {
    val clamped = level.coerceIn(0, 5)
    val activeColor = when {
        clamped >= 3 -> CyberColors.Primary
        clamped == 2 -> CyberColors.Secondary
        clamped == 1 -> CyberColors.Danger
        else -> CyberColors.BorderHover
    }
    val heights = listOf(0.28f, 0.46f, 0.64f, 0.82f, 1f)

    Row(
        modifier = modifier.height(maxHeight),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        heights.forEachIndexed { idx, frac ->
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(maxHeight * frac)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (idx < clamped) activeColor else CyberColors.RingTrack)
            )
        }
    }
}

fun formatMbpsAuto(mbps: Float): Pair<String, String> {
    return if (mbps >= 1f) {
        String.format(Locale.US, "%.1f", mbps) to "Mbps"
    } else {
        String.format(Locale.US, "%.0f", mbps * 1000f) to "Kbps"
    }
}

fun formatByteRate(mbps: Float): String {
    val mBytes = mbps / 8f
    return if (mBytes >= 1f) {
        String.format(Locale.US, "%.2f MB/s", mBytes)
    } else {
        String.format(Locale.US, "%.0f KB/s", mBytes * 1024f)
    }
}

/* ==================== Zero-Allocation Sparkline & Area Charts ==================== */

@Composable
fun SparklineChart(
    data: List<Float>,
    minVal: Float,
    maxVal: Float,
    lineColor: Color,
    modifier: Modifier = Modifier,
    maxPoints: Int = 60
) {
    val linePath = remember { Path() }
    val fillPath = remember { Path() }

    Canvas(modifier = modifier) {
        if (data.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val padTop = 4.dp.toPx()
        val usableH = (h - padTop).coerceAtLeast(1f)
        val range = (maxVal - minVal).takeIf { it > 0f } ?: 1f
        val denom = (maxPoints - 1).coerceAtLeast(1).toFloat()

        linePath.reset()
        fillPath.reset()

        var prevX = 0f
        var prevY = padTop + (1f - (data[0].coerceIn(minVal, maxVal) - minVal) / range) * usableH
        val firstX = prevX
        linePath.moveTo(prevX, prevY)

        for (i in 1 until data.size) {
            val currX = (i / denom) * w
            val currY = padTop + (1f - (data[i].coerceIn(minVal, maxVal) - minVal) / range) * usableH
            val midX = (prevX + currX) * 0.5f
            linePath.cubicTo(midX, prevY, midX, currY, currX, currY)
            prevX = currX
            prevY = currY
        }

        fillPath.addPath(linePath)
        fillPath.lineTo(prevX, h)
        fillPath.lineTo(firstX, h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent),
                startY = 0f,
                endY = h
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

data class ChartSeries(
    val data: List<Float>,
    val color: Color,
    val minVal: Float,
    val maxVal: Float
)

@Composable
fun MultiAreaChart(
    series: List<ChartSeries>,
    yAxisMin: Float,
    yAxisMax: Float,
    yFormatter: (Float) -> String,
    timeLabels: List<String>,
    modifier: Modifier = Modifier,
    maxPoints: Int = 60
) {
    val linePath = remember { Path() }
    val fillPath = remember { Path() }
    val axisPaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.parseColor("#8896AB")
            textAlign = Paint.Align.RIGHT
        }
    }
    val timePaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.parseColor("#8896AB")
            textAlign = Paint.Align.CENTER
        }
    }

    Canvas(modifier = modifier) {
        val padL = 44.dp.toPx()
        val padR = 10.dp.toPx()
        val padT = 8.dp.toPx()
        val padB = 22.dp.toPx()
        val plotW = (size.width - padL - padR).coerceAtLeast(1f)
        val plotH = (size.height - padT - padB).coerceAtLeast(1f)
        val denom = (maxPoints - 1).coerceAtLeast(1).toFloat()

        axisPaint.textSize = 10.5.sp.toPx()
        timePaint.textSize = 10.5.sp.toPx()

        val steps = 4
        for (i in 0..steps) {
            val frac = i.toFloat() / steps
            val y = padT + frac * plotH
            val v = yAxisMax - frac * (yAxisMax - yAxisMin)
            drawLine(
                color = Color(0xFF94A3B8).copy(alpha = 0.12f),
                start = Offset(padL, y),
                end = Offset(padL + plotW, y),
                strokeWidth = 1.dp.toPx()
            )
            drawContext.canvas.nativeCanvas.drawText(
                yFormatter(v),
                padL - 6.dp.toPx(),
                y + 3.5.dp.toPx(),
                axisPaint
            )
        }

        if (timeLabels.isNotEmpty()) {
            val idxs = when {
                timeLabels.size < 8 -> listOf(0)
                timeLabels.size < 20 -> listOf(0, timeLabels.lastIndex)
                else -> listOf(0, timeLabels.size / 2, timeLabels.lastIndex)
            }
            idxs.forEach { idx ->
                val x = (padL + (idx / denom) * plotW)
                    .coerceIn(padL + 20.dp.toPx(), size.width - 26.dp.toPx())
                drawContext.canvas.nativeCanvas.drawText(
                    timeLabels[idx],
                    x,
                    padT + plotH + 16.dp.toPx(),
                    timePaint
                )
            }
        }

        series.forEach { s ->
            if (s.data.size < 2) return@forEach
            val range = (s.maxVal - s.minVal).takeIf { it > 0f } ?: 1f

            linePath.reset()
            fillPath.reset()

            var prevX = padL
            var prevY = padT + (1f - (s.data[0].coerceIn(s.minVal, s.maxVal) - s.minVal) / range) * plotH
            val firstX = prevX
            linePath.moveTo(prevX, prevY)

            for (i in 1 until s.data.size) {
                val currX = padL + (i / denom) * plotW
                val currY = padT + (1f - (s.data[i].coerceIn(s.minVal, s.maxVal) - s.minVal) / range) * plotH
                val midX = (prevX + currX) * 0.5f
                linePath.cubicTo(midX, prevY, midX, currY, currX, currY)
                prevX = currX
                prevY = currY
            }

            fillPath.addPath(linePath)
            fillPath.lineTo(prevX, padT + plotH)
            fillPath.lineTo(firstX, padT + plotH)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(s.color.copy(alpha = 0.22f), Color.Transparent),
                    startY = padT,
                    endY = padT + plotH
                )
            )
            drawPath(
                path = linePath,
                color = s.color,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}
