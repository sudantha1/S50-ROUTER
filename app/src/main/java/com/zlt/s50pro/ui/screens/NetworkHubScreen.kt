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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zlt.s50pro.data.ApnMainConfig
import com.zlt.s50pro.data.AppTab
import com.zlt.s50pro.data.BlockedEntry
import com.zlt.s50pro.data.DhcpDnsConfig
import com.zlt.s50pro.data.NetworkConfigUiState
import com.zlt.s50pro.data.RouterUiState
import com.zlt.s50pro.data.ScrollDirective
import com.zlt.s50pro.data.WifiAdvanceConfig
import com.zlt.s50pro.data.WifiBasicConfig
import com.zlt.s50pro.data.WifiClient
import com.zlt.s50pro.ui.components.CyberCard
import com.zlt.s50pro.ui.components.FilterChipPill
import com.zlt.s50pro.ui.components.GradientActionButton
import com.zlt.s50pro.ui.components.KeyValueRow
import com.zlt.s50pro.ui.components.ScrollPageHeader
import com.zlt.s50pro.ui.components.SectionHeader
import com.zlt.s50pro.ui.components.SegmentedTabRow
import com.zlt.s50pro.ui.components.SelectorDropdownRow
import com.zlt.s50pro.ui.components.SettingSwitchRow
import com.zlt.s50pro.ui.components.zltSwitchColors
import com.zlt.s50pro.ui.components.cyberInputColors
import com.zlt.s50pro.ui.theme.CyberColors
import kotlinx.coroutines.delay
import java.util.Locale

private val AUTH_OPTIONS = listOf(
    "0" to "Open System",
    "2" to "WPA2-PSK",
    "3" to "WPA/WPA2-PSK",
    "4" to "WPA3-PSK",
    "5" to "WPA2/WPA3-PSK"
)

private val TX_POWER_OPTIONS = listOf(
    "100" to "100%",
    "75" to "75%",
    "50" to "50%",
    "25" to "25%",
    "12.5" to "12.5%"
)

private val CH_24_OPTIONS = listOf("0" to "Auto") + (1..11).map { "$it" to "Channel $it" }
private val CH_5_OPTIONS = listOf(
    "0" to "Auto",
    "36" to "Channel 36",
    "40" to "Channel 40",
    "44" to "Channel 44",
    "48" to "Channel 48"
)

private val MODE_24_OPTIONS = listOf(
    "0" to "11b only",
    "1" to "11g only",
    "2" to "11n only",
    "3" to "11b/g",
    "4" to "11g/n",
    "5" to "11b/n",
    "6" to "11b/g/n"
)

private val MODE_5_OPTIONS = listOf(
    "3" to "11a only",
    "4" to "11n only",
    "11" to "11ac only",
    "7" to "11a/n",
    "12" to "11n/ac",
    "10" to "11a/ac",
    "13" to "11a/n/ac"
)

private val BW_24_OPTIONS = listOf("0" to "20 MHz", "2" to "20/40 MHz", "1" to "40 MHz")
private val BW_5_OPTIONS = listOf("0" to "20 MHz", "1" to "40 MHz", "3" to "80 MHz")
private val PDP_OPTIONS = listOf("IP" to "IPv4", "IPV6" to "IPv6", "IPV4V6" to "IPv4 & IPv6")

