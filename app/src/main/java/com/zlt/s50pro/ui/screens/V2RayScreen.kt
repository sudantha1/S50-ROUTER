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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.zlt.s50pro.data.V2RayProfile
import com.zlt.s50pro.data.V2RayUiState
import com.zlt.s50pro.ui.components.CyberCard
import com.zlt.s50pro.ui.components.SparklineChart
import com.zlt.s50pro.ui.components.StatusPill
import com.zlt.s50pro.ui.theme.CyberColors
import java.net.URLDecoder
import java.util.Locale

@Composable
fun V2RayScreen(
    state: V2RayUiState,
    onServiceAction: (action: String, label: String) -> Unit,
    onPing: () -> Unit,
    onCheckIp: () -> Unit,
    onToggleUdp: (Boolean) -> Unit,
    onToggleAutoStart: (Boolean) -> Unit,
    onReloadProfiles: () -> Unit,
    onActivateProfile: (V2RayProfile) -> Unit,
    onDeleteProfile: (V2RayProfile) -> Unit,
    onImportLink: (name: String, link: String, onSuccess: () -> Unit) -> Unit
) {
    var linkInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<V2RayProfile?>(null) }

    val xrayUp = state.xray == "running"
    val tunUp = state.tun2socks == "running"
    val tun0Up = state.tun0 == "up"
    val watchUp = state.watchdog == "running"

    val (tunLabel, tunColor) = when {
        !xrayUp -> "Stopped" to CyberColors.RedLight
        tunUp -> "Active" to CyberColors.GreenLight
        !state.udpEnabled -> "TCP Only" to CyberColors.AmberLight
        else -> "Stopped" to CyberColors.RedLight
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Status Strip
        item {
            CyberCard(contentPadding = 12.dp, borderColor = CyberColors.Purple.copy(alpha = 0.35f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dot = when (state.statusPillType) {
                        "live" -> CyberColors.Green
                        "err" -> CyberColors.Red
                        else -> CyberColors.Amber
                    }
                    StatusPill(
                        text = state.statusPillText,
                        dotColor = dot,
                        textColor = if (state.statusPillType == "live") CyberColors.GreenLight
                        else if (state.statusPillType == "err") CyberColors.RedLight
                        else CyberColors.AmberLight,
                        bgColor = dot.copy(alpha = 0.14f),
                        borderColor = dot.copy(alpha = 0.4f)
                    )

                    Text(
                        text = state.busyLabel,
                        color = CyberColors.Cyan,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Row 1: 2x2 V2Ray KPIs
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Xray Core
                    CyberCard(modifier = Modifier.weight(1f), contentPadding = 12.dp) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("XRAY CORE", color = CyberColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(
                                if (watchUp) "WD: ON" else "WD: OFF",
                                color = if (watchUp) CyberColors.GreenLight else CyberColors.RedLight,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            if (xrayUp) "Running" else "Stopped",
                            color = if (xrayUp) CyberColors.GreenLight else CyberColors.RedLight,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text("Runtime: ${state.runtime}", color = CyberColors.TextMuted, fontSize = 11.sp)
                    }

                    // Tunnel Interface
                    CyberCard(modifier = Modifier.weight(1f), contentPadding = 12.dp) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("TUNNEL", color = CyberColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "tun0: ${state.tun0.uppercase(Locale.US)}",
                                color = if (tun0Up) CyberColors.GreenLight else if (!state.udpEnabled && xrayUp) CyberColors.AmberLight else CyberColors.RedLight,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(tunLabel, color = tunColor, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${state.protocol} · ${state.network}", color = CyberColors.TextMuted, fontSize = 11.sp)
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Public IP
                    CyberCard(modifier = Modifier.weight(1f), contentPadding = 12.dp) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("PUBLIC IP", color = CyberColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            TextButton(
                                onClick = onCheckIp,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.height(22.dp)
                            ) {
                                Text("↻ Check", color = CyberColors.Cyan, fontSize = 10.5.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            state.publicIp,
                            color = CyberColors.Cyan,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Exit: ${state.countryText}",
                            color = CyberColors.TextMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Latency / Ping
                    CyberCard(modifier = Modifier.weight(1f), contentPadding = 0.dp) {
                        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("LATENCY", color = CyberColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                TextButton(
                                    onClick = onPing,
                                    enabled = !state.isBusy,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier.height(22.dp)
                                ) {
                                    Text("⚡ Ping", color = CyberColors.PurpleLight, fontSize = 10.5.sp)
                                }
                            }
                            val pColor = when {
                                state.pingMs == null -> CyberColors.PurpleLight
                                state.pingMs <= 150 -> CyberColors.GreenLight
                                state.pingMs <= 450 -> CyberColors.AmberLight
                                else -> CyberColors.RedLight
                            }
                            Text(state.pingText, color = pColor, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                            val avg = if (state.pingHistory.isNotEmpty()) {
                                "Avg ${state.pingHistory.average().toInt()}ms"
                            } else "Tap Ping"
                            Text(avg, color = CyberColors.TextMuted, fontSize = 10.5.sp)
                        }
                        SparklineChart(
                            data = state.pingHistory.map { it.toFloat() },
                            minVal = 0f,
                            maxVal = (maxOf(300, state.pingHistory.maxOrNull() ?: 300) * 1.15f),
                            lineColor = CyberColors.Purple,
                            maxPoints = 20,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                        )
                    }
                }
            }
        }

        // Service Controls + Activity Log
        item {
            CyberCard {
                Text(
                    "SERVICE CONTROL (PORT 90)",
                    color = CyberColors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ControlActionButton("▶ Start", CyberColors.Green, !state.isBusy, Modifier.weight(1f)) {
                        onServiceAction("start", "Starting")
                    }
                    ControlActionButton("■ Stop", CyberColors.Red, !state.isBusy, Modifier.weight(1f)) {
                        onServiceAction("stop", "Stopping")
                    }
                    ControlActionButton("↻ Restart", CyberColors.Amber, !state.isBusy, Modifier.weight(1f)) {
                        onServiceAction("restart", "Restarting")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0A0E14))
                        .border(1.dp, CyberColors.Border, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    state.logs.takeLast(6).forEach { log ->
                        val msgColor = when (log.type) {
                            "ok" -> CyberColors.GreenLight
                            "err" -> CyberColors.RedLight
                            else -> CyberColors.Cyan
                        }
                        Text(
                            text = "[${log.time}] ${log.message}",
                            color = msgColor,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Active Configuration & Toggles (UDP Routes & Auto Start)
        item {
            CyberCard {
                Text(
                    "ACTIVE CONFIGURATION & TOGGLES",
                    color = CyberColors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KvRow("Server Host", state.server, CyberColors.Cyan)
                    KvRow("Protocol / Network", "${state.protocol} / ${state.network}", CyberColors.TextMain)
                    KvRow("Services", "${state.xray} / ${state.tun2socks} / ${state.tun0}", CyberColors.TextMain)

                    // UDP Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberColors.BgInner)
                            .border(1.dp, Color(0xFF1D2433), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("UDP Routes", color = CyberColors.TextMuted, fontSize = 12.sp)
                            Text(
                                if (state.udpEnabled) "Enabled" else "Disabled (TCP+DNS)",
                                color = if (state.udpEnabled) CyberColors.GreenLight else CyberColors.AmberLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Switch(
                            checked = state.udpEnabled,
                            enabled = !state.isBusy,
                            onCheckedChange = onToggleUdp,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = CyberColors.Green,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFF2B3548)
                            )
                        )
                    }

                    // Auto Start Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberColors.BgInner)
                            .border(1.dp, Color(0xFF1D2433), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Auto Start on Boot", color = CyberColors.TextMuted, fontSize = 12.sp)
                            Text(
                                if (state.autoStartEnabled) "Enabled" else "Disabled",
                                color = if (state.autoStartEnabled) CyberColors.GreenLight else CyberColors.TextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Switch(
                            checked = state.autoStartEnabled,
                            enabled = !state.isBusy,
                            onCheckedChange = onToggleAutoStart,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = CyberColors.Green,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFF2B3548)
                            )
                        )
                    }
                }
            }
        }

        // Import New Server Link Card
        item {
            CyberCard {
                Text(
                    "IMPORT NEW SERVER (VLESS / VMESS / TROJAN)",
                    color = CyberColors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = linkInput,
                    onValueChange = { raw ->
                        linkInput = raw
                        if (nameInput.isBlank() && raw.contains("#")) {
                            val frag = raw.substringAfter("#").trim()
                            if (frag.isNotEmpty()) {
                                nameInput = runCatching { URLDecoder.decode(frag, "UTF-8") }.getOrDefault(frag)
                            }
                        }
                    },
                    placeholder = { Text("Paste vless://, vmess://, or trojan:// link...", fontSize = 12.sp) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    colors = cyberInputColors()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        placeholder = { Text("Profile Name", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = cyberInputColors()
                    )

                    Button(
                        onClick = {
                            onImportLink(nameInput, linkInput) {
                                linkInput = ""
                                nameInput = ""
                            }
                        },
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberColors.PurpleDark)
                    ) {
                        Text("✓ Import", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Saved Profiles List Card
        item {
            CyberCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "SAVED PROFILES (${state.profiles.size})",
                        color = CyberColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                    Button(
                        onClick = onReloadProfiles,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1C2331))
                    ) {
                        Text("↻ Reload", color = CyberColors.TextMain, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (state.profiles.isEmpty()) {
                    Text("No saved profiles found.", color = CyberColors.TextMuted, fontSize = 12.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.profiles.forEach { p ->
                            ProfileRowItem(
                                profile = p,
                                enabled = !state.isBusy,
                                onActivate = { onActivateProfile(p) },
                                onDelete = { pendingDelete = p }
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { profile ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = CyberColors.BgCard,
            title = { Text("Delete Profile?", color = CyberColors.RedLight, fontWeight = FontWeight.Bold) },
            text = { Text("Delete saved profile \"${profile.name}\"?", color = CyberColors.TextMain) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProfile(profile)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Red)
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = CyberColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun ControlActionButton(
    text: String,
    accent: Color,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 6.dp),
        shape = RoundedCornerShape(9.dp),
        colors = ButtonDefaults.buttonColors(containerColor = accent.copy(alpha = 0.2f))
    ) {
        Text(text, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun KvRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, Color(0xFF1D2433), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = CyberColors.TextMuted, fontSize = 12.sp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            value,
            color = valueColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProfileRowItem(
    profile: V2RayProfile,
    enabled: Boolean,
    onActivate: () -> Unit,
    onDelete: () -> Unit
) {
    val border = if (profile.current) CyberColors.Green.copy(alpha = 0.55f) else CyberColors.Border
    val bg = if (profile.current) CyberColors.Green.copy(alpha = 0.06f) else CyberColors.BgInner

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .padding(11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        profile.name,
                        color = CyberColors.TextMain,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (profile.current) {
                        MiniTag("ACTIVE", CyberColors.GreenLight)
                    }
                }
                Text(
                    profile.server,
                    color = CyberColors.TextMuted,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (profile.current) {
                    Button(
                        onClick = {},
                        enabled = false,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(7.dp),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = CyberColors.Green.copy(alpha = 0.16f),
                            disabledContentColor = CyberColors.GreenLight
                        )
                    ) {
                        Text("✓ Active", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = onActivate,
                        enabled = enabled,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(7.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberColors.PurpleDark)
                    ) {
                        Text("⚡ Activate", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onDelete,
                        enabled = enabled,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(7.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Red.copy(alpha = 0.2f))
                    ) {
                        Text("🗑", color = CyberColors.RedLight, fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MiniTag(profile.protocol.uppercase(Locale.US), CyberColors.PurpleLight)
            MiniTag(profile.network.uppercase(Locale.US), CyberColors.Cyan)
            MiniTag(profile.security.uppercase(Locale.US), CyberColors.GreenLight)
        }
    }
}

@Composable
private fun MiniTag(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, color = color, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
    }
}
