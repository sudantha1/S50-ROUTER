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
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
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
    onToggleBand4g: (Boolean) -> Unit,
    onToggleBand: (Int) -> Unit,
    onSaveBandLock: () -> Unit,
    onOpenClients: () -> Unit,
    onOpenSms: () -> Unit,
    onOpenDeviceSpecs: () -> Unit
) {
    var chartTab by remember { mutableIntStateOf(0) } // 0 = Speed, 1 = Signal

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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Model & Firmware Header Strip (Matches Video Top Strip)
        item(key = "header_strip") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = state.boardModel.uppercase(Locale.US),
                            color = CyberColors.TextMain,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "PRO",
                            color = CyberColors.CyanLight,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = "FW: ${state.fwVersion} · HW: ${state.hwVersion}",
                        color = CyberColors.TextMuted,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (state.caActive) CyberColors.Green.copy(alpha = 0.16f) else CyberColors.BgCardElevated)
                            .border(
                                1.dp,
                                if (state.caActive) CyberColors.Green.copy(alpha = 0.45f) else CyberColors.Border,
                                RoundedCornerShape(999.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (state.caActive) "LTE+ · CA Active" else "${state.networkMode} · Single",
                            color = if (state.caActive) CyberColors.GreenLight else CyberColors.TextSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            softWrap = false
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "PCI: ${state.pci} · EARFCN: ${state.freq}",
                        color = CyberColors.TextMuted,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // 2. Live Network Topology Card (Signature Element from Video)
        item(key = "topology_bar") {
            CyberCard(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left Node: Operator & Signal
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = state.networkMode,
                            color = CyberColors.CyanLight,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        SignalBarsIndicator(level = state.signalLevel, barWidth = 4.dp, maxHeight = 20.dp)
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = state.operatorName,
                            color = CyberColors.TextSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Connector: Live DL / UL Speed Arrows
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1.1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = CyberColors.CyanLight, modifier = Modifier.size(11.dp))
                            Text(
                                text = state.ulSpeedRaw,
                                color = CyberColors.CyanLight,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .height(2.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(CyberColors.Green.copy(alpha = 0.55f))
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = CyberColors.GreenLight, modifier = Modifier.size(11.dp))
                            Text(
                                text = state.dlSpeedRaw,
                                color = CyberColors.GreenLight,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Center Node: Router Icon
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(0.95f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CyberColors.BgInner)
                                .border(1.5.dp, CyberColors.CyanLight.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Router, contentDescription = null, tint = CyberColors.CyanLight, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("My Router", color = CyberColors.TextMain, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    // Right Node: Connected Devices Box (Clickable)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(0.95f)
                            .clickable { onOpenClients() }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CyberColors.BgInner)
                                .border(1.5.dp, CyberColors.Border, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${state.clients.size}",
                                color = CyberColors.CyanLight,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Devices", color = CyberColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = CyberColors.BorderSubtle)
                Spacer(modifier = Modifier.height(9.dp))

                // Bottom Topology Strip: Wi-Fi Bands, WAN IP, SMS Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        MiniRadioBadge(
                            text = "2.4G",
                            active = configState.wifi24Basic.wifiOpen,
                            color = CyberColors.GreenLight
                        )
                        MiniRadioBadge(
                            text = "5G",
                            active = configState.wifi5Basic.wifiOpen,
                            color = CyberColors.CyanLight
                        )
                        Text(
                            text = "WAN ${state.wanIp}",
                            color = CyberColors.TextMuted,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberColors.Cyan.copy(alpha = 0.14f))
                            .border(1.dp, CyberColors.Cyan.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .clickable { onOpenSms() }
                            .padding(horizontal = 8.dp, vertical = 3.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Sms, contentDescription = null, tint = CyberColors.CyanLight, modifier = Modifier.size(12.dp))
                        Text(
                            text = "${state.smsUnread}",
                            color = CyberColors.CyanLight,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 3. Compact Cellular Spec Sheet (Matches Video Info Row)
        item(key = "cell_specs") {
            CyberCard(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CELLULAR OVERVIEW",
                        color = CyberColors.TextMuted,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .clickable { onOpenDeviceSpecs() }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("Full Specs", color = CyberColors.CyanLight, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = CyberColors.CyanLight, modifier = Modifier.size(12.dp))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CompactSpecItem("CELL ID", state.cellId, Modifier.weight(1f))
                        CompactSpecItem("eNB ID", state.enodebId, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CompactSpecItem("ISP / PLMN", "${state.plmn} · ${state.operatorName}", Modifier.weight(1f))
                        CompactSpecItem("WIDTH", "${state.bandwidth} MHz", Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CompactSpecItem("BAND", "B${state.band} (EARFCN ${state.freq})", Modifier.weight(1f), CyberColors.CyanLight)
                        CompactSpecItem("CQI / MCS", "${state.cqi} / ${state.dlMcs}·${state.ulMcs}", Modifier.weight(1f))
                    }
                }
            }
        }

        // 4. 4G LTE SIGNAL — 2x2 Animated Circular Ring Gauges (Signature Video Style)
        item(key = "lte_signal_rings") {
            CyberCard {
                SectionHeader(
                    title = "4G LTE SIGNAL",
                    icon = Icons.Rounded.SignalCellularAlt,
                    iconTint = CyberColors.GreenLight,
                    trailing = {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(CyberColors.Blue.copy(alpha = 0.18f))
                                .border(1.dp, CyberColors.Blue.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (state.caActive) "CA (B${state.band})" else "Band B${state.band}",
                                color = CyberColors.BlueLight,
                                fontSize = 10.sp,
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

        // 5. Secondary CA Carrier Signal Card (Styled like Video's 2nd Signal Card)
        item(key = "ca_secondary") {
            CyberCard(
                modifier = Modifier.alpha(if (state.caActive) 1f else 0.6f),
                borderColor = if (state.caActive) CyberColors.Purple.copy(alpha = 0.35f) else CyberColors.Border
            ) {
                SectionHeader(
                    title = "CA SECONDARY CARRIER",
                    icon = Icons.Rounded.Bolt,
                    iconTint = if (state.caActive) CyberColors.PurpleLight else CyberColors.TextMuted,
                    trailing = {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (state.caActive) CyberColors.Purple.copy(alpha = 0.16f)
                                    else CyberColors.Amber.copy(alpha = 0.14f)
                                )
                                .border(
                                    1.dp,
                                    if (state.caActive) CyberColors.Purple.copy(alpha = 0.45f)
                                    else CyberColors.Amber.copy(alpha = 0.4f),
                                    RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (state.caActive) state.caCombo else "Standby / Single",
                                color = if (state.caActive) CyberColors.PurpleLight else CyberColors.AmberLight,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniCaPill("RSRP", if (state.secRsrp.isNotEmpty()) "${state.secRsrp} dBm" else "-", CyberColors.GreenLight, Modifier.weight(1f))
                    MiniCaPill("SINR", if (state.secSinr.isNotEmpty()) "${state.secSinr} dB" else "-", CyberColors.CyanLight, Modifier.weight(1f))
                    MiniCaPill("RSRQ", if (state.secRsrq.isNotEmpty()) "${state.secRsrq} dB" else "-", CyberColors.AmberLight, Modifier.weight(1f))
                    MiniCaPill("EARFCN", state.secFreq.ifEmpty { "-" }, CyberColors.PurpleLight, Modifier.weight(1f))
                }
            }
        }

        // 6. DATA LIVE SPEED & TRAFFIC — 2x2 Circular Ring Gauges (Signature Video Style)
        item(key = "speed_traffic_rings") {
            CyberCard {
                SectionHeader(
                    title = "DATA LIVE SPEED & USAGE",
                    icon = Icons.Rounded.Speed,
                    iconTint = CyberColors.CyanLight,
                    trailing = {
                        Text(
                            text = "Up: ${state.runningTimeClock}",
                            color = CyberColors.CyanLight,
                            fontSize = 10.5.sp,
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
                            topTitleColor = CyberColors.GreenLight,
                            label = "",
                            valueText = dlVal,
                            unitText = dlUnit,
                            subText = formatByteRate(state.dlMbps),
                            progress = dlRingProg,
                            ringColor = CyberColors.CyanLight,
                            modifier = Modifier.weight(1f)
                        )
                        CircularRingGauge(
                            topTitle = "Uploading Speed",
                            topTitleColor = CyberColors.RedLight,
                            label = "",
                            valueText = ulVal,
                            unitText = ulUnit,
                            subText = formatByteRate(state.ulMbps),
                            progress = ulRingProg,
                            ringColor = CyberColors.RedLight,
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
                            ringColor = CyberColors.Cyan,
                            modifier = Modifier.weight(1f)
                        )
                        CircularRingGauge(
                            topTitle = "Session Upload",
                            topTitleColor = CyberColors.TextSecondary,
                            label = "",
                            valueText = sessUlVal,
                            unitText = sessUlUnit,
                            progress = 0.45f,
                            ringColor = CyberColors.Amber,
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
                    CompactStatCol("PEAK DL", "$pDlV $pDlU", CyberColors.CyanLight, Modifier.weight(1f))
                    CompactStatCol("PEAK UL", "$pUlV $pUlU", CyberColors.AmberLight, Modifier.weight(1f))
                    CompactStatCol("HISTORICAL", histStr, CyberColors.GreenLight, Modifier.weight(1f))
                }
            }
        }

        // 7. Live Telemetry Graphs (Clean 2-Tab Switcher inside One Card for Smooth Scrolling)
        item(key = "live_graphs") {
            CyberCard {
                SectionHeader(
                    title = "LIVE TELEMETRY",
                    icon = Icons.Rounded.NetworkCheck,
                    iconTint = CyberColors.BlueLight
                )
                Spacer(modifier = Modifier.height(10.dp))

                SegmentedTabRow(
                    items = listOf(
                        "Speed History" to Icons.Rounded.Speed,
                        "Signal History" to Icons.Rounded.SignalCellularAlt
                    ),
                    selectedIndex = chartTab,
                    accent = CyberColors.CyanLight,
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
                            ChartSeries(state.dlHistory, CyberColors.CyanLight, 0f, maxSpd),
                            ChartSeries(state.ulHistory, CyberColors.Amber, 0f, maxSpd)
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
                            .height(142.dp)
                    )
                } else {
                    MultiAreaChart(
                        series = listOf(
                            ChartSeries(state.sinrHistory, CyberColors.CyanLight, -5f, 30f),
                            ChartSeries(state.rsrpHistory, CyberColors.Green, -120f, -60f),
                            ChartSeries(state.rsrqHistory, CyberColors.Amber, -20f, -3f)
                        ),
                        yAxisMin = -5f,
                        yAxisMax = 30f,
                        yFormatter = { v -> "${v.toInt()} dB" },
                        timeLabels = state.timeLabels,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(142.dp)
                    )
                }
            }
        }

        // 8. 4G Network Band Lock Card (Matches Video's Band Lock Section)
        item(key = "band_lock") {
            CyberCard {
                SectionHeader(
                    title = "4G NETWORK BAND LOCK",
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
                                Text("Mask: $bandHexMask", color = CyberColors.CyanLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Switch(
                                checked = state.band4gEnabled,
                                onCheckedChange = onToggleBand4g,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = CyberColors.Blue,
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
                    fontSize = 11.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))

                GradientActionButton(
                    text = "Apply Band Lock",
                    icon = Icons.Rounded.Check,
                    colors = listOf(CyberColors.Blue, CyberColors.Cyan),
                    onClick = onSaveBandLock
                )
            }
        }
    }
}

@Composable
private fun MiniRadioBadge(text: String, active: Boolean, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) color.copy(alpha = 0.14f) else CyberColors.BgInner)
            .border(1.dp, if (active) color.copy(alpha = 0.35f) else CyberColors.BorderSubtle, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(if (active) color else CyberColors.TextMuted))
        Text(text, color = if (active) color else CyberColors.TextMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, softWrap = false)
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
            .clip(RoundedCornerShape(8.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = CyberColors.TextMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, softWrap = false)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = value.ifBlank { "-" },
            color = valueColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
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
            .padding(horizontal = 7.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = CyberColors.TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(3.dp))
        Text(value, color = color, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CompactStatCol(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = CyberColors.TextMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    val bg = if (selected) CyberColors.Blue.copy(alpha = 0.22f) else CyberColors.BgInner
    val border = if (selected) CyberColors.Blue else CyberColors.Border
    val fg = if (selected) Color.White else CyberColors.TextSecondary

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
            Icon(Icons.Rounded.Check, contentDescription = null, tint = CyberColors.CyanLight, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text("B$band", color = fg, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
            v >= -75f -> CyberColors.Green
            v >= -90f -> CyberColors.Amber
            else -> CyberColors.Red
        }
        "rsrq" -> when {
            v >= -10f -> CyberColors.Green
            v >= -15f -> CyberColors.Amber
            else -> CyberColors.Red
        }
        "rsrp" -> when {
            v >= -90f -> CyberColors.Green
            v >= -105f -> CyberColors.Amber
            else -> CyberColors.Red
        }
        "sinr" -> when {
            v >= 13f -> CyberColors.Green
            v >= 5f -> CyberColors.Amber
            else -> CyberColors.Red
        }
        else -> CyberColors.CyanLight
    }
}
