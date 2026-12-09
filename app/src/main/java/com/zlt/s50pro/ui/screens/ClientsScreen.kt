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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
    var manualSubcmd by remember { mutableStateOf("1") } // "1" = 2.4G, "0" = 5G
    var pendingBlock by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val filteredClients = remember(state.clients, bandFilter) {
        state.clients.filter { bandFilter == "ALL" || it.band == bandFilter }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.clientActionMsg.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(CyberColors.Cyan.copy(alpha = 0.1f))
                        .border(1.dp, CyberColors.Cyan.copy(alpha = 0.3f), RoundedCornerShape(9.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CONNECTED CLIENTS (${filteredClients.size})",
                        color = CyberColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL", "2.4G", "5G").forEach { tab ->
                            FilterChipPill(
                                label = tab,
                                selected = bandFilter == tab,
                                onClick = { bandFilter = tab }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (filteredClients.isEmpty()) {
                    Text(
                        text = "No connected clients on ${if (bandFilter == "ALL") "Wi-Fi" else bandFilter}.",
                        color = CyberColors.TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 14.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            CyberCard(borderColor = CyberColors.Red.copy(alpha = 0.35f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BLOCKED LIST (${state.blockedEntries.size})",
                        color = CyberColors.RedLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                    Button(
                        onClick = onSyncBlacklist,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1C2331))
                    ) {
                        Text("↻ Sync", color = CyberColors.TextMain, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RuleBadge("2.4G: ${state.filter24Mode.uppercase(Locale.US)}", state.filter24Mode == "deny")
                    RuleBadge("5G: ${state.filter5Mode.uppercase(Locale.US)}", state.filter5Mode == "deny")
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Manual Block MAC Form
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CyberColors.BgInner)
                        .border(1.dp, CyberColors.Border, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("MANUAL BLOCK MAC", color = CyberColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = manualMac,
                        onValueChange = { manualMac = it },
                        placeholder = { Text("MAC (e.g. 82:C5:6F:97:04:C0)", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = cyberInputColors()
                    )

                    OutlinedTextField(
                        value = manualRemark,
                        onValueChange = { manualRemark = it },
                        placeholder = { Text("Device Name / Remark (optional)", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = cyberInputColors()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChipPill("2.4GHz", manualSubcmd == "1") { manualSubcmd = "1" }
                            FilterChipPill("5GHz", manualSubcmd == "0") { manualSubcmd = "0" }
                        }
                        Button(
                            onClick = {
                                if (manualMac.isNotBlank()) {
                                    pendingBlock = Triple(manualMac.trim(), manualRemark.trim(), manualSubcmd)
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Red.copy(alpha = 0.25f))
                        ) {
                            Text("+ Block MAC", color = CyberColors.RedLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = CyberColors.Border)
                Spacer(modifier = Modifier.height(10.dp))

                if (state.blockedEntries.isEmpty()) {
                    Text(
                        text = "No blocked devices found in 2.4GHz or 5GHz blacklist.",
                        color = CyberColors.TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 10.dp)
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
            .clip(RoundedCornerShape(10.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, Color(0xFF1D2433), RoundedCornerShape(10.dp))
            .padding(11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = client.host,
                    color = CyberColors.TextMain,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                BandBadge(client.band, is5g)
            }

            Button(
                onClick = onBlockClick,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                shape = RoundedCornerShape(7.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Red.copy(alpha = 0.2f))
            ) {
                Text("Block", color = CyberColors.RedLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "IP: ${client.ip} · MAC: ${client.mac}",
            color = CyberColors.TextMuted,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace
        )

        val rssiStr = if (client.rssi.isNotEmpty()) "${client.rssi} dBm" else "-"
        Text(
            text = "SSID: ${client.ssid} · RSSI: $rssiStr · ↑${formatLinkRate(client.txRate)} ↓${formatLinkRate(client.rxRate)}",
            color = CyberColors.TextMuted,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun BlockedRowItem(entry: BlockedEntry, onUnblock: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, Color(0xFF1D2433), RoundedCornerShape(10.dp))
            .padding(11.dp),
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
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
            shape = RoundedCornerShape(7.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Green.copy(alpha = 0.2f))
        ) {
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
        Text(text, color = c, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(text, color = c, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun FilterChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val border = if (selected) CyberColors.Cyan.copy(alpha = 0.5f) else CyberColors.Border
    val bg = if (selected) CyberColors.Cyan.copy(alpha = 0.15f) else CyberColors.BgInner
    val txt = if (selected) CyberColors.Cyan else CyberColors.TextMuted

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(7.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(label, color = txt, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
