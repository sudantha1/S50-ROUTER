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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zlt.s50pro.data.AppTab
import com.zlt.s50pro.data.RouterUiState
import com.zlt.s50pro.data.ScrollDirective
import com.zlt.s50pro.ui.components.AnimatedMetricBar
import com.zlt.s50pro.ui.components.CircularRingGauge
import com.zlt.s50pro.ui.components.CopyableKeyValueRow
import com.zlt.s50pro.ui.components.CyberCard
import com.zlt.s50pro.ui.components.KeyValueRow
import com.zlt.s50pro.ui.components.ScrollPageHeader
import com.zlt.s50pro.ui.components.SectionHeader
import com.zlt.s50pro.ui.components.SegmentedTabRow
import com.zlt.s50pro.ui.components.SignalBarsIndicator
import com.zlt.s50pro.ui.components.SparklineChart
import com.zlt.s50pro.ui.theme.CyberColors
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun DeviceWanScreen(
    state: RouterUiState,
    subTab: Int,
    onSelectSubTab: (Int) -> Unit,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    scrollDirective: ScrollDirective? = null,
    onConsumeScroll: (Long) -> Unit = {},
    onOpenSearch: () -> Unit = {}
) {
    val listState = rememberLazyListState()

    LaunchedEffect(scrollDirective?.id, subTab) {
        if (scrollDirective != null && scrollDirective.tab == AppTab.DEVICE) {
            delay(80)
            val idx = if (subTab == 0) {
                when (scrollDirective.sectionKey) {
                    "dev_uptime" -> 2
                    "hw_rings" -> 3
                    "device_version" -> 4
                    "modem_sim" -> 5
                    else -> 0
                }
            } else {
                when (scrollDirective.sectionKey) {
                    "wan_params" -> 2
                    "ca_status" -> 3
                    "business_traffic" -> 4
                    else -> 0
                }
            }
            listState.animateScrollToItem(idx)
            onConsumeScroll(scrollDirective.id)
        }
    }

    val cpuPct = (state.cpuUsage ?: 0f).coerceIn(0f, 100f)
    val cpuColor = if (cpuPct >= 80f) CyberColors.Danger else CyberColors.Primary
    val ramColor = if (state.memUsedPercent >= 85) CyberColors.Danger else CyberColors.Secondary
    val flashColor = if (state.flashUsedPercent >= 88) CyberColors.Danger else CyberColors.Primary

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "page_header") {
            ScrollPageHeader(
                title = "Device",
                subtitle = "${state.boardModel} · FW ${state.fwVersion}",
                badgeText = state.simSlot,
                badgeColor = CyberColors.Secondary,
                onSearchClick = onOpenSearch
            )
        }

        item(key = "dev_subtabs") {
            SegmentedTabRow(
                items = listOf(
                    "Device & Hardware" to Icons.Rounded.DeveloperBoard,
                    "WAN & CA Details" to Icons.Rounded.CellTower
                ),
                selectedIndex = subTab,
                accent = CyberColors.Primary,
                onSelect = onSelectSubTab
            )
        }

        if (subTab == 0) {
            item(key = "dev_uptime") {
                CyberCard(contentPadding = 0.dp) {
                    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 15.dp)) {
                        SectionHeader(
                            title = "SYSTEM RUNTIME",
                            icon = Icons.Rounded.Schedule,
                            iconTint = CyberColors.Primary,
                            trailing = {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(CyberColors.Secondary.copy(alpha = 0.14f))
                                        .border(1.dp, CyberColors.Secondary.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(state.systemKernel, color = CyberColors.Secondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.runningTimeClock,
                                    color = CyberColors.Primary,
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
                            Spacer(modifier = Modifier.width(8.dp))
                            val peak = state.cpuHistory.maxOrNull()?.let { String.format(Locale.US, "%.1f%%", it) } ?: "-"
                            Text(
                                text = "Peak CPU $peak",
                                color = CyberColors.TextSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                softWrap = false
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SparklineChart(
                        data = state.cpuHistory,
                        minVal = 0f,
                        maxVal = maxOf(35f, (state.cpuHistory.maxOrNull() ?: 35f) * 1.15f),
                        lineColor = CyberColors.Primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    )
                }
            }

            item(key = "hw_rings") {
                CyberCard {
                    SectionHeader(
                        title = "HARDWARE TELEMETRY",
                        icon = Icons.Rounded.Memory,
                        iconTint = CyberColors.Primary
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "System RAM (${state.memStatus})",
                            color = CyberColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${String.format(Locale.US, "%.1f", usedRamMb)} / ${String.format(Locale.US, "%.1f", totalRamMb)} MB",
                            color = CyberColors.Secondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            softWrap = false
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    AnimatedMetricBar(state.memUsedPercent, CyberColors.SecondaryDark, CyberColors.Secondary)
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = "Free: ${state.memFreeKb} kB · Cache: ${state.memCacheKb} kB · tmpfs: ${state.tmpfsKb} kB",
                        color = CyberColors.TextMuted,
                        fontSize = 11.5.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    val usedFlMb = state.flashUsedKb / 1024f
                    val totalFlMb = state.flashTotalKb / 1024f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FLASH Storage (${state.flashStatus})",
                            color = CyberColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${String.format(Locale.US, "%.1f", usedFlMb)} / ${String.format(Locale.US, "%.1f", totalFlMb)} MB",
                            color = CyberColors.Primary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            softWrap = false
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    AnimatedMetricBar(state.flashUsedPercent, CyberColors.PrimaryDark, CyberColors.Primary)
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = "ubi0 Userdata: ${state.flashUsedKb} kB · Free: ${state.flashAvailKb} kB",
                        color = CyberColors.TextMuted,
                        fontSize = 11.5.sp
                    )
                }
            }

            item(key = "device_version") {
                CyberCard {
                    SectionHeader("DEVICE & VERSION INFO", Icons.Rounded.Storage, CyberColors.Primary)
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyValueRow("Model", state.boardModel, CyberColors.Primary)
                        KeyValueRow("Software Version", state.fwVersion)
                        KeyValueRow("Hardware Version", state.hwVersion)
                        CopyableKeyValueRow("Serial Number (SN)", state.deviceSn, CyberColors.TextMain)
                        KeyValueRow("Config / Build", state.configVersion, CyberColors.Secondary)
                        KeyValueRow("Build Date", state.buildDate)
                        KeyValueRow("Linux Kernel", state.systemKernel)
                        KeyValueRow("ETH0 Firmware", state.eth0FwVersion)
                    }
                }
            }

            item(key = "modem_sim") {
                CyberCard {
                    SectionHeader(
                        title = "MODEM & SIM INFO",
                        icon = Icons.Rounded.SimCard,
                        iconTint = CyberColors.Secondary,
                        trailing = {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(CyberColors.Secondary.copy(alpha = 0.14f))
                                    .border(1.dp, CyberColors.Secondary.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(state.simSlot, color = CyberColors.Secondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CopyableKeyValueRow("IMEI", state.imei, CyberColors.Primary)
                        CopyableKeyValueRow("IMSI", state.imsi)
                        CopyableKeyValueRow("ICCID", state.iccid)
                        CopyableKeyValueRow("MSISDN (Number)", state.msisdn, CyberColors.Secondary)
                        KeyValueRow("Module Type", state.moduleType)
                        CopyableKeyValueRow("Module SN", state.moduleSn)
                        KeyValueRow("Module Software", state.moduleSoftVer)
                        KeyValueRow("CP Base Version", state.cpBaseVersion)
                    }
                }
            }
        } else {
            item(key = "wan_params") {
                CyberCard {
                    SectionHeader(
                        title = "MOBILE NETWORK (CMD 205)",
                        icon = Icons.Rounded.CellTower,
                        iconTint = CyberColors.Primary,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SignalBarsIndicator(level = state.signalLevel, barWidth = 4.dp, maxHeight = 17.dp)
                                Text("${state.signalLevel}/5", color = CyberColors.Primary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyValueRow("Network Mode", state.networkMode, CyberColors.Primary)
                        KeyValueRow("Operator", state.operatorName, monospace = false)
                        KeyValueRow("PLMN / FPLMN", "${state.plmn} / ${state.fplmn}")
                        KeyValueRow("RSRP / RSSI", "${state.rsrp?.toInt() ?: "-"} dBm / ${state.rssi} dBm", CyberColors.Secondary)
                        KeyValueRow("SINR / RSRQ", "${state.sinr?.toInt() ?: "-"} dB / ${state.rsrq?.toInt() ?: "-"} dB", CyberColors.Primary)
                        KeyValueRow("Current Band / BW", "B${state.band} · ${state.bandwidth} MHz", CyberColors.Primary)
                        KeyValueRow("PCI / EARFCN", "${state.pci} / ${state.freq}")
                        KeyValueRow("eNodeB ID / Cell ID", "${state.enodebId} / ${state.cellId}")
                        KeyValueRow("TAC (4G)", state.tac)
                        CopyableKeyValueRow("ECGI", state.ecgi, CyberColors.Primary)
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
                CyberCard(borderColor = if (state.caActive) CyberColors.Secondary.copy(alpha = 0.4f) else CyberColors.Border) {
                    SectionHeader(
                        title = "CARRIER AGGREGATION (CA)",
                        icon = Icons.Rounded.Bolt,
                        iconTint = if (state.caActive) CyberColors.Secondary else CyberColors.TextMuted,
                        trailing = {
                            val c = if (state.caActive) CyberColors.Secondary else CyberColors.TextMuted
                            Text(if (state.caActive) "ACTIVE" else "INACTIVE", color = c, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyValueRow("CA Combination", state.caCombo, CyberColors.Secondary)
                        KeyValueRow("Sec PCI / EARFCN", "${state.secPci.ifEmpty { "-" }} / ${state.secFreq.ifEmpty { "-" }}")
                        KeyValueRow("Sec RSRP / RSSI", "${state.secRsrp.ifEmpty { "-" }} dBm / ${state.secRssi.ifEmpty { "-" }} dBm")
                        KeyValueRow("Sec SINR / RSRQ", "${state.secSinr.ifEmpty { "-" }} dB / ${state.secRsrq.ifEmpty { "-" }} dB")
                    }
                }
            }

            item(key = "business_traffic") {
                CyberCard {
                    SectionHeader("BUSINESS TRAFFIC STATS", Icons.Rounded.DataUsage, CyberColors.Secondary)
                    Spacer(modifier = Modifier.height(12.dp))

                    val startupTotal = state.startupFlowDlMb + state.startupFlowUlMb
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyValueRow(
                            "Startup DL / UL",
                            "${String.format(Locale.US, "%.2f", state.startupFlowDlMb)} MB / ${String.format(Locale.US, "%.2f", state.startupFlowUlMb)} MB"
                        )
                        KeyValueRow("Total Startup Traffic", formatMbAuto(startupTotal), CyberColors.Primary)
                        KeyValueRow("Total Historical Traffic", formatMbAuto(state.historicalFlowMb), CyberColors.Secondary)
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
