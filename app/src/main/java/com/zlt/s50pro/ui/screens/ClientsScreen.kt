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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.zlt.s50pro.data.BlockedEntry
import com.zlt.s50pro.data.RouterUiState
import com.zlt.s50pro.data.WifiClient
import com.zlt.s50pro.ui.components.CyberCard
import com.zlt.s50pro.ui.components.SectionHeader
import com.zlt.s50pro.ui.theme.CyberColors
import java.util.Locale

@Composable
fun ClientsScreen(
    state: RouterUiState,
    onBlockDevice: (mac: String, remark: String, subcmd: String) -> Unit,
    onUnblockDevice: (mac: String, subcmd: String) -> Unit,
    onSyncBlacklist: () -> Unit
) {
    var bandFilter by remember { mutableStateOf("ALL") }
    var manualMac by remember { mutableStateOf("") }
    var manualRemark by remember { mutableStateOf("") }
    var manualSubcmd by remember { mutableStateOf("1") }
    var pendingBlock by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val filteredClients = remember(state.clients, bandFilter) {
        state.clients.filter { bandFilter == "ALL" || it.band == bandFilter }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.clientActionMsg.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CyberColors.Cyan.copy(alpha = 0.1f))
                        .border(1.dp, CyberColors.Cyan.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = state.clientActionMsg,
                        color = CyberColors.Cyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Connected Wi-Fi Clients Card
        item {
            CyberCard {
                SectionHeader(
                    title = "CONNECTED CLIENTS (${filteredClients.size})",
                    icon = Icons.Rounded.Devices,
                    iconTint = CyberColors.Cyan
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All Bands", "2.4G" to "2.4 GHz", "5G" to "5 GHz").forEach { (key, lbl) ->
                        FilterChipPill(
                            label = lbl,
                            selected = bandFilter == key,
                            onClick = { bandFilter = key }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (filteredClients.isEmpty()) {
                    Text(
                        text = "No connected clients on ${if (bandFilter == "ALL") "Wi-Fi" else bandFilter}.",
                        color = CyberColors.TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 14.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredClients.forEach { client ->
                            ClientRowItem(
                                client = client,
                                onBlockClick = {
                                    val sub = if (client.band == "5G") "0" else "1"
                                    pendingBlock = Triple(client.mac, client.host, sub)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Blocked List (CMD 278 Blacklist) Card
        item {
            CyberCard(borderColor = CyberColors.Red.copy(alpha = 0.32f)) {
                SectionHeader(
                    title = "BLOCKED LIST (${state.blockedEntries.size})",
                    icon = Icons.Rounded.Shield,
                    iconTint = CyberColors.RedLight,
                    trailing = {
                        Button(
                            onClick = onSyncBlacklist,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberColors.BgCardElevated)
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, tint = CyberColors.TextMain, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sync", color = CyberColors.TextMain, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RuleBadge("2.4G: ${state.filter24Mode.uppercase(Locale.US)}", state.filter24Mode == "deny")
                    RuleBadge("5G: ${state.filter5Mode.uppercase(Locale.US)}", state.filter5Mode == "deny")
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Manual Block MAC Form
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CyberColors.BgInner)
                        .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("MANUAL BLOCK MAC", color = CyberColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)

                    OutlinedTextField(
                        value = manualMac,
                        onValueChange = { manualMac = it },
                        placeholder = { Text("MAC Address (XX:XX:XX:XX:XX:XX)", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = cyberInputColors()
                    )

                    OutlinedTextField(
                        value = manualRemark,
                        onValueChange = { manualRemark = it },
                        placeholder = { Text("Device Name / Remark (optional)", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = cyberInputColors()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChipPill("2.4 GHz", manualSubcmd == "1") { manualSubcmd = "1" }
                            FilterChipPill("5 GHz", manualSubcmd == "0") { manualSubcmd = "0" }
                        }
                        Button(
                            onClick = {
                                if (manualMac.isNotBlank()) {
                                    pendingBlock = Triple(manualMac.trim(), manualRemark.trim(), manualSubcmd)
                                }
                            },
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Red.copy(alpha = 0.22f))
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = CyberColors.RedLight, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Block MAC", color = CyberColors.RedLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = CyberColors.BorderSubtle)
                Spacer(modifier = Modifier.height(10.dp))

                if (state.blockedEntries.isEmpty()) {
                    Text(
                        text = "No blocked devices in 2.4GHz or 5GHz blacklist.",
                        color = CyberColors.TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.blockedEntries.forEach { entry ->
                            BlockedRowItem(
                                entry = entry,
                                onUnblock = { onUnblockDevice(entry.mac, entry.subcmd) }
                            )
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
            containerColor = CyberColors.BgCard,
            title = { Text("Block Device?", color = CyberColors.RedLight, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Block \"$display\" ($mac) on $bandLabel Wi-Fi?\n\nNote: $bandLabel Wi-Fi may reconnect briefly.",
                    color = CyberColors.TextMain,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBlockDevice(mac, host, subcmd)
                        manualMac = ""
                        manualRemark = ""
                        pendingBlock = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Red)
                ) {
                    Text("Block", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBlock = null }) {
                    Text("Cancel", color = CyberColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun ClientRowItem(client: WifiClient, onBlockClick: () -> Unit) {
    val is5g = client.band == "5G"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(CyberColors.BgCardElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Smartphone,
                        contentDescription = null,
                        tint = if (is5g) CyberColors.PurpleLight else CyberColors.Cyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (client.host == "*") "Unknown Device" else client.host,
                            color = CyberColors.TextMain,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        BandBadge(client.band, is5g)
                    }
                    Text(
                        text = client.ip,
                        color = CyberColors.Cyan,
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onBlockClick,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Red.copy(alpha = 0.18f))
            ) {
                Icon(Icons.Rounded.Block, contentDescription = null, tint = CyberColors.RedLight, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Block", color = CyberColors.RedLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        HorizontalDivider(color = CyberColors.BorderSubtle)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = client.mac,
                color = CyberColors.TextMuted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (client.rssi.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Rounded.Wifi, contentDescription = null, tint = CyberColors.GreenLight, modifier = Modifier.size(12.dp))
                        Text("${client.rssi} dBm", color = CyberColors.TextSecondary, fontSize = 10.5.sp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = CyberColors.PurpleLight, modifier = Modifier.size(11.dp))
                    Text(formatLinkRate(client.txRate), color = CyberColors.TextSecondary, fontSize = 10.5.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = CyberColors.Cyan, modifier = Modifier.size(11.dp))
                    Text(formatLinkRate(client.rxRate), color = CyberColors.TextSecondary, fontSize = 10.5.sp)
                }
            }
        }
    }
}

@Composable
private fun BlockedRowItem(entry: BlockedEntry, onUnblock: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(11.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = entry.remarks.ifBlank { "Unnamed Device" },
                    color = CyberColors.TextMain,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                BandBadge(entry.band, entry.band == "5G")
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = entry.mac,
                color = CyberColors.TextMuted,
                fontSize = 11.5.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Button(
            onClick = onUnblock,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Green.copy(alpha = 0.18f))
        ) {
            Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, tint = CyberColors.GreenLight, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Unblock", color = CyberColors.GreenLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BandBadge(text: String, is5g: Boolean) {
    val c = if (is5g) CyberColors.PurpleLight else CyberColors.Cyan
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(c.copy(alpha = 0.14f))
            .border(1.dp, c.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, color = c, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, softWrap = false)
    }
}

@Composable
private fun RuleBadge(text: String, active: Boolean) {
    val c = if (active) CyberColors.RedLight else CyberColors.TextMuted
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(c.copy(alpha = 0.14f))
            .border(1.dp, c.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, color = c, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun FilterChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val border = if (selected) CyberColors.Cyan.copy(alpha = 0.5f) else CyberColors.Border
    val bg = if (selected) CyberColors.Cyan.copy(alpha = 0.14f) else CyberColors.BgInner
    val txt = if (selected) CyberColors.Cyan else CyberColors.TextMuted

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(label, color = txt, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, softWrap = false)
    }
}

@Composable
fun cyberInputColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CyberColors.Cyan,
    unfocusedBorderColor = CyberColors.Border,
    focusedTextColor = CyberColors.TextMain,
    unfocusedTextColor = CyberColors.TextMain,
    focusedPlaceholderColor = CyberColors.TextMuted,
    unfocusedPlaceholderColor = CyberColors.TextMuted,
    focusedContainerColor = CyberColors.BgMain,
    unfocusedContainerColor = CyberColors.BgMain,
    cursorColor = CyberColors.Cyan
)

private fun formatLinkRate(rateStr: String): String {
    val n = rateStr.toFloatOrNull() ?: return "-"
    if (n <= 0f) return "-"
    return if (n >= 1000f) String.format(Locale.US, "%.1fM", n / 1000f) else "${n.toInt()}K"
}
