package com.zlt.s50pro.ui.components

import android.graphics.Paint
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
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
import com.zlt.s50pro.ui.theme.CyberColors
import kotlinx.coroutines.delay
import java.util.Locale

/* ==================== Matte Charcoal Containers & Controls ==================== */

@Composable
fun CyberCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CyberColors.Border,
    bgColor: Color = CyberColors.BgCard,
    contentPadding: Dp = 15.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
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
    iconTint: Color = CyberColors.CyanLight,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(iconTint.copy(alpha = 0.13f))
                    .border(1.dp, iconTint.copy(alpha = 0.28f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = title,
                color = CyberColors.TextMain,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.75.sp,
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
    colors: List<Color> = listOf(CyberColors.Cyan, CyberColors.Green),
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(11.dp))
            .background(Brush.horizontalGradient(colors))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
            }
            Text(
                text = text,
                color = Color.White,
                fontSize = 13.sp,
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
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.5.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = text,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/* ==================== Video-Style Animated Circular Ring Gauge ==================== */

@Composable
fun CircularRingGauge(
    label: String,
    valueText: String,
    unitText: String,
    progress: Float,
    ringColor: Color,
    modifier: Modifier = Modifier,
    topTitle: String? = null,
    topTitleColor: Color = CyberColors.TextMuted,
    subText: String? = null,
    ringSize: Dp = 98.dp,
    strokeWidth: Dp = 7.dp
) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "ringGaugeProgress"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (!topTitle.isNullOrBlank()) {
            Text(
                text = topTitle,
                color = topTitleColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Box(
            modifier = Modifier.size(ringSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(ringSize)) {
                val strokePx = strokeWidth.toPx()
                val pad = strokePx / 2f + 2.dp.toPx()
                val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                val topLeft = Offset(pad, pad)

                // Matte track ring
                drawArc(
                    color = CyberColors.RingTrack,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                val sweep = (animProgress * 360f).coerceAtLeast(if (animProgress > 0f) 4f else 0f)
                if (sweep > 0f) {
                    // Subtle soft glow ring
                    drawArc(
                        color = ringColor.copy(alpha = 0.2f),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx + 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Crisp foreground ring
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
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        maxLines = 1
                    )
                }
                Text(
                    text = valueText,
                    color = CyberColors.TextMain,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = unitText,
                    color = CyberColors.TextMuted,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
                if (!subText.isNullOrBlank()) {
                    Text(
                        text = subText,
                        color = ringColor,
                        fontSize = 8.5.sp,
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
    accent: Color = CyberColors.CyanLight,
    onClick: () -> Unit
) {
    val border = if (selected) accent.copy(alpha = 0.55f) else CyberColors.Border
    val bg = if (selected) accent.copy(alpha = 0.16f) else CyberColors.BgInner
    val txt = if (selected) accent else CyberColors.TextMuted

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(9.dp))
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = txt,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun SegmentedTabRow(
    items: List<Pair<String, ImageVector?>>,
    selectedIndex: Int,
    accent: Color = CyberColors.CyanLight,
    scrollable: Boolean = false,
    onSelect: (Int) -> Unit
) {
    val rowMod = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(CyberColors.BgInner)
        .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(12.dp))
        .padding(4.dp)

    if (scrollable) {
        Row(
            modifier = rowMod.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEachIndexed { idx, (label, icon) ->
                SegmentItem(label, icon, idx == selectedIndex, accent, Modifier) { onSelect(idx) }
            }
        }
    } else {
        Row(
            modifier = rowMod,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEachIndexed { idx, (label, icon) ->
                SegmentItem(label, icon, idx == selectedIndex, accent, Modifier.weight(1f)) { onSelect(idx) }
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
    modifier: Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected) accent.copy(alpha = 0.15f) else Color.Transparent
    val border = if (selected) accent.copy(alpha = 0.45f) else Color.Transparent
    val fg = if (selected) accent else CyberColors.TextMuted

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 7.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = label,
            color = fg,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun AnimatedMetricBar(
    percent: Int,
    colorStart: Color,
    colorEnd: Color,
    modifier: Modifier = Modifier
) {
    val animFrac by animateFloatAsState(
        targetValue = (percent.coerceIn(0, 100) / 100f),
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "metricBar"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(CyberColors.RingTrack)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animFrac.coerceAtLeast(0.01f))
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Brush.horizontalGradient(listOf(colorStart, colorEnd)))
        )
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
            .clip(RoundedCornerShape(10.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = CyberColors.TextMuted,
            fontSize = 12.sp,
            maxLines = 1,
            softWrap = false
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = value.ifBlank { "-" },
            color = valueColor,
            fontSize = 12.sp,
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
            .clip(RoundedCornerShape(10.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = CyberColors.TextMuted, fontSize = 12.sp, maxLines = 1, softWrap = false)
        Spacer(modifier = Modifier.width(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Text(
                text = value.ifBlank { "-" },
                color = valueColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (value.isNotBlank() && value != "-") {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (copied) CyberColors.Green.copy(alpha = 0.16f) else CyberColors.BgCardElevated)
                        .border(
                            1.dp,
                            if (copied) CyberColors.Green.copy(alpha = 0.45f) else CyberColors.Border,
                            RoundedCornerShape(7.dp)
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
                        tint = if (copied) CyberColors.GreenLight else CyberColors.TextMuted,
                        modifier = Modifier.size(13.dp)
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
    accent: Color = CyberColors.Green,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 13.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = CyberColors.TextMain, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = subtitleColor, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    accent: Color = CyberColors.CyanLight,
    onSelected: (String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val displayLabel = options.firstOrNull { it.first == selectedValue }?.second ?: selectedValue

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = CyberColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(CyberColors.BgMain)
                .border(1.dp, CyberColors.Border, RoundedCornerShape(10.dp))
                .clickable { open = true }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = displayLabel,
                color = CyberColors.TextMain,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = CyberColors.TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            containerColor = CyberColors.BgCard,
            title = { Text(label, color = accent, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { (value, text) ->
                        val isSel = value == selectedValue
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) accent.copy(alpha = 0.14f) else CyberColors.BgInner)
                                .border(
                                    1.dp,
                                    if (isSel) accent.copy(alpha = 0.45f) else CyberColors.BorderSubtle,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    onSelected(value)
                                    open = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isSel) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isSel) accent else CyberColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = text,
                                color = if (isSel) Color.White else CyberColors.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text("Close", color = CyberColors.TextMuted) }
            }
        )
    }
}

@Composable
fun cyberInputColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CyberColors.CyanLight,
    unfocusedBorderColor = CyberColors.Border,
    focusedTextColor = CyberColors.TextMain,
    unfocusedTextColor = CyberColors.TextMain,
    focusedPlaceholderColor = CyberColors.TextMuted,
    unfocusedPlaceholderColor = CyberColors.TextMuted,
    focusedLabelColor = CyberColors.CyanLight,
    unfocusedLabelColor = CyberColors.TextMuted,
    focusedContainerColor = CyberColors.BgMain,
    unfocusedContainerColor = CyberColors.BgMain,
    cursorColor = CyberColors.CyanLight
)

@Composable
fun SignalBarsIndicator(
    level: Int,
    modifier: Modifier = Modifier,
    barWidth: Dp = 4.dp,
    maxHeight: Dp = 18.dp
) {
    val clamped = level.coerceIn(0, 5)
    val activeColor = when {
        clamped >= 3 -> CyberColors.CyanLight
        clamped == 2 -> CyberColors.Amber
        clamped == 1 -> CyberColors.Red
        else -> CyberColors.BorderHover
    }
    val heights = listOf(0.28f, 0.46f, 0.64f, 0.82f, 1f)

    Row(
        modifier = modifier.height(maxHeight),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        heights.forEachIndexed { idx, frac ->
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(maxHeight * frac)
                    .clip(RoundedCornerShape(1.5.dp))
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

/* ==================== Sparkline & Multi-Series Area Charts ==================== */

@Composable
fun SparklineChart(
    data: List<Float>,
    minVal: Float,
    maxVal: Float,
    lineColor: Color,
    modifier: Modifier = Modifier,
    maxPoints: Int = 60
) {
    Canvas(modifier = modifier) {
        if (data.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val padTop = 4.dp.toPx()
        val usableH = (h - padTop).coerceAtLeast(1f)
        val range = (maxVal - minVal).takeIf { it > 0f } ?: 1f

        val pts = data.mapIndexed { i, v ->
            val x = (i.toFloat() / (maxPoints - 1).coerceAtLeast(1)) * w
            val clamped = v.coerceIn(minVal, maxVal)
            val y = padTop + (1f - (clamped - minVal) / range) * usableH
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 1 until pts.size) {
                val prev = pts[i - 1]
                val curr = pts[i]
                val midX = (prev.x + curr.x) / 2f
                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(pts.last().x, h)
            lineTo(pts.first().x, h)
            close()
        }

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
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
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
    val axisPaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.parseColor("#64748B")
            textAlign = Paint.Align.RIGHT
        }
    }
    val timePaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.parseColor("#64748B")
            textAlign = Paint.Align.CENTER
        }
    }

    Canvas(modifier = modifier) {
        val padL = 40.dp.toPx()
        val padR = 10.dp.toPx()
        val padT = 8.dp.toPx()
        val padB = 20.dp.toPx()
        val plotW = (size.width - padL - padR).coerceAtLeast(1f)
        val plotH = (size.height - padT - padB).coerceAtLeast(1f)

        axisPaint.textSize = 9.5.sp.toPx()
        timePaint.textSize = 9.5.sp.toPx()

        val steps = 4
        for (i in 0..steps) {
            val frac = i.toFloat() / steps
            val y = padT + frac * plotH
            val v = yAxisMax - frac * (yAxisMax - yAxisMin)
            drawLine(
                color = Color(0xFF94A3B8).copy(alpha = 0.1f),
                start = Offset(padL, y),
                end = Offset(padL + plotW, y),
                strokeWidth = 1.dp.toPx()
            )
            drawContext.canvas.nativeCanvas.drawText(
                yFormatter(v),
                padL - 6.dp.toPx(),
                y + 3.dp.toPx(),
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
                val x = (padL + (idx.toFloat() / (maxPoints - 1).coerceAtLeast(1)) * plotW)
                    .coerceIn(padL + 18.dp.toPx(), size.width - 24.dp.toPx())
                drawContext.canvas.nativeCanvas.drawText(
                    timeLabels[idx],
                    x,
                    padT + plotH + 14.dp.toPx(),
                    timePaint
                )
            }
        }

        series.forEach { s ->
            if (s.data.size < 2) return@forEach
            val range = (s.maxVal - s.minVal).takeIf { it > 0f } ?: 1f
            val pts = s.data.mapIndexed { i, v ->
                val x = padL + (i.toFloat() / (maxPoints - 1).coerceAtLeast(1)) * plotW
                val clamped = v.coerceIn(s.minVal, s.maxVal)
                val y = padT + (1f - (clamped - s.minVal) / range) * plotH
                Offset(x, y)
            }

            val linePath = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) {
                    val prev = pts[i - 1]
                    val curr = pts[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(pts.last().x, padT + plotH)
                lineTo(pts.first().x, padT + plotH)
                close()
            }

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
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}