@Composable
fun NetworkHubScreen(
    routerState: RouterUiState,
    configState: NetworkConfigUiState,
    subTab: Int,
    onSelectSubTab: (Int) -> Unit,
    wifiBandIdx: Int,
    onSelectWifiBand: (Int) -> Unit,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    scrollDirective: ScrollDirective? = null,
    onConsumeScroll: (Long) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onReloadConfigs: () -> Unit,
    onBlockDevice: (mac: String, remark: String, subcmd: String) -> Unit,
    onUnblockDevice: (mac: String, subcmd: String) -> Unit,
    onSyncBlacklist: () -> Unit,
    onSelectWifiSub: (is5g: Boolean, sub: Int) -> Unit,
    onSaveWifiBasic: (is5g: Boolean, cfg: WifiBasicConfig) -> Unit,
    onSaveWifiAdvance: (is5g: Boolean, cfg: WifiAdvanceConfig) -> Unit,
    onSaveSpeedLimit: (ippro: String, ip: String, maxSpeed: String, remark: String, editIndex: Int) -> Unit,
    onToggleSpeedLimit: (index: Int, enabled: Boolean) -> Unit,
    onDeleteSpeedLimit: (index: Int) -> Unit,
    onClearAllSpeedLimits: () -> Unit,
    onSaveApnMain: (ApnMainConfig) -> Unit,
    onSetDefaultApn: (Int) -> Unit,
    onAddCustomApn: (name: String, apnName: String) -> Unit,
    onDeleteCustomApn: (Int) -> Unit,
    onResetApn: () -> Unit,
    onSaveDhcpDns: (DhcpDnsConfig) -> Unit,
    onSaveIpReservation: (ip: String, mac: String, editIndex: Int) -> Unit,
    onDeleteIpReservation: (index: Int) -> Unit,
    onDeleteAllIpReservations: () -> Unit
) {
    val listState = rememberLazyListState()

    // Direct deep-link scrolling when selected from Search
    LaunchedEffect(scrollDirective?.id, subTab) {
        if (scrollDirective != null && scrollDirective.tab == AppTab.NETWORK) {
            delay(80)
            val idx = when (subTab) {
                0 -> {
                    val off = if (routerState.clientActionMsg.isNotEmpty()) 1 else 0
                    when (scrollDirective.sectionKey) {
                        "connected_clients" -> 2 + off
                        "blacklist_card" -> 3 + off
                        else -> 0
                    }
                }
                1 -> {
                    val off = if (configState.wifiMsg.isNotEmpty()) 1 else 0
                    when (scrollDirective.sectionKey) {
                        "wifi_basic" -> 3 + off
                        "wifi_adv" -> 4 + off
                        "speed_limit_rules" -> 5 + off
                        else -> 0
                    }
                }
                2 -> when (scrollDirective.sectionKey) {
                    "dhcp_dns" -> 2
                    "ip_reservation_mgr" -> 3
                    "apn_main" -> 4
                    "apn_profiles" -> 5
                    else -> 0
                }
                3 -> when (scrollDirective.sectionKey) {
                    "dhcp_pools" -> 2
                    "dhcp_leases" -> 3
                    "ip_reservations_summary" -> 4
                    else -> 0
                }
                else -> 0
            }
            listState.animateScrollToItem(idx)
            onConsumeScroll(scrollDirective.id)
        }
    }

    // Clients & Blacklist form state
    var bandFilter by remember { mutableStateOf("ALL") }
    var manualMac by remember { mutableStateOf("") }
    var manualRemark by remember { mutableStateOf("") }
    var manualSubcmd by remember { mutableStateOf("1") }
    var pendingBlock by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    // Wi-Fi form state
    val is5g = wifiBandIdx == 1
    val currentBasic = if (is5g) configState.wifi5Basic else configState.wifi24Basic
    val currentAdv = if (is5g) configState.wifi5Adv else configState.wifi24Adv
    val currentSub = if (is5g) configState.sub5 else configState.sub24

    var wifiOpen by remember(currentBasic) { mutableStateOf(currentBasic.wifiOpen) }
    var broadcast by remember(currentBasic) { mutableStateOf(currentBasic.broadcast) }
    var wifiSames by remember(currentBasic) { mutableStateOf(currentBasic.wifiSames) }
    var ssid by remember(currentBasic) { mutableStateOf(currentBasic.ssid) }
    var authType by remember(currentBasic) { mutableStateOf(currentBasic.authType) }
    var key by remember(currentBasic) { mutableStateOf(currentBasic.key) }
    var showPass by remember { mutableStateOf(false) }

    var wmm by remember(currentAdv) { mutableStateOf(currentAdv.wmm) }
    var txPower by remember(currentAdv) { mutableStateOf(currentAdv.txPower) }
    var channel by remember(currentAdv) { mutableStateOf(currentAdv.channel) }
    var workMode by remember(currentAdv) { mutableStateOf(currentAdv.workMode) }
    var bandwidth by remember(currentAdv) { mutableStateOf(currentAdv.bandwidth) }

    // Speed Limit Rules form state (CMD 25 / CMD 20)
    var slProto by remember { mutableStateOf("IPV4") }
    var slIp by remember { mutableStateOf("") }
    var slMaxSpeed by remember { mutableStateOf("") }
    var slRemark by remember { mutableStateOf("") }
    var editingSlIdx by remember { mutableIntStateOf(-1) }
    var confirmClearSl by remember { mutableStateOf(false) }

    // APN form state
    var natEnabled by remember(configState.apnMain) { mutableStateOf(configState.apnMain.natEnabled) }
    var mtu by remember(configState.apnMain) { mutableStateOf(configState.apnMain.mtu) }
    var pdpType by remember(configState.apnMain) { mutableStateOf(configState.apnMain.pdpType) }
    var newApnName by remember { mutableStateOf("") }
    var newApnVal by remember { mutableStateOf("") }
    var confirmResetApn by remember { mutableStateOf(false) }

    // DHCP & DNS form state
    var lanIp by remember(configState.dhcpDns) { mutableStateOf(configState.dhcpDns.lanIp) }
    var netMask by remember(configState.dhcpDns) { mutableStateOf(configState.dhcpDns.netMask) }
    var dhcpServer by remember(configState.dhcpDns) { mutableStateOf(configState.dhcpDns.dhcpServer) }
    var mainDns by remember(configState.dhcpDns) { mutableStateOf(configState.dhcpDns.mainDns) }
    var viceDns by remember(configState.dhcpDns) { mutableStateOf(configState.dhcpDns.viceDns) }
    var ipBegin by remember(configState.dhcpDns) { mutableStateOf(configState.dhcpDns.ipBegin) }
    var ipEnd by remember(configState.dhcpDns) { mutableStateOf(configState.dhcpDns.ipEnd) }
    var leaseHours by remember(configState.dhcpDns) { mutableStateOf(configState.dhcpDns.leaseHours) }

    // IP Address Reservation form state (CMD 115)
    var resIp by remember { mutableStateOf("") }
    var resMac by remember { mutableStateOf("") }
    var editingResIdx by remember { mutableIntStateOf(-1) }
    var confirmClearRes by remember { mutableStateOf(false) }

    // LAN pool tab index
    var poolIdx by remember { mutableIntStateOf(0) }

    val filteredClients = remember(routerState.clients, bandFilter) {
        routerState.clients.filter { bandFilter == "ALL" || it.band == bandFilter }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Scrollable Page Header + Glass Search Button
        item(key = "page_header") {
            ScrollPageHeader(
                title = "Network",
                subtitle = "${routerState.clients.size} Connected · Wi-Fi, APN & LAN",
                badgeText = if (configState.dhcpDns.dhcpServer) "DHCP ON" else "DHCP OFF",
                badgeColor = if (configState.dhcpDns.dhcpServer) CyberColors.Secondary else CyberColors.TextMuted,
                onSearchClick = onOpenSearch
            )
        }

        item(key = "net_subtabs") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SegmentedTabRow(
                    items = listOf(
                        "Clients" to Icons.Rounded.Devices,
                        "Wi-Fi" to Icons.Rounded.Wifi,
                        "APN/DNS" to Icons.Rounded.Dns,
                        "LAN" to Icons.Rounded.Hub
                    ),
                    selectedIndex = subTab,
                    accent = CyberColors.Primary,
                    onSelect = onSelectSubTab
                )
                if (configState.isLoading || configState.isSaving) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = CyberColors.Primary,
                        trackColor = CyberColors.RingTrack
                    )
                }
            }
        }

        when (subTab) {
            /* ==================== SUB-TAB 0: CLIENTS & BLACKLIST ==================== */
            0 -> {
                if (routerState.clientActionMsg.isNotEmpty()) {
                    item(key = "client_msg") {
                        InfoBanner(routerState.clientActionMsg, CyberColors.Primary)
                    }
                }

                item(key = "connected_clients") {
                    CyberCard {
                        SectionHeader(
                            title = "CONNECTED DEVICES (${filteredClients.size})",
                            icon = Icons.Rounded.Devices,
                            iconTint = CyberColors.Secondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ALL" to "All Bands", "2.4G" to "2.4 GHz", "5G" to "5 GHz").forEach { (key, lbl) ->
                                FilterChipPill(
                                    label = lbl,
                                    selected = bandFilter == key,
                                    accent = CyberColors.Primary
                                ) { bandFilter = key }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (filteredClients.isEmpty()) {
                            Text(
                                text = "No connected clients on ${if (bandFilter == "ALL") "Wi-Fi" else bandFilter}.",
                                color = CyberColors.TextMuted,
                                fontSize = 13.5.sp,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                filteredClients.forEach { client ->
                                    ClientRowCard(
                                        client = client,
                                        onBlock = {
                                            val sub = if (client.band == "5G") "0" else "1"
                                            pendingBlock = Triple(client.mac, client.host, sub)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "blacklist_card") {
                    CyberCard(borderColor = CyberColors.Danger.copy(alpha = 0.28f)) {
                        SectionHeader(
                            title = "MAC BLACKLIST (${routerState.blockedEntries.size})",
                            icon = Icons.Rounded.Shield,
                            iconTint = CyberColors.Danger,
                            trailing = {
                                Button(
                                    onClick = onSyncBlacklist,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.BgCardElevated)
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = CyberColors.TextMain, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Sync", color = CyberColors.TextMain, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmallStatusBadge("2.4G: ${routerState.filter24Mode.uppercase(Locale.US)}", if (routerState.filter24Mode == "deny") CyberColors.Danger else CyberColors.TextMuted)
                            SmallStatusBadge("5G: ${routerState.filter5Mode.uppercase(Locale.US)}", if (routerState.filter5Mode == "deny") CyberColors.Danger else CyberColors.TextMuted)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CyberColors.BgInner)
                                .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Text("MANUAL BLOCK MAC", color = CyberColors.TextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                            OutlinedTextField(
                                value = manualMac,
                                onValueChange = { manualMac = it },
                                placeholder = { Text("XX:XX:XX:XX:XX:XX", fontSize = 13.5.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = cyberInputColors()
                            )
                            OutlinedTextField(
                                value = manualRemark,
                                onValueChange = { manualRemark = it },
                                placeholder = { Text("Device Name / Remark (optional)", fontSize = 13.5.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = cyberInputColors()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChipPill("2.4 GHz", manualSubcmd == "1", CyberColors.Primary) { manualSubcmd = "1" }
                                    FilterChipPill("5 GHz", manualSubcmd == "0", CyberColors.Primary) { manualSubcmd = "0" }
                                }
                                Button(
                                    onClick = {
                                        if (manualMac.isNotBlank()) {
                                            pendingBlock = Triple(manualMac.trim(), manualRemark.trim(), manualSubcmd)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Danger.copy(alpha = 0.18f))
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = CyberColors.Danger, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Block", color = CyberColors.Danger, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = CyberColors.BorderSubtle)
                        Spacer(modifier = Modifier.height(10.dp))

                        if (routerState.blockedEntries.isEmpty()) {
                            Text(
                                text = "No blocked devices in 2.4GHz or 5GHz blacklist.",
                                color = CyberColors.TextMuted,
                                fontSize = 13.5.sp,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                routerState.blockedEntries.forEach { entry ->
                                    BlockedRowCard(entry) { onUnblockDevice(entry.mac, entry.subcmd) }
                                }
                            }
                        }
                    }
                }
            }

            /* ==================== SUB-TAB 1: WI-FI MANAGER & SPEED LIMIT RULES ==================== */
            1 -> {
                if (configState.wifiMsg.isNotEmpty()) {
                    item(key = "wifi_msg") {
                        val col = if (configState.wifiMsg.contains("error", true) || configState.wifiMsg.contains("fail", true)) CyberColors.Danger else CyberColors.Secondary
                        InfoBanner(configState.wifiMsg, col)
                    }
                }

                item(key = "band_switch") {
                    SegmentedTabRow(
                        items = listOf("2.4 GHz Radio" to Icons.Rounded.Wifi, "5 GHz Radio" to Icons.Rounded.Wifi),
                        selectedIndex = wifiBandIdx,
                        accent = CyberColors.Primary,
                        onSelect = onSelectWifiBand
                    )
                }

                item(key = "wifi_basic") {
                    CyberCard {
                        SectionHeader(
                            title = "${if (is5g) "5G" else "2.4G"} WI-FI MANAGER",
                            icon = Icons.Rounded.Wifi,
                            iconTint = if (is5g) CyberColors.Violet else CyberColors.Secondary,
                            trailing = {
                                SmallStatusBadge("Ch ${currentBasic.activeChannel}", CyberColors.Primary)
                            }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0 to "Main", 1 to "Aux 1", 2 to "Aux 2", 3 to "Aux 3").forEach { (sub, lbl) ->
                                FilterChipPill(lbl, currentSub == sub, CyberColors.Primary) {
                                    onSelectWifiSub(is5g, sub)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (is5g && currentSub == 0) {
                                SettingSwitchRow(
                                    title = "5G Optimization (Band Steering)",
                                    subtitle = "Combine 2.4G & 5G under one SSID",
                                    checked = wifiSames,
                                    accent = CyberColors.Secondary,
                                    onCheckedChange = { wifiSames = it }
                                )
                            }

                            SettingSwitchRow(
                                title = "Enable ${if (is5g) "5G" else "2.4G"} Wi-Fi",
                                subtitle = if (wifiOpen) "Radio active" else "Disabled",
                                subtitleColor = if (wifiOpen) CyberColors.Secondary else CyberColors.TextMuted,
                                checked = wifiOpen,
                                accent = CyberColors.Secondary,
                                onCheckedChange = { wifiOpen = it }
                            )

                            SettingSwitchRow(
                                title = "SSID Broadcast",
                                subtitle = if (broadcast) "Visible to nearby devices" else "Hidden network",
                                checked = broadcast,
                                accent = CyberColors.Secondary,
                                onCheckedChange = { broadcast = it }
                            )

                            OutlinedTextField(
                                value = ssid,
                                onValueChange = { if (it.length <= 32) ssid = it },
                                label = { Text("SSID (Network Name)", fontSize = 13.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = cyberInputColors()
                            )

                            SelectorDropdownRow(
                                label = "Security / Auth Type",
                                selectedValue = authType,
                                options = AUTH_OPTIONS,
                                accent = CyberColors.Primary,
                                onSelected = { authType = it }
                            )

                            if (authType != "0") {
                                OutlinedTextField(
                                    value = key,
                                    onValueChange = { if (it.length <= 63) key = it },
                                    label = { Text("Wi-Fi Password", fontSize = 13.sp) },
                                    singleLine = true,
                                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showPass = !showPass }) {
                                            Icon(
                                                imageVector = if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = "Toggle Password",
                                                tint = CyberColors.TextSecondary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = cyberInputColors()
                                )
                            }

                            KeyValueRow("Wi-Fi MAC", currentBasic.wifiMac, CyberColors.TextSecondary)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        GradientActionButton(
                            text = "Save & Apply ${if (is5g) "5G" else "2.4G"} Wi-Fi",
                            icon = Icons.Rounded.Check,
                            colors = listOf(CyberColors.PrimaryDark, CyberColors.Primary),
                            enabled = !configState.isSaving,
                            onClick = {
                                onSaveWifiBasic(
                                    is5g,
                                    currentBasic.copy(
                                        subcmd = currentSub,
                                        wifiOpen = wifiOpen,
                                        broadcast = broadcast,
                                        wifiSames = wifiSames,
                                        ssid = ssid,
                                        authType = authType,
                                        key = key
                                    )
                                )
                            }
                        )
                    }
                }

                item(key = "wifi_adv") {
                    CyberCard {
                        SectionHeader(
                            title = "${if (is5g) "5G" else "2.4G"} RADIO ADVANCE",
                            icon = Icons.Rounded.Tune,
                            iconTint = if (is5g) CyberColors.Violet else CyberColors.Secondary,
                            trailing = {
                                CompactIconBox(
                                    icon = Icons.Rounded.Refresh,
                                    desc = "Reload",
                                    tint = CyberColors.TextSecondary,
                                    bg = CyberColors.BgCardElevated,
                                    enabled = true,
                                    onClick = onReloadConfigs
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SettingSwitchRow(
                                title = "WMM (Wi-Fi Multimedia)",
                                subtitle = "QoS priority for voice & video",
                                checked = wmm,
                                accent = CyberColors.Secondary,
                                onCheckedChange = { wmm = it }
                            )

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.weight(1f)) {
                                    SelectorDropdownRow("Channel", channel, if (is5g) CH_5_OPTIONS else CH_24_OPTIONS, CyberColors.Primary) { channel = it }
                                }
                                Box(Modifier.weight(1f)) {
                                    SelectorDropdownRow("Bandwidth", bandwidth, if (is5g) BW_5_OPTIONS else BW_24_OPTIONS, CyberColors.Primary) { bandwidth = it }
                                }
                            }

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.weight(1f)) {
                                    SelectorDropdownRow("Wi-Fi Mode", workMode, if (is5g) MODE_5_OPTIONS else MODE_24_OPTIONS, CyberColors.Primary) { workMode = it }
                                }
                                Box(Modifier.weight(1f)) {
                                    SelectorDropdownRow("TX Power", txPower, TX_POWER_OPTIONS, CyberColors.Primary) { txPower = it }
                                }
                            }

                            KeyValueRow("Country Code", if (currentAdv.countryCode == "LK") "SRI LANKA (LK)" else currentAdv.countryCode, CyberColors.TextSecondary)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        GradientActionButton(
                            text = "Save ${if (is5g) "5G" else "2.4G"} Radio Settings",
                            icon = Icons.Rounded.Check,
                            colors = listOf(CyberColors.PrimaryDark, CyberColors.Primary),
                            enabled = !configState.isSaving,
                            onClick = {
                                onSaveWifiAdvance(
                                    is5g,
                                    currentAdv.copy(
                                        wmm = wmm,
                                        txPower = txPower,
                                        channel = channel,
                                        workMode = workMode,
                                        bandwidth = bandwidth
                                    )
                                )
                            }
                        )
                    }
                }

                // Device Speed Limit Rules Card (CMD 25 + CMD 20)
                item(key = "speed_limit_rules") {
                    CyberCard(borderColor = CyberColors.Secondary.copy(alpha = 0.28f)) {
                        SectionHeader(
                            title = "SPEED LIMIT RULES (${configState.speedLimitRules.size})",
                            icon = Icons.Rounded.Speed,
                            iconTint = CyberColors.Warning,
                            trailing = {
                                if (configState.speedLimitRules.isNotEmpty()) {
                                    Button(
                                        onClick = { confirmClearSl = true },
                                        enabled = !configState.isSaving,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Danger.copy(alpha = 0.16f))
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CyberColors.Danger, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Clear All", color = CyberColors.Danger, fontSize = 12.sp, fontWeight = FontWeight.Bold, softWrap = false)
                                    }
                                }
                            }
                        )

                        if (configState.speedLimitMsg.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val isErr = configState.speedLimitMsg.contains("error", true) ||
                                configState.speedLimitMsg.contains("fail", true) ||
                                configState.speedLimitMsg.contains("valid", true) ||
                                configState.speedLimitMsg.contains("already", true)
                            Text(
                                text = configState.speedLimitMsg,
                                color = if (isErr) CyberColors.Danger else CyberColors.Secondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (configState.speedLimitRules.isEmpty()) {
                            Text(
                                text = "No speed limit rules configured. (125 KB/s = 1 Mbps)",
                                color = CyberColors.TextMuted,
                                fontSize = 13.sp
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                configState.speedLimitRules.forEachIndexed { idx, rule ->
                                    val isEditing = idx == editingSlIdx
                                    val border = when {
                                        isEditing -> CyberColors.Primary.copy(alpha = 0.55f)
                                        rule.enableRule -> CyberColors.Secondary.copy(alpha = 0.35f)
                                        else -> CyberColors.BorderSubtle
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(CyberColors.BgInner)
                                            .border(1.dp, border, RoundedCornerShape(12.dp))
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                                ) {
                                                    SmallStatusBadge("#${idx + 1}", CyberColors.TextMuted)
                                                    SmallStatusBadge(rule.ippro, if (rule.ippro == "IPV6") CyberColors.Secondary else CyberColors.Primary)
                                                    Text(
                                                        text = rule.ip,
                                                        color = CyberColors.Primary,
                                                        fontSize = 14.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                val mbpsHint = formatSpeedMbpsHint(rule.maxSpeed)
                                                Text(
                                                    text = "${rule.maxSpeed} KB/s $mbpsHint" + if (rule.remark.isNotBlank()) " · ${rule.remark.trim()}" else "",
                                                    color = CyberColors.TextSecondary,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Switch(
                                                checked = rule.enableRule,
                                                enabled = !configState.isSaving,
                                                onCheckedChange = { onToggleSpeedLimit(idx, it) },
                                                colors = zltSwitchColors(CyberColors.Warning)
                                            )
                                        }

                                        HorizontalDivider(color = CyberColors.BorderSubtle)

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Button(
                                                onClick = {
                                                    editingSlIdx = idx
                                                    slProto = rule.ippro
                                                    slIp = rule.ip
                                                    slMaxSpeed = rule.maxSpeed
                                                    slRemark = rule.remark.trim()
                                                },
                                                enabled = !configState.isSaving,
                                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 5.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Primary.copy(alpha = 0.14f))
                                            ) {
                                                Icon(Icons.Rounded.Edit, contentDescription = null, tint = CyberColors.Primary, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Edit", color = CyberColors.Primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Button(
                                                onClick = {
                                                    if (editingSlIdx == idx) {
                                                        editingSlIdx = -1
                                                        slIp = ""
                                                        slMaxSpeed = ""
                                                        slRemark = ""
                                                    }
                                                    onDeleteSpeedLimit(idx)
                                                },
                                                enabled = !configState.isSaving,
                                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 5.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Danger.copy(alpha = 0.16f))
                                            ) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CyberColors.Danger, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Delete", color = CyberColors.Danger, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = CyberColors.BorderSubtle)
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (editingSlIdx >= 0) "EDIT RULE #${editingSlIdx + 1}" else "ADD SPEED LIMIT RULE",
                                color = CyberColors.TextMuted,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChipPill("IPv4", slProto == "IPV4", CyberColors.Primary) { slProto = "IPV4" }
                                FilterChipPill("IPv6", slProto == "IPV6", CyberColors.Secondary) { slProto = "IPV6" }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            OutlinedTextField(
                                value = slIp,
                                onValueChange = { slIp = it },
                                label = { Text("Target IP Address", fontSize = 13.sp) },
                                placeholder = { Text("e.g. 192.168.8.124", fontSize = 13.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = cyberInputColors()
                            )

                            val liveMbps = formatSpeedMbpsHint(slMaxSpeed)
                            OutlinedTextField(
                                value = slMaxSpeed,
                                onValueChange = { slMaxSpeed = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Max Speed (KB/s) $liveMbps", fontSize = 13.sp) },
                                placeholder = { Text("e.g. 500 (≈ 4 Mbps)", fontSize = 13.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = cyberInputColors()
                            )

                            OutlinedTextField(
                                value = slRemark,
                                onValueChange = { if (it.length <= 32) slRemark = it },
                                label = { Text("Remark (Optional)", fontSize = 13.sp) },
                                placeholder = { Text("e.g. Guest Phone", fontSize = 13.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = cyberInputColors()
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (editingSlIdx >= 0) {
                                Button(
                                    onClick = {
                                        editingSlIdx = -1
                                        slProto = "IPV4"
                                        slIp = ""
                                        slMaxSpeed = ""
                                        slRemark = ""
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.BgCardElevated)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = CyberColors.TextSecondary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Cancel", color = CyberColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            GradientActionButton(
                                text = if (editingSlIdx >= 0) "Update & Apply Rule" else "Add & Apply Rule",
                                icon = Icons.Rounded.Check,
                                colors = listOf(CyberColors.SecondaryDark, CyberColors.Secondary),
                                enabled = !configState.isSaving,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onSaveSpeedLimit(slProto, slIp, slMaxSpeed, slRemark, editingSlIdx)
                                    editingSlIdx = -1
                                    slIp = ""
                                    slMaxSpeed = ""
                                    slRemark = ""
                                }
                            )
                        }
                    }
                }
            }

            /* ==================== SUB-TAB 2: DHCP/DNS, IP RESERVATION & APN ==================== */
            2 -> {
                // Card 1: DHCP & Custom DNS (CMD 3)
                item(key = "dhcp_dns") {
                    CyberCard {
                        SectionHeader(
                            title = "DHCP & CUSTOM DNS",
                            icon = Icons.Rounded.Dns,
                            iconTint = CyberColors.Primary,
                            trailing = {
                                SmallStatusBadge(if (dhcpServer) "DHCP ON" else "DHCP OFF", if (dhcpServer) CyberColors.Secondary else CyberColors.TextMuted)
                            }
                        )

                        if (configState.dhcpMsg.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val c = if (configState.dhcpMsg.contains("error", true) || configState.dhcpMsg.contains("fail", true) || configState.dhcpMsg.contains("valid", true)) CyberColors.Danger else CyberColors.Secondary
                            Text(configState.dhcpMsg, color = c, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SettingSwitchRow(
                                title = "DHCP Server",
                                subtitle = "Auto-assign IP & DNS to clients",
                                checked = dhcpServer,
                                accent = CyberColors.Secondary,
                                onCheckedChange = { dhcpServer = it }
                            )

                            OutlinedTextField(
                                value = mainDns,
                                onValueChange = { mainDns = it },
                                label = { Text("Primary DNS", fontSize = 13.sp) },
                                placeholder = { Text("e.g. 192.168.8.1 or Blocky IP", fontSize = 13.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = cyberInputColors()
                            )

                            OutlinedTextField(
                                value = viceDns,
                                onValueChange = { viceDns = it },
                                label = { Text("Secondary DNS (Optional)", fontSize = 13.sp) },
                                placeholder = { Text("Backup DNS IP", fontSize = 13.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = cyberInputColors()
                            )

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = lanIp,
                                    onValueChange = { lanIp = it },
                                    label = { Text("LAN IP", fontSize = 12.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                    colors = cyberInputColors()
                                )
                                OutlinedTextField(
                                    value = netMask,
                                    onValueChange = { netMask = it },
                                    label = { Text("Subnet Mask", fontSize = 12.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                    colors = cyberInputColors()
                                )
                            }

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = ipBegin,
                                    onValueChange = { ipBegin = it },
                                    label = { Text("Pool Start IP", fontSize = 12.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                    colors = cyberInputColors()
                                )
                                OutlinedTextField(
                                    value = ipEnd,
                                    onValueChange = { ipEnd = it },
                                    label = { Text("Pool End IP", fontSize = 12.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                    colors = cyberInputColors()
                                )
                            }

                            OutlinedTextField(
                                value = leaseHours,
                                onValueChange = { leaseHours = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Lease Time (Hours)", fontSize = 13.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = cyberInputColors()
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        GradientActionButton(
                            text = "Save DHCP & DNS Settings",
                            icon = Icons.Rounded.Check,
                            colors = listOf(CyberColors.PrimaryDark, CyberColors.Primary),
                            enabled = !configState.isSaving,
                            onClick = {
                                onSaveDhcpDns(
                                    DhcpDnsConfig(lanIp, netMask, dhcpServer, mainDns, viceDns, ipBegin, ipEnd, leaseHours)
                                )
                            }
                        )
                    }
                }

                // Card 2: IP Address Reservation (CMD 115 — Zero Overlap, Zero Truncation)
                item(key = "ip_reservation_mgr") {
                    CyberCard(borderColor = CyberColors.Secondary.copy(alpha = 0.28f)) {
                        SectionHeader(
                            title = "IP RESERVATION (${configState.ipReservations.size})",
                            icon = Icons.Rounded.Shield,
                            iconTint = CyberColors.Violet,
                            trailing = {
                                if (configState.ipReservations.isNotEmpty()) {
                                    Button(
                                        onClick = { confirmClearRes = true },
                                        enabled = !configState.isSaving,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Danger.copy(alpha = 0.16f))
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CyberColors.Danger, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Delete All", color = CyberColors.Danger, fontSize = 12.sp, fontWeight = FontWeight.Bold, softWrap = false)
                                    }
                                }
                            }
                        )

                        if (configState.resMsg.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val isErr = configState.resMsg.contains("error", true) ||
                                configState.resMsg.contains("fail", true) ||
                                configState.resMsg.contains("valid", true) ||
                                configState.resMsg.contains("already", true)
                            Text(
                                text = configState.resMsg,
                                color = if (isErr) CyberColors.Danger else CyberColors.Secondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (configState.ipReservations.isEmpty()) {
                            Text(
                                text = "No static IP reservations configured.",
                                color = CyberColors.TextMuted,
                                fontSize = 13.sp
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                configState.ipReservations.forEachIndexed { idx, r ->
                                    val isEd = idx == editingResIdx
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(CyberColors.BgInner)
                                            .border(
                                                1.dp,
                                                if (isEd) CyberColors.Primary.copy(alpha = 0.55f) else CyberColors.BorderSubtle,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = r.ip,
                                                color = CyberColors.Primary,
                                                fontSize = 14.5.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = r.mac,
                                                color = CyberColors.TextSecondary,
                                                fontSize = 12.5.sp,
                                                fontFamily = FontFamily.Monospace,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        // Crisp, non-overlapping action buttons
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CompactIconBox(
                                                icon = Icons.Rounded.Edit,
                                                desc = "Edit",
                                                tint = CyberColors.Primary,
                                                bg = CyberColors.Primary.copy(alpha = 0.14f),
                                                border = CyberColors.Primary.copy(alpha = 0.3f),
                                                enabled = !configState.isSaving
                                            ) {
                                                editingResIdx = idx
                                                resIp = r.ip
                                                resMac = r.mac
                                            }
                                            CompactIconBox(
                                                icon = Icons.Rounded.DeleteOutline,
                                                desc = "Delete",
                                                tint = CyberColors.Danger,
                                                bg = CyberColors.Danger.copy(alpha = 0.16f),
                                                border = CyberColors.Danger.copy(alpha = 0.32f),
                                                enabled = !configState.isSaving
                                            ) {
                                                if (editingResIdx == idx) {
                                                    editingResIdx = -1
                                                    resIp = ""
                                                    resMac = ""
                                                }
                                                onDeleteIpReservation(idx)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = CyberColors.BorderSubtle)
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = if (editingResIdx >= 0) "EDIT RESERVATION #${editingResIdx + 1}" else "ADD STATIC IP RESERVATION",
                            color = CyberColors.TextMuted,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                        Spacer(modifier = Modifier.height(9.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            OutlinedTextField(
                                value = resIp,
                                onValueChange = { resIp = it },
                                label = { Text("IP Address", fontSize = 13.sp) },
                                placeholder = { Text("e.g. 192.168.8.124", fontSize = 13.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = cyberInputColors()
                            )
                            OutlinedTextField(
                                value = resMac,
                                onValueChange = { resMac = it },
                                label = { Text("MAC Address", fontSize = 13.sp) },
                                placeholder = { Text("e.g. DA:8A:8A:FE:68:24", fontSize = 13.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = cyberInputColors()
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (editingResIdx >= 0) {
                                Button(
                                    onClick = {
                                        editingResIdx = -1
                                        resIp = ""
                                        resMac = ""
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.BgCardElevated)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = CyberColors.TextSecondary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Cancel", color = CyberColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            GradientActionButton(
                                text = if (editingResIdx >= 0) "Update Reservation" else "Add & Save Reservation",
                                icon = Icons.Rounded.Check,
                                colors = listOf(CyberColors.SecondaryDark, CyberColors.Secondary),
                                enabled = !configState.isSaving,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onSaveIpReservation(resIp, resMac, editingResIdx)
                                    editingResIdx = -1
                                    resIp = ""
                                    resMac = ""
                                }
                            )
                        }
                    }
                }

                // Card 3: Main APN Config (CMD 213)
                item(key = "apn_main") {
                    CyberCard {
                        SectionHeader(
                            title = "MAIN APN SETTINGS",
                            icon = Icons.Rounded.Public,
                            iconTint = CyberColors.Primary
                        )

                        if (configState.apnMsg.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val c = if (configState.apnMsg.contains("error", true) || configState.apnMsg.contains("fail", true) || configState.apnMsg.contains("must", true)) CyberColors.Danger else CyberColors.Secondary
                            Text(configState.apnMsg, color = c, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SettingSwitchRow(
                                title = "NAT",
                                subtitle = "Network Address Translation (Default ON)",
                                checked = natEnabled,
                                accent = CyberColors.Secondary,
                                onCheckedChange = { natEnabled = it }
                            )

                            OutlinedTextField(
                                value = mtu,
                                onValueChange = { mtu = it.filter { ch -> ch.isDigit() } },
                                label = { Text("MTU (IPv4: 576–1500 · IPv6: 1280–1500)", fontSize = 12.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = cyberInputColors()
                            )

                            SelectorDropdownRow(
                                label = "PDP Type",
                                selectedValue = pdpType,
                                options = PDP_OPTIONS,
                                accent = CyberColors.Primary,
                                onSelected = { pdpType = it }
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        GradientActionButton(
                            text = "Save Main APN Config",
                            icon = Icons.Rounded.Check,
                            colors = listOf(CyberColors.PrimaryDark, CyberColors.Primary),
                            enabled = !configState.isSaving,
                            onClick = { onSaveApnMain(ApnMainConfig(natEnabled, mtu, pdpType)) }
                        )
                    }
                }

                // Card 4: APN Profiles List (CMD 248)
                item(key = "apn_profiles") {
                    CyberCard {
                        SectionHeader(
                            title = "APN PROFILES (${configState.apnProfiles.size})",
                            icon = Icons.Rounded.ViewList,
                            iconTint = CyberColors.Violet,
                            trailing = {
                                Button(
                                    onClick = { confirmResetApn = true },
                                    enabled = !configState.isSaving,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Danger.copy(alpha = 0.16f))
                                ) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = CyberColors.Danger, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reset", color = CyberColors.Danger, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (configState.apnProfiles.isEmpty()) {
                            Text("No APN profiles loaded.", color = CyberColors.TextMuted, fontSize = 13.5.sp)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                configState.apnProfiles.forEachIndexed { idx, p ->
                                    val border = if (p.defaultFlag) CyberColors.Secondary.copy(alpha = 0.5f) else CyberColors.BorderSubtle
                                    val bg = if (p.defaultFlag) CyberColors.Secondary.copy(alpha = 0.06f) else CyberColors.BgInner
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(bg)
                                            .border(1.dp, border, RoundedCornerShape(12.dp))
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(p.name, color = CyberColors.TextMain, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(p.apnName.ifBlank { "(Auto)" }, color = CyberColors.Primary, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (p.defaultFlag) {
                                                SmallStatusBadge("ACTIVE", CyberColors.Secondary)
                                            } else {
                                                Button(
                                                    onClick = { onSetDefaultApn(idx) },
                                                    enabled = !configState.isSaving,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.BgCardElevated)
                                                ) {
                                                    Text("Set Default", color = CyberColors.Primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                                if (p.editFlag) {
                                                    CompactIconBox(
                                                        icon = Icons.Rounded.DeleteOutline,
                                                        desc = "Delete",
                                                        tint = CyberColors.Danger,
                                                        bg = CyberColors.Danger.copy(alpha = 0.16f),
                                                        border = CyberColors.Danger.copy(alpha = 0.32f),
                                                        enabled = !configState.isSaving
                                                    ) {
                                                        onDeleteCustomApn(idx)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = CyberColors.BorderSubtle)
                        Spacer(modifier = Modifier.height(10.dp))

                        Text("ADD CUSTOM APN", color = CyberColors.TextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newApnName,
                                onValueChange = { newApnName = it },
                                placeholder = { Text("Profile Name", fontSize = 13.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                                colors = cyberInputColors()
                            )
                            OutlinedTextField(
                                value = newApnVal,
                                onValueChange = { newApnVal = it },
                                placeholder = { Text("APN (e.g. htwap)", fontSize = 13.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                                colors = cyberInputColors()
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                onAddCustomApn(newApnName, newApnVal)
                                newApnName = ""
                                newApnVal = ""
                            },
                            enabled = !configState.isSaving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberColors.BgCardElevated)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = CyberColors.Primary, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add APN Profile", color = CyberColors.Primary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                    }
                }
            }

            /* ==================== SUB-TAB 3: LAN POOLS & DHCP LEASES ==================== */
            3 -> {
                item(key = "dhcp_pools") {
                    CyberCard {
                        SectionHeader(
                            title = "DHCP POOLS (CMD 208)",
                            icon = Icons.Rounded.Hub,
                            iconTint = CyberColors.Primary,
                            trailing = {
                                CompactIconBox(
                                    icon = Icons.Rounded.Refresh,
                                    desc = "Reload",
                                    tint = CyberColors.TextSecondary,
                                    bg = CyberColors.BgCardElevated,
                                    enabled = true,
                                    onClick = onReloadConfigs
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        if (configState.dhcpPools.isEmpty()) {
                            Text("Loading DHCP interfaces...", color = CyberColors.TextMuted, fontSize = 13.5.sp)
                        } else {
                            val safeIdx = poolIdx.coerceIn(0, configState.dhcpPools.lastIndex)
                            val pool = configState.dhcpPools[safeIdx]

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                configState.dhcpPools.forEachIndexed { i, p ->
                                    FilterChipPill(p.iface.uppercase(Locale.US), i == safeIdx, CyberColors.Primary) { poolIdx = i }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                KeyValueRow("LAN Gateway IP", pool.lanIp, CyberColors.Primary)
                                KeyValueRow("DHCP Server", if (pool.enabled) "Enabled" else "Disabled", if (pool.enabled) CyberColors.Secondary else CyberColors.TextMuted, monospace = false)
                                KeyValueRow("Subnet Mask", pool.netmask)
                                KeyValueRow("IP Pool Range", "${pool.startIp} – ${pool.endIp}")
                                KeyValueRow("Interface / MAC", "${pool.iface} · ${pool.mac}")
                            }
                        }
                    }
                }

                item(key = "dhcp_leases") {
                    CyberCard {
                        SectionHeader(
                            title = "DHCP LEASES (${configState.dhcpLeases.size})",
                            icon = Icons.Rounded.SettingsEthernet,
                            iconTint = CyberColors.Secondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        if (configState.dhcpLeases.isEmpty()) {
                            Text("No active DHCP leases found.", color = CyberColors.TextMuted, fontSize = 13.5.sp)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                configState.dhcpLeases.forEach { lease ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(CyberColors.BgInner)
                                            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(12.dp))
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(lease.hostname, color = CyberColors.TextMain, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            InlineCopyText(lease.ip, CyberColors.Primary)
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            InlineCopyText(lease.mac, CyberColors.TextMuted, fontSizeSp = 12f)
                                            Text("Exp: ${lease.expires}", color = CyberColors.TextMuted, fontSize = 11.5.sp, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "ip_reservations_summary") {
                    CyberCard {
                        SectionHeader(
                            title = "IP RESERVATIONS (${configState.ipReservations.size})",
                            icon = Icons.Rounded.Shield,
                            iconTint = CyberColors.Violet,
                            trailing = {
                                TextButton(onClick = { onSelectSubTab(2) }) {
                                    Text("Manage", color = CyberColors.Primary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (configState.ipReservations.isEmpty()) {
                            Text("No static IP reservations configured.", color = CyberColors.TextMuted, fontSize = 13.5.sp)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                configState.ipReservations.forEach { r ->
                                    KeyValueRow(r.mac, r.ip, CyberColors.Primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingBlock?.let { (mac, host, subcmd) ->
        val bandLabel = if (subcmd == "0") "5G" else "2.4G"
        val display = if (host.isNotBlank() && host != "*") host else mac
        AlertDialog(
            onDismissRequest = { pendingBlock = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = CyberColors.BgCardElevated,
            tonalElevation = 0.dp,
            title = { Text("Block Device?", color = CyberColors.Danger, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = { Text("Block \"$display\" ($mac) on $bandLabel Wi-Fi?", color = CyberColors.TextMain, fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        onBlockDevice(mac, host, subcmd)
                        manualMac = ""
                        manualRemark = ""
                        pendingBlock = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.DangerDark)
                ) { Text("Block", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingBlock = null }) { Text("Cancel", color = CyberColors.TextMuted, fontSize = 14.sp) }
            }
        )
    }

    if (confirmResetApn) {
        AlertDialog(
            onDismissRequest = { confirmResetApn = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = CyberColors.BgCardElevated,
            tonalElevation = 0.dp,
            title = { Text("Reset APN List?", color = CyberColors.Danger, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = { Text("Restore APN profiles to factory defaults?", color = CyberColors.TextMain, fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        onResetApn()
                        confirmResetApn = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.DangerDark)
                ) { Text("Reset", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetApn = false }) { Text("Cancel", color = CyberColors.TextMuted, fontSize = 14.sp) }
            }
        )
    }

    if (confirmClearSl) {
        AlertDialog(
            onDismissRequest = { confirmClearSl = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = CyberColors.BgCardElevated,
            tonalElevation = 0.dp,
            title = { Text("Clear All Speed Limits?", color = CyberColors.Danger, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = { Text("Remove all ${configState.speedLimitRules.size} speed limit rules and apply changes?", color = CyberColors.TextMain, fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllSpeedLimits()
                        editingSlIdx = -1
                        confirmClearSl = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.DangerDark)
                ) { Text("Clear All", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearSl = false }) { Text("Cancel", color = CyberColors.TextMuted, fontSize = 14.sp) }
            }
        )
    }

    if (confirmClearRes) {
        AlertDialog(
            onDismissRequest = { confirmClearRes = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = CyberColors.BgCardElevated,
            tonalElevation = 0.dp,
            title = { Text("Delete All Reservations?", color = CyberColors.Danger, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = { Text("Delete all ${configState.ipReservations.size} static IP reservations?", color = CyberColors.TextMain, fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAllIpReservations()
                        editingResIdx = -1
                        confirmClearRes = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.DangerDark)
                ) { Text("Delete All", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearRes = false }) { Text("Cancel", color = CyberColors.TextMuted, fontSize = 14.sp) }
            }
        )
    }
}

/* ==================== Shared Helpers & Clean Non-Overlapping Icon Box ==================== */

@Composable
private fun CompactIconBox(
    icon: ImageVector,
    desc: String,
    tint: Color,
    bg: Color,
    border: Color = CyberColors.Border,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun InlineCopyText(
    value: String,
    textColor: Color,
    fontSizeSp: Float = 13f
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
            .clip(RoundedCornerShape(10.dp))
            .background(if (copied) CyberColors.Secondary.copy(alpha = 0.14f) else CyberColors.BgCardElevated.copy(alpha = 0.6f))
            .border(
                1.dp,
                if (copied) CyberColors.Secondary.copy(alpha = 0.45f) else CyberColors.BorderSubtle,
                RoundedCornerShape(10.dp)
            )
            .clickable(enabled = value.isNotBlank() && value != "-") {
                clipboard.setText(AnnotatedString(value))
                copied = true
            }
            .padding(horizontal = 7.dp, vertical = 3.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = if (copied) "Copied" else value,
            color = if (copied) CyberColors.Secondary else textColor,
            fontSize = fontSizeSp.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
        Icon(
            imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
            contentDescription = "Copy",
            tint = if (copied) CyberColors.Secondary else CyberColors.TextMuted,
            modifier = Modifier.size(13.dp)
        )
    }
}

@Composable
private fun InfoBanner(text: String, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 13.dp, vertical = 10.dp)
    ) {
        Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SmallStatusBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text, color = color, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, softWrap = false)
    }
}

@Composable
private fun ClientRowCard(client: WifiClient, onBlock: () -> Unit) {
    val is5g = client.band == "5G"
    val bandColor = if (is5g) CyberColors.Secondary else CyberColors.Primary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(12.dp))
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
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
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CyberColors.BgCardElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Smartphone, contentDescription = null, tint = bandColor, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            text = if (client.host == "*") "Unknown Device" else client.host,
                            color = CyberColors.TextMain,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        SmallStatusBadge(client.band, bandColor)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    InlineCopyText(value = client.ip, textColor = CyberColors.Primary, fontSizeSp = 12.5f)
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onBlock,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Danger.copy(alpha = 0.18f))
            ) {
                Icon(Icons.Rounded.Block, contentDescription = null, tint = CyberColors.Danger, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Block", color = CyberColors.Danger, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, softWrap = false)
            }
        }

        HorizontalDivider(color = CyberColors.BorderSubtle)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            InlineCopyText(value = client.mac, textColor = CyberColors.TextSecondary, fontSizeSp = 12f)
            if (client.rssi.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Wifi, contentDescription = null, tint = CyberColors.Secondary, modifier = Modifier.size(15.dp))
                    Text(
                        text = "${client.rssi} dBm",
                        color = CyberColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = client.ssid,
                color = CyberColors.TextMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = CyberColors.Secondary, modifier = Modifier.size(14.dp))
                    Text(
                        text = formatLinkRate(client.txRate),
                        color = CyberColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = CyberColors.Primary, modifier = Modifier.size(14.dp))
                    Text(
                        text = formatLinkRate(client.rxRate),
                        color = CyberColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockedRowCard(entry: BlockedEntry, onUnblock: () -> Unit) {
    val bandColor = if (entry.band == "5G") CyberColors.Secondary else CyberColors.Primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(12.dp))
            .padding(13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = entry.remarks.ifBlank { "Unnamed Device" },
                    color = CyberColors.TextMain,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                SmallStatusBadge(entry.band, bandColor)
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(entry.mac, color = CyberColors.TextMuted, fontSize = 12.5.sp, fontFamily = FontFamily.Monospace)
        }

        Spacer(modifier = Modifier.width(8.dp))

        Button(
            onClick = onUnblock,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Secondary.copy(alpha = 0.18f))
        ) {
            Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, tint = CyberColors.Secondary, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text("Unblock", color = CyberColors.Secondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, softWrap = false)
        }
    }
}

private fun formatLinkRate(rateStr: String): String {
    val n = rateStr.toFloatOrNull() ?: return "-"
    if (n <= 0f) return "-"
    return if (n >= 1000f) String.format(Locale.US, "%.1fM", n / 1000f) else "${n.toInt()}K"
}

private fun formatSpeedMbpsHint(kbpsStr: String): String {
    val kb = kbpsStr.toFloatOrNull() ?: return ""
    if (kb <= 0f) return ""
    val mbps = (kb * 8f) / 1000f
    return if (mbps >= 1f) String.format(Locale.US, "(%.2f Mbps)", mbps)
    else String.format(Locale.US, "(%.3f Mbps)", mbps)
}
