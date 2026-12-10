package com.zlt.s50pro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zlt.s50pro.data.RouterUiState
import com.zlt.s50pro.ui.components.ChartSeries
import com.zlt.s50pro.ui.components.CyberCard
import com.zlt.s50pro.ui.components.MultiAreaChart
import com.zlt.s50pro.ui.components.OoklaSpeedGauge
import com.zlt.s50pro.ui.components.SectionHeader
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
    onOpenSms: () -> Unit,
    onOpenDeviceSpecs: () -> Unit
) {
    val sinrQuality = qualityInfo("sinr", state.sinr)
    val rsrpQuality = qualityInfo("rsrp", state.rsrp)
    val rsrqQuality = qualityInfo("rsrq", state.rsrq)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Network Status Card
        item(key = "hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF142038), Color(0xFF0E1627))
                        )
                    )
                    .border(1.dp, CyberColors.Cyan.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                    .padding(15.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CyberColors.BgInner)
                                    .border(1.dp, CyberColors.Border, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                SignalBarsIndicator(level = state.signalLevel, maxHeight = 16.dp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${state.operatorName} · ${state.networkMode}",
                                    color = CyberColors.TextMain,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "WAN ${state.wanIp} · Up ${state.uptimeText}",
                                    color = CyberColors.TextMuted,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        StatusPill(
                            text = if (state.caActive) "LTE+ CA" else "Single",
                            dotColor = if (state.caActive) CyberColors.BlueLight else CyberColors.TextMuted,
                            textColor = if (state.caActive) CyberColors.BlueLight else CyberColors.TextMuted,
                            bgColor = if (state.caActive) CyberColors.Blue.copy(alpha = 0.16f) else CyberColors.BgInner,
                            borderColor = if (state.caActive) CyberColors.Blue.copy(alpha = 0.45f) else CyberColors.Border
                        )
                    }

                    HorizontalDivider(color = CyberColors.BorderSubtle)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Band B${state.band} · ${state.bandwidth} MHz · ${state.signalLevel}/5 ${state.signalLabel}",
                            color = CyberColors.TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyberColors.Cyan.copy(alpha = 0.12f))
                                .border(1.dp, CyberColors.Cyan.copy(alpha = 0.32f), RoundedCornerShape(8.dp))
                                .clickable { onOpenSms() }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Sms, contentDescription = null, tint = CyberColors.Cyan, modifier = Modifier.size(13.dp))
                            Text(
                                text = "${state.smsUnread} Unread",
                                color = CyberColors.Cyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Signal Warning Banner
        if (sinrQuality.second == CyberColors.RedLight || rsrpQuality.second == CyberColors.RedLight) {
            item(key = "warning") {
                val warnings = buildList {
                    if (sinrQuality.second == CyberColors.RedLight) add("Low SINR (${state.sinr?.toInt()} dB)")
                    if (rsrpQuality.second == CyberColors.RedLight) add("Weak RSRP (${state.rsrp?.toInt()} dBm)")
                }.joinToString(" · ")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CyberColors.Red.copy(alpha = 0.14f))
                        .border(1.dp, CyberColors.Red.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = CyberColors.RedLight, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Signal Warning: $warnings",
                        color = Color(0xFFFECACA),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2
                    )
                }
            }
        }

        // Row 1: 2x2 Signal & System KPI Cards
        item(key = "kpis") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiSparkCard(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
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
                        modifier = Modifier.weight(1f).fillMaxHeight(),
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiSparkCard(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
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
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        title = "CPU / RAM",
                        badge = if (state.fwVersion != "-") "v${state.fwVersion}" else "-",
                        badgeColor = CyberColors.TextMuted,
                        value = state.cpuUsage?.let { String.format(Locale.US, "%.1f", it) } ?: "-",
                        unit = "%",
                        valueColor = CyberColors.TextMain,
                        subText = "Free ${state.freeRamMb} · Flash ${state.freeFlashMb}",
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

        // Row 2: Live Throughput Gauges
        item(key = "gauges") {
            CyberCard {
                SectionHeader(
                    title = "LIVE THROUGHPUT",
                    icon = Icons.Rounded.Speed,
                    iconTint = CyberColors.Cyan,
                    trailing = {
                        Text(
                            text = "${state.bandwidth} MHz",
                            color = CyberColors.Cyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            softWrap = false
                        )
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OoklaSpeedGauge(
                        title = "DOWNLOAD",
                        icon = Icons.Rounded.ArrowDownward,
                        mbps = state.dlMbps,
                        colorStart = CyberColors.CyanDark,
                        colorEnd = CyberColors.Cyan,
                        modifier = Modifier.weight(1f)
                    )
                    OoklaSpeedGauge(
                        title = "UPLOAD",
                        icon = Icons.Rounded.ArrowUpward,
                        mbps = state.ulMbps,
                        colorStart = CyberColors.PurpleDark,
                        colorEnd = CyberColors.PurpleLight,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = CyberColors.BorderSubtle)
                Spacer(modifier = Modifier.height(10.dp))

                val (pDlV, pDlU) = formatMbpsAuto(state.peakDlMbps)
                val (pUlV, pUlU) = formatMbpsAuto(state.peakUlMbps)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryStat("PEAK DL", "$pDlV $pDlU", CyberColors.Cyan, Modifier.weight(1f))
                    SummaryStat("PEAK UL", "$pUlV $pUlU", CyberColors.PurpleLight, Modifier.weight(1f))
                    SummaryStat("TOTAL DL", state.totalDlText, CyberColors.TextMain, Modifier.weight(1f))
                    SummaryStat("TOTAL UL", state.totalUlText, CyberColors.TextMain, Modifier.weight(1f))
                }
            }
        }

        // Row 3: Speed History Area Chart
        item(key = "speed_chart") {
            CyberCard {
                SectionHeader(
                    title = "SPEED HISTORY",
                    icon = Icons.Rounded.NetworkCheck,
                    iconTint = CyberColors.BlueLight,
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            LegendItem(Icons.Rounded.ArrowDownward, state.dlSpeedRaw, CyberColors.Cyan)
                            LegendItem(Icons.Rounded.ArrowUpward, state.ulSpeedRaw, CyberColors.PurpleLight)
                        }
                    }
                )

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
                        .height(145.dp)
                )
            }
        }

        // Row 4: Signal Telemetry Area Chart
        item(key = "signal_chart") {
            CyberCard {
                SectionHeader(
                    title = "SIGNAL TELEMETRY",
                    icon = Icons.Rounded.SignalCellularAlt,
                    iconTint = CyberColors.GreenLight,
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            DotLegend("SINR", CyberColors.Cyan)
                            DotLegend("RSRP", CyberColors.PurpleLight)
                            DotLegend("RSRQ", CyberColors.GreenLight)
                        }
                    }
                )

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
                        .height(148.dp)
                )
            }
        }

        // Row 5: Cellular & CA Quick Summary
        item(key = "cellular_ca") {
            CyberCard {
                SectionHeader(
                    title = "CELLULAR & CA",
                    icon = Icons.Rounded.CellTower,
                    iconTint = CyberColors.Cyan,
                    trailing = {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyberColors.BgCardElevated)
                                .border(1.dp, CyberColors.Border, RoundedCornerShape(8.dp))
                                .clickable { onOpenDeviceSpecs() }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Full Specs", color = CyberColors.Cyan, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = CyberColors.Cyan, modifier = Modifier.size(12.dp))
                        }
                    }
                )

                if (state.caCombo != "-") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberColors.Cyan.copy(alpha = 0.08f))
                            .border(1.dp, CyberColors.Cyan.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "CA Combo: ${state.caCombo}",
                            color = CyberColors.Cyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
                            value = "B${state.band} (${state.bandwidth} MHz)"
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailTile(modifier = Modifier.weight(1f), label = "PCI / CELL ID", value = "${state.pci} / ${state.cellId}")
                        DetailTile(modifier = Modifier.weight(1f), label = "eNodeB / TAC", value = "${state.enodebId} / ${state.tac}")
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailTile(modifier = Modifier.weight(1f), label = "DL / UL MCS", value = "${state.dlMcs} / ${state.ulMcs}")
                        DetailTile(
                            modifier = Modifier.weight(1f),
                            label = "SEC CA RSRP / SINR",
                            value = if (state.secRsrp.isNotEmpty()) "${state.secRsrp} dBm / ${state.secSinr.ifEmpty { "-" }} dB" else "Inactive"
                        )
                    }
                }
            }
        }

        // Row 6: 4G Frequency Band Lock (CMD 161)
        item(key = "band_lock") {
            CyberCard {
                SectionHeader(
                    title = "4G BAND LOCK",
                    icon = Icons.Rounded.Tune,
                    iconTint = CyberColors.BlueLight,
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(CyberColors.BgInner)
                                    .border(1.dp, CyberColors.Border, RoundedCornerShape(7.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Mask: $bandHexMask",
                                    color = CyberColors.Cyan,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    softWrap = false
                                )
                            }
                            Switch(
                                checked = state.band4gEnabled,
                                onCheckedChange = onToggleBand4g,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = CyberColors.Blue,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = Color(0xFF263248)
                                )
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                val row1 = MainViewModel.SUPPORTED_4G_BANDS.take(4)
                val row2 = MainViewModel.SUPPORTED_4G_BANDS.drop(4)

                Column(
                    modifier = Modifier.alpha(if (state.band4gEnabled) 1f else 0.45f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row1.forEach { b ->
                            ModernBandTile(
                                band = b,
                                selected = state.selectedBands.contains(b),
                                enabled = state.band4gEnabled,
                                onToggle = { onToggleBand(b) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row2.forEach { b ->
                            ModernBandTile(
                                band = b,
                                selected = state.selectedBands.contains(b),
                                enabled = state.band4gEnabled,
                                onToggle = { onToggleBand(b) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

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
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = onSaveBandLock,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Blue)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Apply Lock", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(start = 12.dp, end = 12.dp, top = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, color = CyberColors.TextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                    Text(badge, color = badgeColor, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }

                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 4.dp)) {
                    Text(value, color = valueColor, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(unit, color = CyberColors.TextMuted, fontSize = 11.5.sp, modifier = Modifier.padding(bottom = 4.dp))
                }

                Text(
                    text = subText,
                    color = CyberColors.TextMuted,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("AVG $avgText", color = CyberColors.TextMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Medium)
                Text("MAX $peakText", color = CyberColors.TextMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Medium)
            }
        }

        SparklineChart(
            data = history,
            minVal = minVal,
            maxVal = maxVal,
            lineColor = lineColor,
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        )
    }
}

@Composable
private fun LegendItem(icon: ImageVector, text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
        Text(text, color = color, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun DotLegend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(label, color = color, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SummaryStat(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(label, color = CyberColors.TextMuted, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, color = color, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            .clip(RoundedCornerShape(10.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(label, color = CyberColors.TextMuted, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp, maxLines = 1)
        Spacer(modifier = Modifier.height(4.dp))
        if (content != null) {
            content()
        } else {
            Text(
                text = value ?: "-",
                color = CyberColors.TextMain,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ModernBandTile(
    band: Int,
    selected: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) CyberColors.Blue.copy(alpha = 0.22f) else CyberColors.BgInner
    val border = if (selected) CyberColors.Blue else CyberColors.Border
    val txtColor = if (selected) Color.White else CyberColors.TextSecondary

    Row(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled) { onToggle() }
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = CyberColors.BlueLight, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text("B$band", color = txtColor, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
