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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zlt.s50pro.data.NetworkConfigUiState
import com.zlt.s50pro.data.RouterUiState
import com.zlt.s50pro.ui.components.ChartSeries
import com.zlt.s50pro.ui.components.CircularRingGauge
import com.zlt.s50pro.ui.components.CyberCard
import com.zlt.s50pro.ui.components.GradientActionButton
import com.zlt.s50pro.ui.components.MultiAreaChart
import com.zlt.s50pro.ui.components.SectionHeader
import com.zlt.s50pro.ui.components.SegmentedTabRow
import com.zlt.s50pro.ui.components.SignalBarsIndicator
import com.zlt.s50pro.ui.components.formatByteRate
import com.zlt.s50pro.ui.components.formatMbpsAuto
import com.zlt.s50pro.ui.theme.CyberColors
import com.zlt.s50pro.viewmodel.MainViewModel
import java.util.Locale

@Composable
fun DashboardScreen(
    state: RouterUiState,
    configState: NetworkConfigUiState,
    bandHexMask: String,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onToggleBand4g: (Boolean) -> Unit,
    onToggleBand: (Int) -> Unit,
    onSaveBandLock: () -> Unit,
    onOpenClients: () -> Unit,
    onOpenSms: () -> Unit,
    onOpenDeviceSpecs: () -> Unit
) {
    var chartTab by remember { mutableIntStateOf(0) }

    val rssiFloat = state.rssi.toFloatOrNull()
    val rssiProg = rssiFloat?.let { ((it + 110f) / 60f).coerceIn(0.06f, 1f) } ?: 0f
    val rsrqProg = state.rsrq?.let { ((it + 20f) / 17f).coerceIn(0.06f, 1f) } ?: 0f
    val rsrpProg = state.rsrp?.let { ((it + 120f) / 55f).coerceIn(0.06f, 1f) } ?: 0f
    val sinrProg = state.sinr?.let { ((it + 5f) / 35f).coerceIn(0.06f, 1f) } ?: 0f

    val rssiColor = metricColor("rssi", rssiFloat)
    val rsrqColor = metricColor("rsrq", state.rsrq)
    val rsrpColor = metricColor("rsrp", state.rsrp)
    val sinrColor = metricColor("sinr", state.sinr)

    val (dlVal, dlUnit) = formatMbpsAuto(state.dlMbps)
    val (ulVal, ulUnit) = formatMbpsAuto(state.ulMbps)
    val dlRingProg = (state.dlMbps / 100f).coerceIn(if (state.dlMbps > 0f) 0.05f else 0f, 1f)
    val ulRingProg = (state.ulMbps / 50f).coerceIn(if (state.ulMbps > 0f) 0.05f else 0f, 1f)

    val (sessDlVal, sessDlUnit) = splitValueUnit(state.totalDlText)
    val (sessUlVal, sessUlUnit) = splitValueUnit(state.totalUlText)

    val cleanOperator = remember(state.operatorName) {
        state.operatorName.replace(Regex("\\s+internet$", RegexOption.IGNORE_CASE), "").trim()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Sleek Structured Home Header (Cleanly aligned beside top-right 3-dots glass button)
        item(key = "header_strip") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 56.dp, top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = state.boardModel.uppercase(Locale.US),
                        color = CyberColors.TextMain,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(CyberColors.Primary.copy(alpha = 0.14f))
                            .border(1.dp, CyberColors.Primary.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
                            .padding(horizontal = 8.dp, vertical = 2.5.dp)
                    ) {
                        Text(
                            text = "PRO",
                            color = CyberColors.Primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            softWrap = false
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (state.caActive) CyberColors.Secondary.copy(alpha = 0.14f) else CyberColors.BgCardElevated)
                            .border(
                                1.dp,
                                if (state.caActive) CyberColors.Secondary.copy(alpha = 0.4f) else CyberColors.Border,
                                RoundedCornerShape(999.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 2.5.dp)
                    ) {
                        Text(
                            text = if (state.caActive) "LTE+ CA" else state.networkMode,
                            color = if (state.caActive) CyberColors.Secondary else CyberColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            softWrap = false
                        )
                    }
                }

                // Compact Metadata Pills (replaces raw stacked text lines)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeaderMetaPill("FW ${state.fwVersion}")
                    HeaderMetaPill("HW ${state.hwVersion}")
                    HeaderMetaPill("Up ${state.uptimeText}", CyberColors.Primary)
                }
            }
        }

        // 2. Live Network Topology Card
        item(key = "topology_bar") {
            CyberCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1.05f)
                    ) {
                        Text(
                            text = state.networkMode,
                            color = CyberColors.Primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        SignalBarsIndicator(level = state.signalLevel, barWidth = 5.dp, maxHeight = 24.dp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = cleanOperator,
                            color = CyberColors.TextSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1.15f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = CyberColors.Primary, modifier = Modifier.size(14.dp))
                            Text(
                                text = state.ulSpeedRaw,
                                color = CyberColors.Primary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(CyberColors.Secondary.copy(alpha = 0.65f))
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = CyberColors.Secondary, modifier = Modifier.size(14.dp))
                            Text(
                                text = state.dlSpeedRaw,
                                color = CyberColors.Secondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(0.95f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(CyberColors.BgInner)
                                .border(1.5.dp, CyberColors.Primary.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Router, contentDescription = null, tint = CyberColors.Primary, modifier = Modifier.size(27.dp))
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text("Router", color = CyberColors.TextMain, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(0.95f)
                            .clickable { onOpenClients() }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(CyberColors.BgInner)
                                .border(1.5.dp, CyberColors.Border, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${state.clients.size}",
                                color = CyberColors.Primary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text("Devices", color = CyberColors.TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(13.dp))
                HorizontalDivider(color = CyberColors.BorderSubtle)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                        MiniRadioBadge("2.4G", configState.wifi24Basic.wifiOpen, CyberColors.Secondary)
                        MiniRadioBadge("5G", configState.wifi5Basic.wifiOpen, CyberColors.Primary)
                        Text(
                            text = "WAN ${state.wanIp}",
                            color = CyberColors.TextMuted,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(CyberColors.Primary.copy(alpha = 0.14f))
                            .border(1.dp, CyberColors.Primary.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
                            .clickable { onOpenSms() }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Sms, contentDescription = null, tint = CyberColors.Primary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${state.smsUnread}",
                            color = CyberColors.Primary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 3. Compact Cellular Spec Sheet (Zero truncation on any tile)
        item(key = "cell_specs") {
            CyberCard(contentPadding = 15.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CELLULAR OVERVIEW",
                        color = CyberColors.TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenDeviceSpecs() }
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Full Specs", color = CyberColors.Primary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = CyberColors.Primary, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CompactSpecItem("CELL ID", state.cellId, Modifier.weight(1f))
                        CompactSpecItem("eNB ID", state.enodebId, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CompactSpecItem("PCI", "${state.pci} (${state.plmn})", Modifier.weight(1f))
                        CompactSpecItem("WIDTH", "${state.bandwidth} MHz", Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CompactSpecItem("BAND", "B${state.band} (${state.freq})", Modifier.weight(1f), CyberColors.Primary)
                        CompactSpecItem("MCS", "${state.dlMcs}/${state.ulMcs} · Q${state.cqi}", Modifier.weight(1f))
                    }
                }
            }
        }

        // 4. 4G LTE SIGNAL — 2x2 Circular Ring Gauges
        item(key = "lte_signal_rings") {
            CyberCard {
                SectionHeader(
                    title = "4G LTE SIGNAL",
                    icon = Icons.Rounded.SignalCellularAlt,
                    iconTint = CyberColors.Secondary,
                    trailing = {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(CyberColors.Primary.copy(alpha = 0.14f))
                                .border(1.dp, CyberColors.Primary.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (state.caActive) "CA (B${state.band})" else "Band B${state.band}",
                                color = CyberColors.Primary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                softWrap = false
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularRingGauge(
                            label = "RSSI",
                            valueText = state.rssi,
                            unitText = "dBm",
                            progress = rssiProg,
                            ringColor = rssiColor,
                            modifier = Modifier.weight(1f)
                        )
                        CircularRingGauge(
                            label = "RSRQ",
                            valueText = state.rsrq?.toInt()?.toString() ?: "-",
                            unitText = "dB",
                            progress = rsrqProg,
                            ringColor = rsrqColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularRingGauge(
                            label = "RSRP",
                            valueText = state.rsrp?.toInt()?.toString() ?: "-",
                            unitText = "dBm",
                            progress = rsrpProg,
                            ringColor = rsrpColor,
                            modifier = Modifier.weight(1f)
                        )
                        CircularRingGauge(
                            label = "SINR",
                            valueText = state.sinr?.toInt()?.toString() ?: "-",
                            unitText = "dB",
                            progress = sinrProg,
                            ringColor = sinrColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 5. Secondary CA Carrier Signal Card
        item(key = "ca_secondary") {
            CyberCard(
                modifier = Modifier.alpha(if (state.caActive) 1f else 0.65f),
                borderColor = if (state.caActive) CyberColors.Secondary.copy(alpha = 0.35f) else CyberColors.Border
            ) {
                SectionHeader(
                    title = "CA SECONDARY CARRIER",
                    icon = Icons.Rounded.Bolt,
                    iconTint = if (state.caActive) CyberColors.Secondary else CyberColors.TextMuted,
                    trailing = {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (state.caActive) CyberColors.Secondary.copy(alpha = 0.14f)
                                    else CyberColors.BgCardElevated
                                )
                                .border(
                                    1.dp,
                                    if (state.caActive) CyberColors.Secondary.copy(alpha = 0.4f)
                                    else CyberColors.Border,
                                    RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (state.caActive) state.caCombo else "Standby",
                                color = if (state.caActive) CyberColors.Secondary else CyberColors.TextMuted,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniCaPill("RSRP", if (state.secRsrp.isNotEmpty()) "${state.secRsrp} dBm" else "-", CyberColors.Secondary, Modifier.weight(1f))
                    MiniCaPill("SINR", if (state.secSinr.isNotEmpty()) "${state.secSinr} dB" else "-", CyberColors.Primary, Modifier.weight(1f))
                    MiniCaPill("RSRQ", if (state.secRsrq.isNotEmpty()) "${state.secRsrq} dB" else "-", CyberColors.TextMain, Modifier.weight(1f))
                    MiniCaPill("EARFCN", state.secFreq.ifEmpty { "-" }, CyberColors.Primary, Modifier.weight(1f))
                }
            }
        }

        // 6. DATA LIVE SPEED & USAGE — 2x2 Circular Ring Gauges
        item(key = "speed_traffic_rings") {
            CyberCard {
                SectionHeader(
                    title = "DATA LIVE SPEED & USAGE",
                    icon = Icons.Rounded.Speed,
                    iconTint = CyberColors.Primary,
                    trailing = {
                        Text(
                            text = "Up: ${state.runningTimeClock}",
                            color = CyberColors.Primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            softWrap = false
                        )
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularRingGauge(
                            topTitle = "Downloading Speed",
                            topTitleColor = CyberColors.Primary,
                            label = "",
                            valueText = dlVal,
                            unitText = dlUnit,
                            subText = formatByteRate(state.dlMbps),
                            progress = dlRingProg,
                            ringColor = CyberColors.Primary,
                            modifier = Modifier.weight(1f)
                        )
                        CircularRingGauge(
                            topTitle = "Uploading Speed",
                            topTitleColor = CyberColors.Secondary,
                            label = "",
                            valueText = ulVal,
                            unitText = ulUnit,
                            subText = formatByteRate(state.ulMbps),
                            progress = ulRingProg,
                            ringColor = CyberColors.Secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularRingGauge(
                            topTitle = "Session Download",
                            topTitleColor = CyberColors.TextSecondary,
                            label = "",
                            valueText = sessDlVal,
                            unitText = sessDlUnit,
                            progress = 0.72f,
                            ringColor = CyberColors.Primary,
                            modifier = Modifier.weight(1f)
                        )
                        CircularRingGauge(
                            topTitle = "Session Upload",
                            topTitleColor = CyberColors.TextSecondary,
                            label = "",
                            valueText = sessUlVal,
                            unitText = sessUlUnit,
                            progress = 0.45f,
                            ringColor = CyberColors.Secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = CyberColors.BorderSubtle)
                Spacer(modifier = Modifier.height(10.dp))

                val (pDlV, pDlU) = formatMbpsAuto(state.peakDlMbps)
                val (pUlV, pUlU) = formatMbpsAuto(state.peakUlMbps)
                val histStr = if (state.historicalFlowMb >= 1024f) {
                    String.format(Locale.US, "%.1f GB", state.historicalFlowMb / 1024f)
                } else {
                    String.format(Locale.US, "%.0f MB", state.historicalFlowMb)
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactStatCol("PEAK DL", "$pDlV $pDlU", CyberColors.Primary, Modifier.weight(1f))
                    CompactStatCol("PEAK UL", "$pUlV $pUlU", CyberColors.Secondary, Modifier.weight(1f))
                    CompactStatCol("HISTORICAL", histStr, CyberColors.TextMain, Modifier.weight(1f))
                }
            }
        }

        // 7. Live Telemetry Graphs
        item(key = "live_graphs") {
            CyberCard {
                SectionHeader(
                    title = "LIVE TELEMETRY",
                    icon = Icons.Rounded.NetworkCheck,
                    iconTint = CyberColors.Primary
                )
                Spacer(modifier = Modifier.height(10.dp))

                SegmentedTabRow(
                    items = listOf(
                        "Speed History" to Icons.Rounded.Speed,
                        "Signal History" to Icons.Rounded.SignalCellularAlt
                    ),
                    selectedIndex = chartTab,
                    accent = CyberColors.Primary,
                    onSelect = { chartTab = it }
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (chartTab == 0) {
                    val maxSpd = maxOf(
                        1f,
                        state.dlHistory.maxOrNull() ?: 0f,
                        state.ulHistory.maxOrNull() ?: 0f
                    ) * 1.15f
                    MultiAreaChart(
                        series = listOf(
                            ChartSeries(state.dlHistory, CyberColors.Primary, 0f, maxSpd),
                            ChartSeries(state.ulHistory, CyberColors.Secondary, 0f, maxSpd)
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
                            .height(155.dp)
                    )
                } else {
                    MultiAreaChart(
                        series = listOf(
                            ChartSeries(state.sinrHistory, CyberColors.Primary, -5f, 30f),
                            ChartSeries(state.rsrpHistory, CyberColors.Secondary, -120f, -60f),
                            ChartSeries(state.rsrqHistory, CyberColors.TextSecondary, -20f, -3f)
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
        }

        // 8. 4G Network Band Lock Card
        item(key = "band_lock") {
            CyberCard {
                SectionHeader(
                    title = "4G NETWORK BAND LOCK",
                    icon = Icons.Rounded.Tune,
                    iconTint = CyberColors.Primary,
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CyberColors.BgInner)
                                    .border(1.dp, CyberColors.Border, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text("Mask: $bandHexMask", color = CyberColors.Primary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Switch(
                                checked = state.band4gEnabled,
                                onCheckedChange = onToggleBand4g,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = CyberColors.PrimaryDark,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = CyberColors.RingTrack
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
                            BandLockChip(b, state.selectedBands.contains(b), state.band4gEnabled, { onToggleBand(b) }, Modifier.weight(1f))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row2.forEach { b ->
                            BandLockChip(b, state.selectedBands.contains(b), state.band4gEnabled, { onToggleBand(b) }, Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = state.bandActionMsg,
                    color = CyberColors.TextMuted,
                    fontSize = 12.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(12.dp))

                GradientActionButton(
                    text = "Apply Band Lock",
                    icon = Icons.Rounded.Check,
                    colors = listOf(CyberColors.PrimaryDark, CyberColors.Primary),
                    onClick = onSaveBandLock
                )
            }
        }
    }
}

@Composable
private fun HeaderMetaPill(text: String, textColor: Color = CyberColors.TextSecondary) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(CyberColors.BgCard)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(7.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun MiniRadioBadge(text: String, active: Boolean, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (active) color.copy(alpha = 0.14f) else CyberColors.BgInner)
            .border(1.dp, if (active) color.copy(alpha = 0.35f) else CyberColors.BorderSubtle, RoundedCornerShape(7.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(if (active) color else CyberColors.TextMuted))
        Text(text, color = if (active) color else CyberColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, softWrap = false)
    }
}

@Composable
private fun CompactSpecItem(
    label: String,
    value: String,
    modifier: Modifier,
    valueColor: Color = CyberColors.TextMain
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(9.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = CyberColors.TextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, softWrap = false)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = value.ifBlank { "-" },
            color = valueColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MiniCaPill(label: String, value: String, color: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 7.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = CyberColors.TextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CompactStatCol(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = CyberColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Spacer(modifier = Modifier.height(3.dp))
        Text(value, color = color, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun BandLockChip(
    band: Int,
    selected: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier
) {
    val bg = if (selected) CyberColors.Primary.copy(alpha = 0.2f) else CyberColors.BgInner
    val border = if (selected) CyberColors.Primary else CyberColors.Border
    val fg = if (selected) Color.White else CyberColors.TextSecondary

    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(11.dp))
            .clickable(enabled = enabled) { onToggle() }
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = CyberColors.Primary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text("B$band", color = fg, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

private fun splitValueUnit(raw: String): Pair<String, String> {
    val parts = raw.trim().split(" ")
    return if (parts.size >= 2) parts[0] to parts[1] else raw to ""
}

private fun metricColor(type: String, v: Float?): Color {
    if (v == null) return CyberColors.TextMuted
    return when (type) {
        "rssi" -> when {
            v >= -75f -> CyberColors.Secondary
            v >= -90f -> CyberColors.Primary
            else -> CyberColors.Danger
        }
        "rsrq" -> when {
            v >= -10f -> CyberColors.Secondary
            v >= -15f -> CyberColors.Primary
            else -> CyberColors.Danger
        }
        "rsrp" -> when {
            v >= -90f -> CyberColors.Secondary
            v >= -105f -> CyberColors.Primary
            else -> CyberColors.Danger
        }
        "sinr" -> when {
            v >= 13f -> CyberColors.Secondary
            v >= 5f -> CyberColors.Primary
            else -> CyberColors.Danger
        }
        else -> CyberColors.Primary
    }
}
