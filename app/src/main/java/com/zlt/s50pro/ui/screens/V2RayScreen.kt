package com.zlt.s50pro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zlt.s50pro.data.V2RayProfile
import com.zlt.s50pro.data.V2RayUiState
import com.zlt.s50pro.ui.components.CyberCard
import com.zlt.s50pro.ui.components.KeyValueRow
import com.zlt.s50pro.ui.components.SectionHeader
import com.zlt.s50pro.ui.components.SettingSwitchRow
import com.zlt.s50pro.ui.components.SparklineChart
import com.zlt.s50pro.ui.components.StatusPill
import com.zlt.s50pro.ui.components.cyberInputColors
import com.zlt.s50pro.ui.theme.CyberColors
import java.net.URLDecoder
import java.util.Locale

@Composable
fun V2RayScreen(
    state: V2RayUiState,
    contentPadding: PaddingValues = PaddingValues(14.dp),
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
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Status Banner
        item(key = "v2_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF1D1536), Color(0xFF121927))
                        )
                    )
                    .border(1.dp, CyberColors.Purple.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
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
                        textColor = when (state.statusPillType) {
                            "live" -> CyberColors.GreenLight
                            "err" -> CyberColors.RedLight
                            else -> CyberColors.AmberLight
                        },
                        bgColor = dot.copy(alpha = 0.14f),
                        borderColor = dot.copy(alpha = 0.4f)
                    )
                    Text(
                        text = state.busyLabel,
                        color = CyberColors.CyanLight,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        softWrap = false
                    )
                }
            }
        }

        // Row 1: Symmetrical 2x2 KPIs
        item(key = "v2_kpis") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CyberCard(modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = 14.dp) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("XRAY CORE", color = CyberColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(
                                if (watchUp) "WD: ON" else "WD: OFF",
                                color = if (watchUp) CyberColors.GreenLight else CyberColors.RedLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(7.dp))
                        Text(
                            if (xrayUp) "Running" else "Stopped",
                            color = if (xrayUp) CyberColors.GreenLight else CyberColors.RedLight,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text("Runtime: ${state.runtime}", color = CyberColors.TextMuted, fontSize = 12.sp)
                    }

                    CyberCard(modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = 14.dp) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("TUNNEL", color = CyberColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "tun0: ${state.tun0.uppercase(Locale.US)}",
                                color = if (tun0Up) CyberColors.GreenLight else if (!state.udpEnabled && xrayUp) CyberColors.AmberLight else CyberColors.RedLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(7.dp))
                        Text(tunLabel, color = tunColor, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text("${state.protocol} · ${state.network}", color = CyberColors.TextMuted, fontSize = 12.sp)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CyberCard(modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = 14.dp) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("PUBLIC IP", color = CyberColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            SmallActionChip("Check", Icons.Rounded.Public, CyberColors.CyanLight, true, onCheckIp)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            state.publicIp,
                            color = CyberColors.CyanLight,
                            fontSize = 17.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Exit: ${state.countryText}",
                            color = CyberColors.TextMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    CyberCard(modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = 0.dp) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(start = 14.dp, end = 14.dp, top = 14.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("LATENCY", color = CyberColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                SmallActionChip("Ping", Icons.Rounded.Bolt, CyberColors.PurpleLight, !state.isBusy, onPing)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            val pColor = when {
                                state.pingMs == null -> CyberColors.PurpleLight
                                state.pingMs <= 150 -> CyberColors.GreenLight
                                state.pingMs <= 450 -> CyberColors.AmberLight
                                else -> CyberColors.RedLight
                            }
                            Text(state.pingText, color = pColor, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                            val avg = if (state.pingHistory.isNotEmpty()) {
                                "Avg ${state.pingHistory.average().toInt()} ms"
                            } else "Tap Ping to test"
                            Text(avg, color = CyberColors.TextMuted, fontSize = 11.5.sp)
                        }
                        SparklineChart(
                            data = state.pingHistory.map { it.toFloat() },
                            minVal = 0f,
                            maxVal = (maxOf(300, state.pingHistory.maxOrNull() ?: 300) * 1.15f),
                            lineColor = CyberColors.Purple,
                            maxPoints = 20,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                        )
                    }
                }
            }
        }

        // Service Controls + Activity Log
        item(key = "v2_controls") {
            CyberCard {
                SectionHeader("SERVICE CONTROL", Icons.Rounded.Terminal, CyberColors.PurpleLight)
                Spacer(modifier = Modifier.height(12.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ControlActionButton("Start", Icons.Rounded.PlayArrow, CyberColors.Green, !state.isBusy, Modifier.weight(1f)) {
                        onServiceAction("start", "Starting")
                    }
                    ControlActionButton("Stop", Icons.Rounded.Stop, CyberColors.Red, !state.isBusy, Modifier.weight(1f)) {
                        onServiceAction("stop", "Stopping")
                    }
                    ControlActionButton("Restart", Icons.Rounded.RestartAlt, CyberColors.Amber, !state.isBusy, Modifier.weight(1f)) {
                        onServiceAction("restart", "Restarting")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFF070B12))
                        .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(11.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    state.logs.takeLast(5).forEach { log ->
                        val msgColor = when (log.type) {
                            "ok" -> CyberColors.GreenLight
                            "err" -> CyberColors.RedLight
                            else -> CyberColors.CyanLight
                        }
                        Text(
                            text = "[${log.time}] ${log.message}",
                            color = msgColor,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Active Configuration & Toggles
        item(key = "v2_config") {
            CyberCard {
                SectionHeader("CONFIGURATION & TOGGLES", Icons.Rounded.Tune, CyberColors.CyanLight)
                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KeyValueRow("Server Host", state.server, CyberColors.CyanLight)
                    KeyValueRow("Protocol / Network", "${state.protocol} / ${state.network}")
                    KeyValueRow("Services", "${state.xray} / ${state.tun2socks} / ${state.tun0}", CyberColors.TextSecondary)

                    SettingSwitchRow(
                        title = "UDP Routes",
                        subtitle = if (state.udpEnabled) "Enabled" else "Disabled (TCP + DNS)",
                        subtitleColor = if (state.udpEnabled) CyberColors.GreenLight else CyberColors.AmberLight,
                        checked = state.udpEnabled,
                        enabled = !state.isBusy,
                        accent = CyberColors.Green,
                        onCheckedChange = onToggleUdp
                    )

                    SettingSwitchRow(
                        title = "Auto Start on Boot",
                        subtitle = if (state.autoStartEnabled) "Enabled" else "Disabled",
                        subtitleColor = if (state.autoStartEnabled) CyberColors.GreenLight else CyberColors.TextMuted,
                        checked = state.autoStartEnabled,
                        enabled = !state.isBusy,
                        accent = CyberColors.Green,
                        onCheckedChange = onToggleAutoStart
                    )
                }
            }
        }

        // Import New Server Link
        item(key = "v2_import") {
            CyberCard {
                SectionHeader("IMPORT SERVER LINK", Icons.Rounded.Download, CyberColors.PurpleLight)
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
                    placeholder = { Text("Paste vless://, vmess://, or trojan:// link...", fontSize = 13.sp) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = cyberInputColors()
                )

                Spacer(modifier = Modifier.height(9.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        placeholder = { Text("Profile Name", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(11.dp),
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
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberColors.PurpleDark)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Import", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Saved Profiles
        item(key = "v2_profiles") {
            CyberCard {
                SectionHeader(
                    title = "SAVED PROFILES (${state.profiles.size})",
                    icon = Icons.Rounded.Dns,
                    iconTint = CyberColors.CyanLight,
                    trailing = {
                        Button(
                            onClick = onReloadProfiles,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberColors.BgCardElevated)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CyberColors.TextMain, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Reload", color = CyberColors.TextMain, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (state.profiles.isEmpty()) {
                    Text("No saved profiles found.", color = CyberColors.TextMuted, fontSize = 13.5.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            title = { Text("Delete Profile?", color = CyberColors.RedLight, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = { Text("Delete saved profile \"${profile.name}\"?", color = CyberColors.TextMain, fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProfile(profile)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Red)
                ) { Text("Delete", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel", color = CyberColors.TextMuted, fontSize = 14.sp) }
            }
        )
    }
}

@Composable
private fun SmallActionChip(
    label: String,
    icon: ImageVector,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Text(label, color = color, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, softWrap = false)
    }
}

@Composable
private fun ControlActionButton(
    text: String,
    icon: ImageVector,
    accent: Color,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp),
        shape = RoundedCornerShape(11.dp),
        colors = ButtonDefaults.buttonColors(containerColor = accent.copy(alpha = 0.16f))
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(text, color = accent, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, softWrap = false)
    }
}

@Composable
private fun ProfileRowItem(
    profile: V2RayProfile,
    enabled: Boolean,
    onActivate: () -> Unit,
    onDelete: () -> Unit
) {
    val border = if (profile.current) CyberColors.Green.copy(alpha = 0.55f) else CyberColors.BorderSubtle
    val bg = if (profile.current) CyberColors.Green.copy(alpha = 0.06f) else CyberColors.BgInner

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(13.dp))
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Row: Full-width Profile Name, ACTIVE pill & Server Host
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (profile.current) CyberColors.Green.copy(alpha = 0.16f) else CyberColors.BgCardElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.VpnKey,
                    contentDescription = null,
                    tint = if (profile.current) CyberColors.GreenLight else CyberColors.PurpleLight,
                    modifier = Modifier.size(21.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = profile.name,
                        color = CyberColors.TextMain,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (profile.current) {
                        MiniTag("ACTIVE", CyberColors.GreenLight)
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = profile.server,
                    color = CyberColors.TextMuted,
                    fontSize = 12.5.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        HorizontalDivider(color = CyberColors.BorderSubtle)

        // Bottom Row: Protocol Tags on Left, Action Buttons on Right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                MiniTag(profile.protocol.uppercase(Locale.US), CyberColors.PurpleLight)
                MiniTag(profile.network.uppercase(Locale.US), CyberColors.CyanLight)
                MiniTag(profile.security.uppercase(Locale.US), CyberColors.GreenLight)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (profile.current) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(CyberColors.Green.copy(alpha = 0.15f))
                            .border(1.dp, CyberColors.Green.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = CyberColors.GreenLight, modifier = Modifier.size(16.dp))
                            Text("Active", color = CyberColors.GreenLight, fontSize = 12.sp, fontWeight = FontWeight.Bold, softWrap = false)
                        }
                    }
                } else {
                    Button(
                        onClick = onActivate,
                        enabled = enabled,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberColors.PurpleDark)
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Activate", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, softWrap = false)
                    }
                    Button(
                        onClick = onDelete,
                        enabled = enabled,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Red.copy(alpha = 0.18f))
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = CyberColors.RedLight, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniTag(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}
