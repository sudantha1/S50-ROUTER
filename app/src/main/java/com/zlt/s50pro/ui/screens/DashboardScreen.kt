package com.zlt.s50pro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zlt.s50pro.data.RouterUiState
import com.zlt.s50pro.ui.components.ChartSeries
import com.zlt.s50pro.ui.components.CyberCard
import com.zlt.s50pro.ui.components.MultiAreaChart
import com.zlt.s50pro.ui.components.OoklaSpeedGauge
import com.zlt.s50pro.ui.components.SignalBarsIndicator
import com.zlt.s50pro.ui.components.SparklineChart
import com.zlt.s50pro.ui.components.StatusPill
import com.zlt.s50pro.ui.components.formatMbpsAuto
import com.zlt.s50pro.ui.theme.CyberColors
import com.zlt.s50pro.viewmodel.MainViewModel
import java.util.Locale

@Composable
fun DashboardScreen(
    state: RouterUiState,
    bandHexMask: String,
    onToggleBand4g: (Boolean) -> Unit,
    onToggleBand: (Int) -> Unit,
    onSaveBandLock: () -> Unit,
    onOpenSms: () -> Unit
) {
    val sinrQuality = qualityInfo("sinr", state.sinr)
    val rsrpQuality = qualityInfo("rsrp", state.rsrp)
    val rsrqQuality = qualityInfo("rsrq", state.rsrq)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Meta Strip
        item {
            CyberCard(contentPadding = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SignalBarsIndicator(level = state.signalLevel)
                        Column {
                            Text(
                                text = "${state.operatorName} · ${state.networkMode}",
                                color = CyberColors.TextMain,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "WAN: ${state.wanIp} · Up: ${state.uptimeText}",
                                color = CyberColors.TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(
                            text = if (state.caActive) "LTE+ CA" else "No CA",
                            dotColor = if (state.caActive) CyberColors.Blue else CyberColors.TextMuted,
                            textColor = if (state.caActive) Color(0xFF60A5FA) else CyberColors.TextMuted,
                            bgColor = if (state.caActive) CyberColors.Blue.copy(alpha = 0.15f) else Color(0xFF1C2331),
                            borderColor = if (state.caActive) CyberColors.Blue.copy(alpha = 0.45f) else CyberColors.Border
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyberColors.Cyan.copy(alpha = 0.1f))
                                .border(1.dp, CyberColors.Cyan.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .clickable { onOpenSms() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "SMS ${state.smsUnread}",
                                color = CyberColors.Cyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Signal Warning Banner
        if (sinrQuality.second == CyberColors.RedLight || rsrpQuality.second == CyberColors.RedLight) {
            item {
                val warnings = buildList {
                    if (sinrQuality.second == CyberColors.RedLight) add("Low SINR (${state.sinr?.toInt()} dB)")
                    if (rsrpQuality.second == CyberColors.RedLight) add("Weak RSRP (${state.rsrp?.toInt()} dBm)")
                }.joinToString(" · ")
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CyberColors.Red.copy(alpha = 0.15f))
                        .border(1.dp, CyberColors.Red.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "Signal Warning: $warnings",
                        color = Color(0xFFFECACA),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Row 1: 2x2 KPI Cards with Sparklines
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiSparkCard(
                        modifier = Modifier.weight(1f),
                        title = "SINR",
                        badge = sinrQuality.first,
                        badgeColor = sinrQuality.second,
                        value = state.sinr?.let { String.format(Locale.US, "%.0f", it) } ?: "-",
                        unit = "dB",
                        valueColor = sinrQuality.second,
                        subText = "B${state.band} · EARFCN ${state.freq}",
                        avgText = state.sinrHistory.avgOrNull()?.let { String.format(Locale.US, "%.1f", it) } ?: "-",
                        peakText = state.sinrHistory.maxOrNull()?.let { String.format(Locale.US, "%.0f", it) } ?: "-",
                        history = state.sinrHistory,
                        minVal = -5f,
                        maxVal = 30f,
                        lineColor = CyberColors.Cyan
                    )

                    KpiSparkCard(
                        modifier = Modifier.weight(1f),
                        title = "RSRP",
                        badge = rsrpQuality.first,
                        badgeColor = rsrpQuality.second,
                        value = state.rsrp?.let { String.format(Locale.US, "%.0f", it) } ?: "-",
                        unit = "dBm",
                        valueColor = rsrpQuality.second,
                        subText = "RSSI ${state.rssi} · PCI ${state.pci}",
                        avgText = state.rsrpHistory.avgOrNull()?.let { String.format(Locale.US, "%.0f", it) } ?: "-",
                        peakText = state.rsrpHistory.maxOrNull()?.let { String.format(Locale.US, "%.0f", it) } ?: "-",
                        history = state.rsrpHistory,
                        minVal = -120f,
                        maxVal = -60f,
                        lineColor = CyberColors.Purple
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiSparkCard(
                        modifier = Modifier.weight(1f),
                        title = "RSRQ",
                        badge = rsrqQuality.first,
                        badgeColor = rsrqQuality.second,
                        value = state.rsrq?.let { String.format(Locale.US, "%.0f", it) } ?: "-",
                        unit = "dB",
                        valueColor = rsrqQuality.second,
                        subText = "CQI ${state.cqi} · MCS ${state.dlMcs}",
                        avgText = state.rsrqHistory.avgOrNull()?.let { String.format(Locale.US, "%.1f", it) } ?: "-",
                        peakText = state.rsrqHistory.maxOrNull()?.let { String.format(Locale.US, "%.0f", it) } ?: "-",
                        history = state.rsrqHistory,
                        minVal = -20f,
                        maxVal = -3f,
                        lineColor = CyberColors.Green
                    )

                    KpiSparkCard(
                        modifier = Modifier.weight(1f),
                        title = "CPU / RAM",
                        badge = if (state.fwVersion != "-") "v${state.fwVersion}" else "-",
                        badgeColor = CyberColors.TextMuted,
                        value = state.cpuUsage?.let { String.format(Locale.US, "%.1f", it) } ?: "-",
                        unit = "%",
                        valueColor = CyberColors.TextMain,
                        subText = "RAM ${state.freeRamMb} · Flash ${state.freeFlashMb}",
                        avgText = state.cpuHistory.avgOrNull()?.let { String.format(Locale.US, "%.1f%%", it) } ?: "-",
                        peakText = state.cpuHistory.maxOrNull()?.let { String.format(Locale.US, "%.1f%%", it) } ?: "-",
                        history = state.cpuHistory,
                        minVal = 0f,
                        maxVal = 100f,
                        lineColor = CyberColors.Blue
                    )
                }
            }
        }

        // Row 2: Ookla Live Throughput Meters
        item {
            CyberCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LIVE THROUGHPUT METERS",
                        color = CyberColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                    Text(
                        text = "BW: ${state.bandwidth} MHz",
                        color = CyberColors.Cyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OoklaSpeedGauge(
                        title = "↓ DOWNLOAD",
                        mbps = state.dlMbps,
                        colorStart = CyberColors.CyanDark,
                        colorEnd = CyberColors.Cyan,
                        modifier = Modifier.weight(1f)
                    )
                    OoklaSpeedGauge(
                        title = "↑ UPLOAD",
                        mbps = state.ulMbps,
                        colorStart = CyberColors.PurpleDark,
                        colorEnd = CyberColors.PurpleLight,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = CyberColors.Border)
                Spacer(modifier = Modifier.height(10.dp))

                val (pDlV, pDlU) = formatMbpsAuto(state.peakDlMbps)
                val (pUlV, pUlU) = formatMbpsAuto(state.peakUlMbps)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SummaryStat("PEAK DL", "$pDlV $pDlU", CyberColors.Cyan)
                    SummaryStat("PEAK UL", "$pUlV $pUlU", CyberColors.PurpleLight)
                    SummaryStat("TOTAL DL", state.totalDlText, CyberColors.TextMain)
                    SummaryStat("TOTAL UL", state.totalUlText, CyberColors.TextMain)
                }
            }
        }

        // Row 3: Live Speed Area Chart
        item {
            CyberCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "OVERALL SPEED",
                        color = CyberColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("↓ ${state.dlSpeedRaw}", color = CyberColors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("↑ ${state.ulSpeedRaw}", color = CyberColors.PurpleLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val maxSpd = maxOf(
                    1f,
                    state.dlHistory.maxOrNull() ?: 0f,
                    state.ulHistory.maxOrNull() ?: 0f
                ) * 1.15f

                MultiAreaChart(
                    series = listOf(
                        ChartSeries(state.dlHistory, CyberColors.Cyan, 0f, maxSpd),
                        ChartSeries(state.ulHistory, CyberColors.Purple, 0f, maxSpd)
                    ),
                    yAxisMin = 0f,
                    yAxisMax = maxSpd,
                    yFormatter = { v ->
                        if (v >= 1f) String.format(Locale.US, "%.1fM", v)
                        else String.format(Locale.US, "%.0fK", v * 1000f)
                    },
                    timeLabels = state.timeLabels,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                )
            }
        }

        // Row 4: Live Signal Telemetry Area Chart
        item {
            CyberCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LIVE SIGNAL TELEMETRY",
                        color = CyberColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("● SINR", color = CyberColors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text("● RSRP", color = CyberColors.PurpleLight, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text("● RSRQ", color = CyberColors.GreenLight, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                MultiAreaChart(
                    series = listOf(
                        ChartSeries(state.sinrHistory, CyberColors.Cyan, -5f, 30f),
                        ChartSeries(state.rsrpHistory, CyberColors.Purple, -120f, -60f),
                        ChartSeries(state.rsrqHistory, CyberColors.Green, -20f, -3f)
                    ),
                    yAxisMin = -5f,
                    yAxisMax = 30f,
                    yFormatter = { v -> "${v.toInt()} dB" },
                    timeLabels = state.timeLabels,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(155.dp)
                )
            }
        }

        // Row 5: Cellular & Carrier Aggregation Details
        item {
            CyberCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CELLULAR & CARRIER AGGREGATION",
                        color = CyberColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                    Text(
                        text = "Combo: ${state.caCombo}",
                        color = CyberColors.Cyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailTile(
                            modifier = Modifier.weight(1f),
                            label = "SIGNAL QUALITY",
                            content = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SignalBarsIndicator(level = state.signalLevel, maxHeight = 13.dp)
                                    Text(
                                        "${state.signalLevel}/5 · ${state.signalLabel}",
                                        color = CyberColors.TextMain,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        )
                        DetailTile(
                            modifier = Modifier.weight(1f),
                            label = "ACTIVE BAND",
                            value = "B${state.band} (${state.bandwidth}MHz)"
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailTile(
                            modifier = Modifier.weight(1f),
                            label = "PCI / CELL ID",
                            value = "${state.pci} / ${state.cellId}"
                        )
                        DetailTile(
                            modifier = Modifier.weight(1f),
                            label = "eNodeB / TAC",
                            value = "${state.enodebId} / ${state.tac}"
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailTile(
                            modifier = Modifier.weight(1f),
                            label = "DL / UL MCS",
                            value = "${state.dlMcs} / ${state.ulMcs}"
                        )
                        DetailTile(
                            modifier = Modifier.weight(1f),
                            label = "SEC CA RSRP / SINR",
                            value = if (state.secRsrp.isNotEmpty()) {
                                "${state.secRsrp}dBm / ${state.secSinr}dB"
                            } else "Inactive"
                        )
                    }
                }
            }
        }

        // Row 6: 4G Frequency Band Lock (CMD 161)
        item {
            CyberCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "4G FREQUENCY BAND LOCK (CMD 161)",
                            color = CyberColors.TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp
                        )
                        Text(
                            text = "Mask: $bandHexMask",
                            color = CyberColors.Cyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Switch(
                        checked = state.band4gEnabled,
                        onCheckedChange = onToggleBand4g,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = CyberColors.Blue,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color(0xFF2B3548)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val row1 = MainViewModel.SUPPORTED_4G_BANDS.take(4)
                val row2 = MainViewModel.SUPPORTED_4G_BANDS.drop(4)

                Column(
                    modifier = Modifier.alpha(if (state.band4gEnabled) 1f else 0.45f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row1.forEach { b ->
                            BandChip(
                                band = b,
                                checked = state.selectedBands.contains(b),
                                enabled = state.band4gEnabled,
                                onToggle = { onToggleBand(b) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row2.forEach { b ->
                            BandChip(
                                band = b,
                                checked = state.selectedBands.contains(b),
                                enabled = state.band4gEnabled,
                                onToggle = { onToggleBand(b) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.bandActionMsg,
                        color = CyberColors.TextMuted,
                        fontSize = 11.5.sp,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onSaveBandLock,
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8))
                    ) {
                        Text("Save Band Lock", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiSparkCard(
    modifier: Modifier,
    title: String,
    badge: String,
    badgeColor: Color,
    value: String,
    unit: String,
    valueColor: Color,
    subText: String,
    avgText: String,
    peakText: String,
    history: List<Float>,
    minVal: Float,
    maxVal: Float,
    lineColor: Color
) {
    CyberCard(modifier = modifier, contentPadding = 0.dp) {
        Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = CyberColors.TextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                Text(badge, color = badgeColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }

            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 4.dp)) {
                Text(value, color = valueColor, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.width(3.dp))
                Text(unit, color = CyberColors.TextMuted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
            }

            Text(
                text = subText,
                color = CyberColors.TextMuted,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("AVG $avgText", color = CyberColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                Text("MAX $peakText", color = CyberColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Medium)
            }
        }

        SparklineChart(
            data = history,
            minVal = minVal,
            maxVal = maxVal,
            lineColor = lineColor,
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
        )
    }
}

@Composable
private fun SummaryStat(label: String, value: String, color: Color) {
    Column {
        Text(label, color = CyberColors.TextMuted, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = color, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DetailTile(
    modifier: Modifier,
    label: String,
    value: String? = null,
    content: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, Color(0xFF1D2433), RoundedCornerShape(9.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, color = CyberColors.TextMuted, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(3.dp))
        if (content != null) {
            content()
        } else {
            Text(
                text = value ?: "-",
                color = CyberColors.TextMain,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BandChip(
    band: Int,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (checked) CyberColors.Blue.copy(alpha = 0.16f) else CyberColors.BgInner)
            .border(1.dp, if (checked) CyberColors.Blue else CyberColors.Border, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled) { onToggle() }
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = if (enabled) { { onToggle() } } else null,
            colors = CheckboxDefaults.colors(
                checkedColor = CyberColors.Blue,
                uncheckedColor = CyberColors.BorderHover
            )
        )
        Text("B$band", color = CyberColors.TextMain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

private fun List<Float>.avgOrNull(): Float? = if (isEmpty()) null else sum() / size

private fun qualityInfo(type: String, value: Float?): Pair<String, Color> {
    if (value == null) return "-" to CyberColors.TextMain
    return when (type) {
        "sinr" -> when {
            value >= 13f -> "EXCELLENT" to CyberColors.GreenLight
            value >= 5f -> "FAIR" to CyberColors.AmberLight
            else -> "POOR" to CyberColors.RedLight
        }
        "rsrp" -> when {
            value >= -90f -> "STRONG" to CyberColors.GreenLight
            value >= -105f -> "FAIR" to CyberColors.AmberLight
            else -> "WEAK" to CyberColors.RedLight
        }
        "rsrq" -> when {
            value >= -10f -> "CLEAN" to CyberColors.GreenLight
            value >= -15f -> "MODERATE" to CyberColors.AmberLight
            else -> "NOISY" to CyberColors.RedLight
        }
        else -> "-" to CyberColors.TextMain
    }
}
