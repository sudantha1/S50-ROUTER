package com.zlt.s50pro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zlt.s50pro.data.RouterUiState
import com.zlt.s50pro.ui.components.AnimatedMetricBar
import com.zlt.s50pro.ui.components.CircularRingGauge
import com.zlt.s50pro.ui.components.CopyableKeyValueRow
import com.zlt.s50pro.ui.components.CyberCard
import com.zlt.s50pro.ui.components.KeyValueRow
import com.zlt.s50pro.ui.components.SectionHeader
import com.zlt.s50pro.ui.components.SegmentedTabRow
import com.zlt.s50pro.ui.components.SignalBarsIndicator
import com.zlt.s50pro.ui.components.SparklineChart
import com.zlt.s50pro.ui.theme.CyberColors
import java.util.Locale

@Composable
fun DeviceWanScreen(
    state: RouterUiState,
    contentPadding: PaddingValues = PaddingValues(14.dp)
) {
    var subTab by remember { mutableIntStateOf(0) } // 0 = Device Info, 1 = WAN & CA

    val cpuPct = (state.cpuUsage ?: 0f).coerceIn(0f, 100f)
    val cpuColor = when {
        cpuPct < 50f -> CyberColors.CyanLight
        cpuPct < 80f -> CyberColors.Amber
        else -> CyberColors.RedLight
    }
    val ramColor = when {
        state.memUsedPercent < 65 -> CyberColors.PurpleLight
        state.memUsedPercent < 85 -> CyberColors.Amber
        else -> CyberColors.RedLight
    }
    val flashColor = when {
        state.flashUsedPercent < 70 -> CyberColors.Green
        state.flashUsedPercent < 88 -> CyberColors.Amber
        else -> CyberColors.RedLight
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "dev_subtabs") {
            SegmentedTabRow(
                items = listOf(
                    "Device & Hardware" to Icons.Rounded.DeveloperBoard,
                    "WAN & CA Details" to Icons.Rounded.CellTower
                ),
                selectedIndex = subTab,
                accent = CyberColors.CyanLight,
                onSelect = { subTab = it }
            )
        }

        if (subTab == 0) {
            // 1. Running Time & Live CPU Sparkline Card
            item(key = "dev_uptime") {
                CyberCard(contentPadding = 0.dp) {
                    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 15.dp)) {
                        SectionHeader(
                            title = "SYSTEM RUNTIME",
                            icon = Icons.Rounded.Schedule,
                            iconTint = CyberColors.CyanLight,
                            trailing = {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(CyberColors.Green.copy(alpha = 0.14f))
                                        .border(1.dp, CyberColors.Green.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(state.systemKernel, color = CyberColors.GreenLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = state.runningTimeClock,
                                    color = CyberColors.CyanLight,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Load Avg: ${state.cpuLoadAvg}",
                                    color = CyberColors.TextMuted,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val peak = state.cpuHistory.maxOrNull()?.let { String.format(Locale.US, "%.1f%%", it) } ?: "-"
                            Text("Peak CPU $peak", color = CyberColors.TextSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SparklineChart(
                        data = state.cpuHistory,
                        minVal = 0f,
                        maxVal = maxOf(35f, (state.cpuHistory.maxOrNull() ?: 35f) * 1.15f),
                        lineColor = CyberColors.CyanLight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    )
                }
            }

            // 2. 3-Ring Hardware Utilization (CPU, RAM, FLASH)
            item(key = "hw_rings") {
                CyberCard {
                    SectionHeader(
                        title = "HARDWARE TELEMETRY",
                        icon = Icons.Rounded.Memory,
                        iconTint = CyberColors.PurpleLight
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularRingGauge(
                            label = "CPU",
                            valueText = state.cpuUsage?.let { String.format(Locale.US, "%.0f", it) } ?: "-",
                            unitText = "%",
                            progress = (cpuPct / 100f).coerceIn(0.04f, 1f),
                            ringColor = cpuColor,
                            ringSize = 94.dp,
                            strokeWidth = 7.dp,
                            modifier = Modifier.weight(1f)
                        )
                        CircularRingGauge(
                            label = "RAM",
                            valueText = "${state.memUsedPercent}",
                            unitText = "%",
                            progress = (state.memUsedPercent / 100f).coerceIn(0.04f, 1f),
                            ringColor = ramColor,
                            ringSize = 94.dp,
                            strokeWidth = 7.dp,
                            modifier = Modifier.weight(1f)
                        )
                        CircularRingGauge(
                            label = "FLASH",
                            valueText = "${state.flashUsedPercent}",
                            unitText = "%",
                            progress = (state.flashUsedPercent / 100f).coerceIn(0.04f, 1f),
                            ringColor = flashColor,
                            ringSize = 94.dp,
                            strokeWidth = 7.dp,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val usedRamMb = ((state.memTotalKb - state.memAvailKb).coerceAtLeast(0)) / 1024f
                    val totalRamMb = state.memTotalKb / 1024f
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("System RAM (${state.memStatus})", color = CyberColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${String.format(Locale.US, "%.1f", usedRamMb)} / ${String.format(Locale.US, "%.1f", totalRamMb)} MB",
                            color = CyberColors.PurpleLight,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    AnimatedMetricBar(state.memUsedPercent, CyberColors.PurpleDark, CyberColors.PurpleLight)
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        "Free: ${state.memFreeKb} kB · Cache: ${state.memCacheKb} kB · tmpfs: ${state.tmpfsKb} kB",
                        color = CyberColors.TextMuted,
                        fontSize = 11.5.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    val usedFlMb = state.flashUsedKb / 1024f
                    val totalFlMb = state.flashTotalKb / 1024f
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("FLASH Storage (${state.flashStatus})", color = CyberColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${String.format(Locale.US, "%.1f", usedFlMb)} / ${String.format(Locale.US, "%.1f", totalFlMb)} MB",
                            color = CyberColors.GreenLight,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    AnimatedMetricBar(state.flashUsedPercent, Color(0xFF059669), CyberColors.GreenLight)
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        "ubi0 Userdata: ${state.flashUsedKb} kB · Free: ${state.flashAvailKb} kB",
                        color = CyberColors.TextMuted,
                        fontSize = 11.5.sp
                    )
                }
            }

            // 3. Device & Version Info
            item(key = "device_version") {
                CyberCard {
                    SectionHeader("DEVICE & VERSION INFO", Icons.Rounded.Storage, CyberColors.CyanLight)
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyValueRow("Model", state.boardModel, CyberColors.CyanLight)
                        KeyValueRow("Software Version", state.fwVersion)
                        KeyValueRow("Hardware Version", state.hwVersion)
                        CopyableKeyValueRow("Serial Number (SN)", state.deviceSn, CyberColors.TextMain)
                        KeyValueRow("Config / Build", state.configVersion, CyberColors.PurpleLight)
                        KeyValueRow("Build Date", state.buildDate)
                        KeyValueRow("Linux Kernel", state.systemKernel)
                        KeyValueRow("ETH0 Firmware", state.eth0FwVersion)
                    }
                }
            }

            // 4. Modem & SIM Info
            item(key = "modem_sim") {
                CyberCard {
                    SectionHeader(
                        title = "MODEM & SIM INFO",
                        icon = Icons.Rounded.SimCard,
                        iconTint = CyberColors.GreenLight,
                        trailing = {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(CyberColors.Green.copy(alpha = 0.14f))
                                    .border(1.dp, CyberColors.Green.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(state.simSlot, color = CyberColors.GreenLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CopyableKeyValueRow("IMEI", state.imei, CyberColors.CyanLight)
                        CopyableKeyValueRow("IMSI", state.imsi)
                        CopyableKeyValueRow("ICCID", state.iccid)
                        CopyableKeyValueRow("MSISDN (Number)", state.msisdn, CyberColors.GreenLight)
                        KeyValueRow("Module Type", state.moduleType)
                        CopyableKeyValueRow("Module SN", state.moduleSn)
                        KeyValueRow("Module Software", state.moduleSoftVer)
                        KeyValueRow("CP Base Version", state.cpBaseVersion)
                    }
                }
            }
        } else {
            // WAN & CA Details Sub-Tab
            item(key = "wan_params") {
                CyberCard {
                    SectionHeader(
                        title = "MOBILE NETWORK (CMD 205)",
                        icon = Icons.Rounded.CellTower,
                        iconTint = CyberColors.CyanLight,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SignalBarsIndicator(level = state.signalLevel, barWidth = 4.dp, maxHeight = 17.dp)
                                Text("${state.signalLevel}/5", color = CyberColors.CyanLight, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyValueRow("Network Mode", state.networkMode, CyberColors.CyanLight)
                        KeyValueRow("Operator", state.operatorName, monospace = false)
                        KeyValueRow("PLMN / FPLMN", "${state.plmn} / ${state.fplmn}")
                        KeyValueRow("RSRP / RSSI", "${state.rsrp?.toInt() ?: "-"} dBm / ${state.rssi} dBm", CyberColors.GreenLight)
                        KeyValueRow("SINR / RSRQ", "${state.sinr?.toInt() ?: "-"} dB / ${state.rsrq?.toInt() ?: "-"} dB", CyberColors.CyanLight)
                        KeyValueRow("Current Band / BW", "B${state.band} · ${state.bandwidth} MHz", CyberColors.CyanLight)
                        KeyValueRow("PCI / EARFCN", "${state.pci} / ${state.freq}")
                        KeyValueRow("eNodeB ID / Cell ID", "${state.enodebId} / ${state.cellId}")
                        KeyValueRow("TAC (4G)", state.tac)
                        CopyableKeyValueRow("ECGI", state.ecgi, CyberColors.CyanLight)
                        KeyValueRow("CQI / Rank (4G)", "${state.cqi} / Rank ${state.rank4g}")
                        KeyValueRow("DL / UL MCS", "${state.dlMcs} / ${state.ulMcs}")
                        KeyValueRow("Max DL / UL QAM", "${state.maxDlQam} / ${state.maxUlQam}")
                        KeyValueRow("Downlink Error Rate", state.bler4g)
                        KeyValueRow("GPRS / Roaming", "${if (state.gprsAttached) "Attached" else "Detached"} · ${if (state.roaming) "Roaming" else "Home"}", monospace = false)
                        KeyValueRow("Router System Time", state.routerSysTime)
                    }
                }
            }

            item(key = "ca_status") {
                CyberCard(borderColor = if (state.caActive) CyberColors.Purple.copy(alpha = 0.4f) else CyberColors.Border) {
                    SectionHeader(
                        title = "CARRIER AGGREGATION (CA)",
                        icon = Icons.Rounded.Bolt,
                        iconTint = CyberColors.PurpleLight,
                        trailing = {
                            val c = if (state.caActive) CyberColors.GreenLight else CyberColors.TextMuted
                            Text(if (state.caActive) "ACTIVE" else "INACTIVE", color = c, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyValueRow("CA Combination", state.caCombo, CyberColors.PurpleLight)
                        KeyValueRow("Sec PCI / EARFCN", "${state.secPci.ifEmpty { "-" }} / ${state.secFreq.ifEmpty { "-" }}")
                        KeyValueRow("Sec RSRP / RSSI", "${state.secRsrp.ifEmpty { "-" }} dBm / ${state.secRssi.ifEmpty { "-" }} dBm")
                        KeyValueRow("Sec SINR / RSRQ", "${state.secSinr.ifEmpty { "-" }} dB / ${state.secRsrq.ifEmpty { "-" }} dB")
                    }
                }
            }

            item(key = "business_traffic") {
                CyberCard {
                    SectionHeader("BUSINESS TRAFFIC STATS", Icons.Rounded.DataUsage, CyberColors.GreenLight)
                    Spacer(modifier = Modifier.height(12.dp))

                    val startupTotal = state.startupFlowDlMb + state.startupFlowUlMb
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyValueRow(
                            "Startup DL / UL",
                            "${String.format(Locale.US, "%.2f", state.startupFlowDlMb)} MB / ${String.format(Locale.US, "%.2f", state.startupFlowUlMb)} MB"
                        )
                        KeyValueRow("Total Startup Traffic", formatMbAuto(startupTotal), CyberColors.CyanLight)
                        KeyValueRow("Total Historical Traffic", formatMbAuto(state.historicalFlowMb), CyberColors.GreenLight)
                        KeyValueRow("Live LTE Speed", "DL ${state.dlSpeedRaw} · UL ${state.ulSpeedRaw}")
                    }
                }
            }
        }
    }
}

private fun formatMbAuto(mb: Float): String {
    return if (mb >= 1024f) {
        String.format(Locale.US, "%.2f GB (%.0f MB)", mb / 1024f, mb)
    } else {
        String.format(Locale.US, "%.2f MB", mb)
    }
}
