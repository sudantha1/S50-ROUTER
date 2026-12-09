package com.zlt.s50pro.ui.components

import android.graphics.Paint
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zlt.s50pro.ui.theme.CyberColors
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun SectionHeader(
    title: String,
    icon: ImageVector,
    iconTint: Color = CyberColors.Cyan,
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
                    .background(iconTint.copy(alpha = 0.12f))
                    .border(1.dp, iconTint.copy(alpha = 0.25f), RoundedCornerShape(8.dp)),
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
                color = CyberColors.TextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                maxLines = 1
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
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

@Composable
fun SignalBarsIndicator(
    level: Int,
    modifier: Modifier = Modifier,
    barWidth: Dp = 3.5.dp,
    maxHeight: Dp = 16.dp
) {
    val clamped = level.coerceIn(0, 5)
    val activeColor = when {
        clamped >= 3 -> CyberColors.Green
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
                    .background(if (idx < clamped) activeColor else Color(0xFF263248))
            )
        }
    }
}

/* ==================== Ookla-Style Animated Speedometer Gauge ==================== */

private val GAUGE_STOPS = listOf(0f, 5f, 10f, 25f, 50f, 100f, 150f)

private fun speedToFraction(mbps: Float): Float {
    val clamped = mbps.coerceIn(0f, GAUGE_STOPS.last())
    val segs = GAUGE_STOPS.size - 1
    for (i in 0 until segs) {
        val a = GAUGE_STOPS[i]
        val b = GAUGE_STOPS[i + 1]
        if (clamped <= b) {
            val local = (clamped - a) / (b - a)
            return (i + local) / segs
        }
    }
    return 1f
}

fun formatMbpsAuto(mbps: Float): Pair<String, String> {
    return if (mbps >= 1f) {
        String.format(Locale.US, "%.2f", mbps) to "Mbps"
    } else {
        String.format(Locale.US, "%.1f", mbps * 1000f) to "Kbps"
    }
}

@Composable
fun OoklaSpeedGauge(
    title: String,
    icon: ImageVector,
    mbps: Float,
    colorStart: Color,
    colorEnd: Color,
    modifier: Modifier = Modifier
) {
    val animatedMbps by animateFloatAsState(
        targetValue = mbps.coerceAtLeast(0f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "gaugeSpeed"
    )
    val (valText, unitText) = formatMbpsAuto(animatedMbps)

    val labelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.parseColor("#64748B")
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colorEnd,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = title,
                color = colorEnd,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.74f
            val radius = minOf(w * 0.42f, h * 0.65f)
            val strokePx = 9.5.dp.toPx()

            val startDeg = 140f
            val sweepDeg = 260f
            val frac = speedToFraction(animatedMbps)
            val valSweep = sweepDeg * frac

            // Track arc
            drawArc(
                color = Color(0xFF1A2336),
                startAngle = startDeg,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = Offset(cx - radius, cy - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active value arc
            if (frac > 0.002f) {
                drawArc(
                    brush = Brush.horizontalGradient(listOf(colorStart, colorEnd)),
                    startAngle = startDeg,
                    sweepAngle = valSweep,
                    useCenter = false,
                    topLeft = Offset(cx - radius, cy - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Scale labels
            labelPaint.textSize = 8.5.sp.toPx()
            GAUGE_STOPS.forEachIndexed { idx, stop ->
                val deg = startDeg + (idx.toFloat() / (GAUGE_STOPS.size - 1)) * sweepDeg
                val rad = deg * (PI / 180.0)
                val lx = cx + cos(rad).toFloat() * (radius - 16.dp.toPx())
                val ly = cy + sin(rad).toFloat() * (radius - 16.dp.toPx()) + 3.dp.toPx()
                drawContext.canvas.nativeCanvas.drawText(stop.toInt().toString(), lx, ly, labelPaint)
            }

            // Needle
            val needleRad = (startDeg + valSweep) * (PI / 180.0)
            val tipX = cx + cos(needleRad).toFloat() * (radius - 9.dp.toPx())
            val tipY = cy + sin(needleRad).toFloat() * (radius - 9.dp.toPx())
            drawLine(
                color = Color(0xFFF8FAFC),
                start = Offset(cx, cy),
                end = Offset(tipX, tipY),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = colorEnd, radius = 4.5.dp.toPx(), center = Offset(cx, cy))
        }

        Text(
            text = valText,
            color = colorEnd,
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = unitText,
            color = CyberColors.TextMuted,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium
        )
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
