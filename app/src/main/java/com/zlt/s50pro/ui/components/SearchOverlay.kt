package com.zlt.s50pro.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zlt.s50pro.data.AppTab
import com.zlt.s50pro.data.NavTarget
import com.zlt.s50pro.data.NetworkConfigUiState
import com.zlt.s50pro.data.RouterUiState
import com.zlt.s50pro.data.V2RayUiState
import com.zlt.s50pro.ui.theme.CyberColors
import kotlinx.coroutines.delay
import java.util.Locale

private enum class SearchCat(val label: String) {
    ALL("All"),
    WIFI("Wi-Fi"),
    APN_DNS("APN/DNS"),
    CLIENTS("Clients"),
    DEVICE("Device"),
    V2RAY("V2Ray"),
    SMS("SMS")
}

private data class SearchEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val category: SearchCat,
    val keywords: String,
    val icon: ImageVector,
    val tint: Color = CyberColors.Primary,
    val target: NavTarget,
    val quickPin: Boolean = false
)

@Composable
fun GlobalSearchOverlay(
    routerState: RouterUiState,
    configState: NetworkConfigUiState,
    v2rayState: V2RayUiState,
    onDismiss: () -> Unit,
    onSelectTarget: (NavTarget) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf(SearchCat.ALL) }

    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    BackHandler {
        keyboard?.hide()
        onDismiss()
    }

    LaunchedEffect(Unit) {
        delay(80)
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
    }

    // Build complete live + static searchable index
    val allEntries = remember(routerState, configState, v2rayState) {
        buildSearchIndex(routerState, configState, v2rayState)
    }

    val filtered = remember(allEntries, query, selectedCat) {
        val catFiltered = if (selectedCat == SearchCat.ALL) allEntries
        else allEntries.filter { it.category == selectedCat }

        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) {
            catFiltered
        } else {
            val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }
            catFiltered
                .mapNotNull { entry ->
                    val titleLc = entry.title.lowercase(Locale.US)
                    val subLc = entry.subtitle.lowercase(Locale.US)
                    val kwLc = entry.keywords.lowercase(Locale.US)
                    val combined = "$titleLc $subLc $kwLc"
                    if (tokens.all { combined.contains(it) }) {
                        val score = when {
                            titleLc.startsWith(q) -> 100
                            titleLc.contains(q) -> 80
                            subLc.contains(q) -> 55
                            else -> 35
                        }
                        score to entry
                    } else null
                }
                .sortedByDescending { it.first }
                .map { it.second }
        }
    }

    val quickShortcuts = remember(allEntries) {
        allEntries.filter { it.quickPin }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Telegram-style Rounded Pill Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .height(50.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(CyberColors.BgCardElevated)
                .border(1.dp, CyberColors.Border, RoundedCornerShape(26.dp))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable {
                        keyboard?.hide()
                        onDismiss()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = CyberColors.TextSecondary,
                    modifier = Modifier.size(21.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search settings, Wi-Fi, clients, DNS...",
                        color = CyberColors.TextMuted,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = CyberColors.TextMain,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(CyberColors.Primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            filtered.firstOrNull()?.let { first ->
                                keyboard?.hide()
                                onSelectTarget(first.target)
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }

            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { query = "" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = CyberColors.TextMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = CyberColors.Primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Category Filter Bar (Telegram-style horizontal tabs)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SearchCat.entries.forEach { cat ->
                FilterChipPill(
                    label = cat.label,
                    selected = selectedCat == cat,
                    accent = CyberColors.Primary
                ) { selectedCat = cat }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = CyberColors.BorderSubtle)

        // Results / Quick Jump List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Quick Jump Chips when search bar is empty on "All"
            if (query.isBlank() && selectedCat == SearchCat.ALL) {
                item(key = "quick_jump_title") {
                    Text(
                        text = "QUICK ACCESS",
                        color = CyberColors.TextMuted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                item(key = "quick_jump_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickShortcuts.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CyberColors.BgCard)
                                    .border(1.dp, CyberColors.Border, RoundedCornerShape(12.dp))
                                    .clickable {
                                        keyboard?.hide()
                                        onSelectTarget(item.target)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(item.icon, contentDescription = null, tint = item.tint, modifier = Modifier.size(17.dp))
                                Text(
                                    text = item.title,
                                    color = CyberColors.TextMain,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                item(key = "all_section_title") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "ALL SETTINGS & LIVE ITEMS",
                        color = CyberColors.TextMuted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                }
            } else {
                item(key = "result_count") {
                    Text(
                        text = "${filtered.size} ${if (filtered.size == 1) "result" else "results"}",
                        color = CyberColors.TextMuted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty_search") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 42.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = CyberColors.TextMuted,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = "No matches for \"$query\"",
                            color = CyberColors.TextSecondary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Try: Wi-Fi, Speed Limit, DNS, IP Reserve, Band Lock, IMEI, V2Ray",
                            color = CyberColors.TextMuted,
                            fontSize = 12.5.sp
                        )
                    }
                }
            } else {
                items(items = filtered, key = { it.id }) { entry ->
                    SearchResultRow(entry) {
                        keyboard?.hide()
                        onSelectTarget(entry.target)
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    entry: SearchEntry,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CyberColors.BgCard)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(entry.tint.copy(alpha = 0.13f))
                .border(1.dp, entry.tint.copy(alpha = 0.28f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(entry.icon, contentDescription = null, tint = entry.tint, modifier = Modifier.size(21.dp))
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = entry.title,
                    color = CyberColors.TextMain,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(CyberColors.BgInner)
                        .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = entry.badge,
                        color = CyberColors.TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Text(
                text = entry.subtitle,
                color = CyberColors.TextMuted,
                fontSize = 12.sp,
                fontFamily = if (entry.subtitle.contains(":")) FontFamily.Monospace else FontFamily.Default,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = CyberColors.TextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun buildSearchIndex(
    router: RouterUiState,
    config: NetworkConfigUiState,
    v2ray: V2RayUiState
): List<SearchEntry> = buildList {
    // 1. Live Connected Clients (Dynamic — searchable by hostname, IP, MAC, SSID, band)
    router.clients.forEachIndexed { i, c ->
        val name = if (c.host == "*" || c.host.isBlank()) "Unknown Device" else c.host
        add(
            SearchEntry(
                id = "live_client_${i}_${c.mac}",
                title = name,
                subtitle = "${c.ip} · ${c.mac}",
                badge = "${c.band} Client",
                category = SearchCat.CLIENTS,
                keywords = "client device phone laptop connected wifi $name ${c.ip} ${c.mac} ${c.ssid} ${c.band}",
                icon = Icons.Rounded.Smartphone,
                tint = if (c.band == "5G") CyberColors.Secondary else CyberColors.Primary,
                target = NavTarget(AppTab.NETWORK, subTab = 0, sectionKey = "connected_clients")
            )
        )
    }

    // 2. Live Speed Limit Rules (Dynamic)
    config.speedLimitRules.forEachIndexed { i, r ->
        val title = if (r.remark.isNotBlank()) "Limit: ${r.remark.trim()}" else "Limit: ${r.ip}"
        add(
            SearchEntry(
                id = "live_sl_${i}_${r.ip}",
                title = title,
                subtitle = "${r.ip} · ${r.maxSpeed} KB/s (${if (r.enableRule) "Active" else "Off"})",
                badge = "Speed Limit",
                category = SearchCat.WIFI,
                keywords = "speed limit rule bandwidth throttle kb mbps ${r.ip} ${r.remark} ${r.maxSpeed}",
                icon = Icons.Rounded.Speed,
                tint = CyberColors.Secondary,
                target = NavTarget(AppTab.NETWORK, subTab = 1, sectionKey = "speed_limit_rules")
            )
        )
    }

    // 3. Live IP Reservations (Dynamic)
    config.ipReservations.forEachIndexed { i, r ->
        add(
            SearchEntry(
                id = "live_res_${i}_${r.mac}",
                title = "Reserved ${r.ip}",
                subtitle = r.mac,
                badge = "IP Reserve",
                category = SearchCat.APN_DNS,
                keywords = "ip address reservation static dhcp mac bind ${r.ip} ${r.mac}",
                icon = Icons.Rounded.Shield,
                tint = CyberColors.Secondary,
                target = NavTarget(AppTab.NETWORK, subTab = 2, sectionKey = "ip_reservation_mgr")
            )
        )
    }

    // 4. Live V2Ray Profiles (Dynamic)
    v2ray.profiles.forEach { p ->
        add(
            SearchEntry(
                id = "live_v2_${p.id}",
                title = p.name,
                subtitle = "${p.server} · ${p.protocol.uppercase(Locale.US)}",
                badge = if (p.current) "Active V2Ray" else "V2Ray",
                category = SearchCat.V2RAY,
                keywords = "v2ray xray vless vmess trojan profile proxy server ${p.name} ${p.server} ${p.protocol} ${p.network}",
                icon = Icons.Rounded.VpnKey,
                tint = if (p.current) CyberColors.Secondary else CyberColors.Primary,
                target = NavTarget(AppTab.V2RAY, sectionKey = "v2_profiles")
            )
        )
    }

    // 5. Core Settings & Telemetry Catalog (Directly Mapped to Tabs + Sub-Tabs + Sections)
    add(
        SearchEntry(
            id = "s_band_lock",
            title = "4G Band Lock",
            subtitle = "Lock LTE bands B1, B3, B5, B8, B38, B40, B41",
            badge = "Home",
            category = SearchCat.DEVICE,
            keywords = "band lock 4g lte frequency b1 b3 b5 b8 b38 b40 b41 mask ca carrier",
            icon = Icons.Rounded.Tune,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.HOME, sectionKey = "band_lock"),
            quickPin = true
        )
    )
    add(
        SearchEntry(
            id = "s_speed_limit",
            title = "Device Speed Limit Rules",
            subtitle = "Throttle bandwidth per device IP (KB/s)",
            badge = "Wi-Fi",
            category = SearchCat.WIFI,
            keywords = "speed limit throttle bandwidth qos max speed kb mbps firewall rule",
            icon = Icons.Rounded.Speed,
            tint = CyberColors.Secondary,
            target = NavTarget(AppTab.NETWORK, subTab = 1, sectionKey = "speed_limit_rules"),
            quickPin = true
        )
    )
    add(
        SearchEntry(
            id = "s_ip_reserve",
            title = "IP Address Reservation",
            subtitle = "Bind static LAN IP to MAC address",
            badge = "APN/DNS",
            category = SearchCat.APN_DNS,
            keywords = "ip address reservation static ip mac bind dhcp fixed",
            icon = Icons.Rounded.Shield,
            tint = CyberColors.Secondary,
            target = NavTarget(AppTab.NETWORK, subTab = 2, sectionKey = "ip_reservation_mgr"),
            quickPin = true
        )
    )
    add(
        SearchEntry(
            id = "s_dhcp_dns",
            title = "DHCP & Custom DNS",
            subtitle = "Primary/Secondary DNS, Blocky, LAN IP, Pool & Lease",
            badge = "APN/DNS",
            category = SearchCat.APN_DNS,
            keywords = "dns primary secondary blocky nextdns adguard dhcp lan ip subnet mask pool lease time",
            icon = Icons.Rounded.Dns,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.NETWORK, subTab = 2, sectionKey = "dhcp_dns"),
            quickPin = true
        )
    )
    add(
        SearchEntry(
            id = "s_wifi_24",
            title = "2.4G Wi-Fi Settings",
            subtitle = "SSID (${config.wifi24Basic.ssid.ifBlank { "-" }}), Password, Hide SSID",
            badge = "Wi-Fi",
            category = SearchCat.WIFI,
            keywords = "wifi 2.4g 2.4ghz ssid password key wpa2 wpa3 broadcast hide security aux",
            icon = Icons.Rounded.Wifi,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.NETWORK, subTab = 1, wifiBandIdx = 0, sectionKey = "wifi_basic"),
            quickPin = true
        )
    )
    add(
        SearchEntry(
            id = "s_wifi_5",
            title = "5G Wi-Fi Settings",
            subtitle = "SSID (${config.wifi5Basic.ssid.ifBlank { "-" }}), Band Steering, Password",
            badge = "Wi-Fi",
            category = SearchCat.WIFI,
            keywords = "wifi 5g 5ghz ssid password key optimization band steering wpa2 wpa3 broadcast",
            icon = Icons.Rounded.Wifi,
            tint = CyberColors.Secondary,
            target = NavTarget(AppTab.NETWORK, subTab = 1, wifiBandIdx = 1, sectionKey = "wifi_basic"),
            quickPin = true
        )
    )
    add(
        SearchEntry(
            id = "s_wifi_24_adv",
            title = "2.4G Radio Advance",
            subtitle = "Channel, 20/40MHz Bandwidth, TX Power, WMM, Mode",
            badge = "Wi-Fi",
            category = SearchCat.WIFI,
            keywords = "2.4g advance channel bandwidth 20mhz 40mhz tx power wmm mode 11b 11g 11n country",
            icon = Icons.Rounded.Tune,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.NETWORK, subTab = 1, wifiBandIdx = 0, sectionKey = "wifi_adv")
        )
    )
    add(
        SearchEntry(
            id = "s_wifi_5_adv",
            title = "5G Radio Advance",
            subtitle = "Channel 36–48, 80MHz Bandwidth, TX Power, 11ac",
            badge = "Wi-Fi",
            category = SearchCat.WIFI,
            keywords = "5g advance channel 36 40 44 48 bandwidth 80mhz tx power wmm 11ac dfs",
            icon = Icons.Rounded.Tune,
            tint = CyberColors.Secondary,
            target = NavTarget(AppTab.NETWORK, subTab = 1, wifiBandIdx = 1, sectionKey = "wifi_adv")
        )
    )
    add(
        SearchEntry(
            id = "s_clients",
            title = "Connected Wi-Fi Clients",
            subtitle = "${router.clients.size} active devices · Copy IP/MAC or Block",
            badge = "Clients",
            category = SearchCat.CLIENTS,
            keywords = "connected clients devices users phones ip mac copy block",
            icon = Icons.Rounded.Devices,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.NETWORK, subTab = 0, sectionKey = "connected_clients"),
            quickPin = true
        )
    )
    add(
        SearchEntry(
            id = "s_blacklist",
            title = "MAC Blacklist (Block / Unblock)",
            subtitle = "${router.blockedEntries.size} blocked devices across 2.4G & 5G",
            badge = "Clients",
            category = SearchCat.CLIENTS,
            keywords = "mac blacklist block unblock filter deny kick device",
            icon = Icons.Rounded.Shield,
            tint = CyberColors.Danger,
            target = NavTarget(AppTab.NETWORK, subTab = 0, sectionKey = "blacklist_card")
        )
    )
    add(
        SearchEntry(
            id = "s_apn_main",
            title = "Main APN (NAT, MTU, PDP Type)",
            subtitle = "MTU ${config.apnMain.mtu} · PDP ${config.apnMain.pdpType}",
            badge = "APN/DNS",
            category = SearchCat.APN_DNS,
            keywords = "apn nat mtu pdp ipv4 ipv6 internet cellular",
            icon = Icons.Rounded.Public,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.NETWORK, subTab = 2, sectionKey = "apn_main")
        )
    )
    add(
        SearchEntry(
            id = "s_apn_profiles",
            title = "APN Profiles & Reset",
            subtitle = "Switch default APN, add custom APN, or reset",
            badge = "APN/DNS",
            category = SearchCat.APN_DNS,
            keywords = "apn profiles hutch dialog airtel htwap add custom reset default",
            icon = Icons.Rounded.ViewList,
            tint = CyberColors.Secondary,
            target = NavTarget(AppTab.NETWORK, subTab = 2, sectionKey = "apn_profiles")
        )
    )
    add(
        SearchEntry(
            id = "s_lan_pools",
            title = "DHCP Pools & Interfaces",
            subtitle = "View br0 / br1 / br2 LAN gateways & ranges",
            badge = "LAN",
            category = SearchCat.APN_DNS,
            keywords = "lan dhcp pool br0 br1 br2 gateway subnet interface",
            icon = Icons.Rounded.Hub,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.NETWORK, subTab = 3, sectionKey = "dhcp_pools")
        )
    )
    add(
        SearchEntry(
            id = "s_dhcp_leases",
            title = "Active DHCP Leases",
            subtitle = "${config.dhcpLeases.size} leased client IPs & expiry times",
            badge = "LAN",
            category = SearchCat.APN_DNS,
            keywords = "dhcp leases ip mac hostname expire",
            icon = Icons.Rounded.SettingsEthernet,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.NETWORK, subTab = 3, sectionKey = "dhcp_leases")
        )
    )
    add(
        SearchEntry(
            id = "s_signal",
            title = "4G LTE Signal Gauges",
            subtitle = "RSSI ${router.rssi}, RSRP ${router.rsrp?.toInt() ?: "-"}, SINR ${router.sinr?.toInt() ?: "-"}",
            badge = "Home",
            category = SearchCat.DEVICE,
            keywords = "signal rssi rsrp rsrq sinr lte 4g strength dbm antenna",
            icon = Icons.Rounded.SignalCellularAlt,
            tint = CyberColors.Secondary,
            target = NavTarget(AppTab.HOME, sectionKey = "lte_signal_rings")
        )
    )
    add(
        SearchEntry(
            id = "s_speed_usage",
            title = "Live Speed & Session Usage",
            subtitle = "DL ${router.dlSpeedRaw} · UL ${router.ulSpeedRaw}",
            badge = "Home",
            category = SearchCat.DEVICE,
            keywords = "live speed download upload mbps kbps session data usage traffic",
            icon = Icons.Rounded.Speed,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.HOME, sectionKey = "speed_traffic_rings")
        )
    )
    add(
        SearchEntry(
            id = "s_charts",
            title = "Live Telemetry Graphs",
            subtitle = "Speed History & Signal History charts",
            badge = "Home",
            category = SearchCat.DEVICE,
            keywords = "graph chart telemetry history speed signal plot",
            icon = Icons.Rounded.NetworkCheck,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.HOME, sectionKey = "live_graphs")
        )
    )
    add(
        SearchEntry(
            id = "s_cpu_ram",
            title = "CPU, RAM & FLASH Storage",
            subtitle = "RAM ${router.memUsedPercent}% · FLASH ${router.flashUsedPercent}% · Runtime",
            badge = "Device",
            category = SearchCat.DEVICE,
            keywords = "cpu ram memory flash storage tmpfs ubi0 uptime runtime load kernel",
            icon = Icons.Rounded.Memory,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.DEVICE, subTab = 0, sectionKey = "hw_rings")
        )
    )
    add(
        SearchEntry(
            id = "s_device_fw",
            title = "Firmware, Hardware & Serial Number",
            subtitle = "FW ${router.fwVersion} · SN ${router.deviceSn}",
            badge = "Device",
            category = SearchCat.DEVICE,
            keywords = "firmware hardware software version serial number sn model build kernel",
            icon = Icons.Rounded.Storage,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.DEVICE, subTab = 0, sectionKey = "device_version")
        )
    )
    add(
        SearchEntry(
            id = "s_modem_sim",
            title = "IMEI, IMSI, ICCID & SIM Info",
            subtitle = "IMEI ${router.imei} · ${router.simSlot}",
            badge = "Device",
            category = SearchCat.DEVICE,
            keywords = "imei imsi iccid msisdn phone number sim slot modem module copy",
            icon = Icons.Rounded.SimCard,
            tint = CyberColors.Secondary,
            target = NavTarget(AppTab.DEVICE, subTab = 0, sectionKey = "modem_sim"),
            quickPin = true
        )
    )
    add(
        SearchEntry(
            id = "s_wan_details",
            title = "WAN & Cellular Technical Specs",
            subtitle = "Cell ID, eNodeB, PCI, EARFCN, TAC, ECGI, QAM",
            badge = "Device",
            category = SearchCat.DEVICE,
            keywords = "wan cell id enodeb pci earfcn tac ecgi plmn mcs cqi qam bler roaming",
            icon = Icons.Rounded.CellTower,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.DEVICE, subTab = 1, sectionKey = "wan_params")
        )
    )
    add(
        SearchEntry(
            id = "s_ca_details",
            title = "Carrier Aggregation (CA) Carrier",
            subtitle = if (router.caActive) "Active · ${router.caCombo}" else "Standby",
            badge = "Device",
            category = SearchCat.DEVICE,
            keywords = "ca carrier aggregation secondary combo lte+ 4g+",
            icon = Icons.Rounded.Bolt,
            tint = CyberColors.Secondary,
            target = NavTarget(AppTab.DEVICE, subTab = 1, sectionKey = "ca_status")
        )
    )
    add(
        SearchEntry(
            id = "s_business_traffic",
            title = "Historical & Startup Data Traffic",
            subtitle = "Startup & total historical router traffic",
            badge = "Device",
            category = SearchCat.DEVICE,
            keywords = "traffic data usage historical startup gb mb",
            icon = Icons.Rounded.DataUsage,
            tint = CyberColors.Secondary,
            target = NavTarget(AppTab.DEVICE, subTab = 1, sectionKey = "business_traffic")
        )
    )
    add(
        SearchEntry(
            id = "s_v2ray_ctrl",
            title = "V2Ray Service Control (Start / Stop)",
            subtitle = "Xray: ${v2ray.xray} · Tunnel: ${v2ray.tun2socks}",
            badge = "V2Ray",
            category = SearchCat.V2RAY,
            keywords = "v2ray xray tun2socks start stop restart service proxy vpn",
            icon = Icons.Rounded.Terminal,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.V2RAY, sectionKey = "v2_controls"),
            quickPin = true
        )
    )
    add(
        SearchEntry(
            id = "s_v2ray_ip_ping",
            title = "V2Ray Public IP & Ping Latency",
            subtitle = "IP ${v2ray.publicIp} · Ping ${v2ray.pingText}",
            badge = "V2Ray",
            category = SearchCat.V2RAY,
            keywords = "public ip exit country ping latency ms speed test v2ray",
            icon = Icons.Rounded.Public,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.V2RAY, sectionKey = "v2_kpis")
        )
    )
    add(
        SearchEntry(
            id = "s_v2ray_udp",
            title = "V2Ray UDP Routes & Auto-Start",
            subtitle = "UDP ${if (v2ray.udpEnabled) "ON" else "OFF"} · Boot Auto-Start",
            badge = "V2Ray",
            category = SearchCat.V2RAY,
            keywords = "udp routes autostart boot v2ray xray toggle config",
            icon = Icons.Rounded.Tune,
            tint = CyberColors.Secondary,
            target = NavTarget(AppTab.V2RAY, sectionKey = "v2_config")
        )
    )
    add(
        SearchEntry(
            id = "s_v2ray_import",
            title = "Import V2Ray Link (VLESS / VMess)",
            subtitle = "Paste vless://, vmess://, or trojan:// link",
            badge = "V2Ray",
            category = SearchCat.V2RAY,
            keywords = "import link vless vmess trojan add server config v2ray",
            icon = Icons.Rounded.Download,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.V2RAY, sectionKey = "v2_import")
        )
    )
    add(
        SearchEntry(
            id = "s_sms_inbox",
            title = "SMS Inbox & Outbox",
            subtitle = "${router.smsInboxTotal} Inbox · ${router.smsUnread} Unread",
            badge = "SMS",
            category = SearchCat.SMS,
            keywords = "sms inbox outbox messages otp read delete",
            icon = Icons.Rounded.Sms,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.SMS, subTab = 0, sectionKey = "sms_main")
        )
    )
    add(
        SearchEntry(
            id = "s_sms_compose",
            title = "Send / Compose New SMS",
            subtitle = "Send text message from router SIM",
            badge = "SMS",
            category = SearchCat.SMS,
            keywords = "send sms compose write message text",
            icon = Icons.Rounded.Edit,
            tint = CyberColors.Secondary,
            target = NavTarget(AppTab.SMS, subTab = 2, sectionKey = "sms_main")
        )
    )
    add(
        SearchEntry(
            id = "s_app_settings",
            title = "Router Login & Poll Interval",
            subtitle = "Change router credentials & refresh speed (${router.pollMs / 1000}s)",
            badge = "Action",
            category = SearchCat.DEVICE,
            keywords = "login password username settings poll interval refresh",
            icon = Icons.Rounded.Settings,
            tint = CyberColors.Primary,
            target = NavTarget(AppTab.HOME, specialAction = "OPEN_SETTINGS")
        )
    )
    add(
        SearchEntry(
            id = "s_reboot",
            title = "Reboot ZLT S50 Router",
            subtitle = "Restart router (~60–90 seconds)",
            badge = "Action",
            category = SearchCat.DEVICE,
            keywords = "reboot restart power off router reset",
            icon = Icons.Rounded.PowerSettingsNew,
            tint = CyberColors.Danger,
            target = NavTarget(AppTab.HOME, specialAction = "OPEN_REBOOT")
        )
    )

    // 6. Live SMS Messages (recent inbox messages searchable by number/content)
    router.smsInbox.take(15).forEachIndexed { idx, msg ->
        add(
            SearchEntry(
                id = "live_sms_${idx}_${msg.index}",
                title = "SMS: ${msg.number}",
                subtitle = msg.content.replace(Regex("\\s+"), " "),
                badge = "Inbox",
                category = SearchCat.SMS,
                keywords = "sms message otp ${msg.number} ${msg.content}",
                icon = Icons.Rounded.Sms,
                tint = CyberColors.Primary,
                target = NavTarget(AppTab.SMS, subTab = 0, sectionKey = "sms_main")
            )
        )
    }
}
