package com.zlt.s50pro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zlt.s50pro.data.RouterUiState
import com.zlt.s50pro.ui.components.AnimatedMetricBar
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
fun DeviceWanScreen(state: RouterUiState) {
    var subTab by remember { mutableIntStateOf(0) } // 0 = Device Info, 1 = WAN & CA

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CyberColors.BgCard)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            SegmentedTabRow(
                items = listOf(
                    "Device & Hardware" to Icons.Rounded.DeveloperBoard,
                    "WAN & CA Details" to Icons.Rounded.CellTower
                ),
                selectedIndex = subTab,
                accent = CyberColors.Cyan,
                onSelect = { subTab = it }
            )
        }
        HorizontalDivider(color = CyberColors.BorderSubtle)

        if (subTab == 0) {
            DeviceInfoTab(state)
        } else {
            WanDetailsTab(state)
        }
    }
}

@Composable
private fun DeviceInfoTab(state: RouterUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Row 1: Running Time + CPU Sparkline
        item(key = "dev_kpis") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CyberCard(modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = 13.dp) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("RUNNING TIME", color = CyberColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(state.systemKernel, color = CyberColors.GreenLight, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(state.runningTimeClock, color = CyberColors.Cyan, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Load: ${state.cpuLoadAvg}", color = CyberColors.TextMuted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                CyberCard(modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = 0.dp) {
                    Column(Modifier.padding(start = 13.dp, end = 13.dp, top = 13.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("CPU RATIO", color = CyberColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            val peak = state.cpuHistory.maxOrNull()?.let { String.format(Locale.US, "%.1f%%", it) } ?: "-"
                            Text("MAX $peak", color = CyberColors.TextMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val cpuStr = state.cpuUsage?.let { String.format(Locale.US, "%.2f%%", it) } ?: "-"
                        Text(cpuStr, color = CyberColors.TextMain, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    SparklineChart(
                        data = state.cpuHistory,
                        minVal = 0f,
                        maxVal = maxOf(35f, (state.cpuHistory.maxOrNull() ?: 35f) * 1.15f),
                        lineColor = CyberColors.Blue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                    )
                }
            }
        }

        // Row 2: Memory & Flash Progress Bars (CMD 207)
        item(key = "mem_flash") {
            CyberCard {
                SectionHeader(
                    title = "MEMORY & FLASH STORAGE",
                    icon = Icons.Rounded.Memory,
                    iconTint = CyberColors.PurpleLight
                )
                Spacer(modifier = Modifier.height(12.dp))

                // System RAM Bar
                val usedRamMb = ((state.memTotalKb - state.memAvailKb).coerceAtLeast(0)) / 1024f
                val totalRamMb = state.memTotalKb / 1024f
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("System RAM (${state.memStatus})", color = CyberColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${String.format(Locale.US, "%.1f", usedRamMb)} / ${String.format(Locale.US, "%.1f", totalRamMb)} MB (${state.memUsedPercent}%)",
                        color = CyberColors.PurpleLight,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                AnimatedMetricBar(state.memUsedPercent, CyberColors.PurpleDark, CyberColors.PurpleLight)
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    "Total: ${state.memTotalKb} kB · Free: ${state.memFreeKb} kB · Cache: ${state.memCacheKb} kB",
                    color = CyberColors.TextMuted,
                    fontSize = 10.5.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Flash Storage Bar
                val usedFlMb = state.flashUsedKb / 1024f
                val totalFlMb = state.flashTotalKb / 1024f
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("FLASH Storage (${state.flashStatus})", color = CyberColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${String.format(Locale.US, "%.1f", usedFlMb)} / ${String.format(Locale.US, "%.1f", totalFlMb)} MB (${state.flashUsedPercent}%)",
                        color = CyberColors.GreenLight,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                AnimatedMetricBar(state.flashUsedPercent, Color(0xFF059669), CyberColors.GreenLight)
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    "ubi0 Userdata: ${state.flashUsedKb} kB · Free: ${state.flashAvailKb} kB · tmpfs: ${state.tmpfsKb} kB",
                    color = CyberColors.TextMuted,
                    fontSize = 10.5.sp
                )
            }
        }

        // Row 3: Device & Version Information
        item(key = "device_version") {
            CyberCard {
                SectionHeader(
                    title = "DEVICE & VERSION INFO",
                    icon = Icons.Rounded.Storage,
                    iconTint = CyberColors.Cyan
                )
                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KeyValueRow("Model", state.boardModel, CyberColors.Cyan)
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

        // Row 4: Modem & SIM Information (1-tap Copy)
        item(key = "modem_sim") {
            CyberCard {
                SectionHeader(
                    title = "MODEM & SIM INFO",
                    icon = Icons.Rounded.SimCard,
                    iconTint = CyberColors.GreenLight,
                    trailing = {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(CyberColors.Green.copy(alpha = 0.14f))
                                .border(1.dp, CyberColors.Green.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(state.simSlot, color = CyberColors.GreenLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CopyableKeyValueRow("IMEI", state.imei, CyberColors.Cyan)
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
    }
}

@Composable
private fun WanDetailsTab(state: RouterUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Mobile Network Parameters (CMD 205)
        item(key = "wan_params") {
            CyberCard {
                SectionHeader(
                    title = "MOBILE NETWORK (CMD 205)",
                    icon = Icons.Rounded.CellTower,
                    iconTint = CyberColors.Cyan,
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SignalBarsIndicator(level = state.signalLevel, maxHeight = 13.dp)
                            Text("${state.signalLevel}/5", color = CyberColors.GreenLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KeyValueRow("Network Mode", state.networkMode, CyberColors.Cyan)
                    KeyValueRow("Operator", state.operatorName, monospace = false)
                    KeyValueRow("PLMN / FPLMN", "${state.plmn} / ${state.fplmn}")
                    KeyValueRow("RSRP / RSSI", "${state.rsrp?.toInt() ?: "-"} dBm / ${state.rssi} dBm", CyberColors.GreenLight)
                    KeyValueRow("SINR / RSRQ", "${state.sinr?.toInt() ?: "-"} dB / ${state.rsrq?.toInt() ?: "-"} dB", CyberColors.Cyan)
                    KeyValueRow("Current Band / BW", "B${state.band} · ${state.bandwidth} MHz", CyberColors.Cyan)
                    KeyValueRow("PCI / EARFCN", "${state.pci} / ${state.freq}")
                    KeyValueRow("eNodeB ID / Cell ID", "${state.enodebId} / ${state.cellId}")
                    KeyValueRow("TAC (4G)", state.tac)
                    CopyableKeyValueRow("ECGI", state.ecgi, CyberColors.Cyan)
                    KeyValueRow("CQI / Rank (4G)", "${state.cqi} / Rank ${state.rank4g}")
                    KeyValueRow("DL / UL MCS", "${state.dlMcs} / ${state.ulMcs}")
                    KeyValueRow("Max DL / UL QAM", "${state.maxDlQam} / ${state.maxUlQam}")
                    KeyValueRow("Downlink Error Rate", state.bler4g)
                    KeyValueRow("GPRS / Roaming", "${if (state.gprsAttached) "Attached" else "Detached"} · ${if (state.roaming) "Roaming" else "Home"}", monospace = false)
                    KeyValueRow("Router System Time", state.routerSysTime)
                }
            }
        }

        // Secondary CA Carrier Status
        item(key = "ca_status") {
            CyberCard(borderColor = if (state.caActive) CyberColors.Purple.copy(alpha = 0.4f) else CyberColors.Border) {
                SectionHeader(
                    title = "CARRIER AGGREGATION (CA)",
                    icon = Icons.Rounded.Bolt,
                    iconTint = CyberColors.PurpleLight,
                    trailing = {
                        val c = if (state.caActive) CyberColors.GreenLight else CyberColors.TextMuted
                        Text(if (state.caActive) "ACTIVE" else "INACTIVE", color = c, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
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

        // Business Traffic Statistics
        item(key = "business_traffic") {
            CyberCard {
                SectionHeader(
                    title = "BUSINESS TRAFFIC STATS",
                    icon = Icons.Rounded.DataUsage,
                    iconTint = CyberColors.GreenLight
                )
                Spacer(modifier = Modifier.height(12.dp))

                val startupTotal = state.startupFlowDlMb + state.startupFlowUlMb
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KeyValueRow(
                        "Startup DL / UL",
                        "${String.format(Locale.US, "%.2f", state.startupFlowDlMb)} MB / ${String.format(Locale.US, "%.2f", state.startupFlowUlMb)} MB"
                    )
                    KeyValueRow("Total Startup Traffic", formatMbAuto(startupTotal), CyberColors.Cyan)
                    KeyValueRow("Total Historical Traffic", formatMbAuto(state.historicalFlowMb), CyberColors.GreenLight)
                    KeyValueRow("Live LTE Speed", "DL ${state.dlSpeedRaw} · UL ${state.ulSpeedRaw}")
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
