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
import androidx.compose.material3.Icon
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
import com.zlt.s50pro.ui.components.SectionHeader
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
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Status Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF1A1430), Color(0xFF111827))
                        )
                    )
                    .border(1.dp, CyberColors.Purple.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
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

        // Row 1: Symmetrical 2x2 V2Ray KPIs (Equal card heights!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CyberCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentPadding = 13.dp
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("XRAY CORE", color = CyberColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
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
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Runtime: ${state.runtime}", color = CyberColors.TextMuted, fontSize = 11.sp)
                    }

                    CyberCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentPadding = 13.dp
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("TUNNEL", color = CyberColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                            Text(
                                "tun0: ${state.tun0.uppercase(Locale.US)}",
                                color = if (tun0Up) CyberColors.GreenLight else if (!state.udpEnabled && xrayUp) CyberColors.AmberLight else CyberColors.RedLight,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(tunLabel, color = tunColor, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("${state.protocol} · ${state.network}", color = CyberColors.TextMuted, fontSize = 11.sp)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Public IP Card
                    CyberCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentPadding = 13.dp
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("PUBLIC IP", color = CyberColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                            SmallActionChip("Check", Icons.Rounded.Public, CyberColors.Cyan, true, onCheckIp)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            state.publicIp,
                            color = CyberColors.Cyan,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            "Exit: ${state.countryText}",
                            color = CyberColors.TextMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Latency Card
                    CyberCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentPadding = 0.dp
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(start = 13.dp, end = 13.dp, top = 13.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("LATENCY", color = CyberColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                                SmallActionChip("Ping", Icons.Rounded.Bolt, CyberColors.PurpleLight, !state.isBusy, onPing)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            val pColor = when {
                                state.pingMs == null -> CyberColors.PurpleLight
                                state.pingMs <= 150 -> CyberColors.GreenLight
                                state.pingMs <= 450 -> CyberColors.AmberLight
                                else -> CyberColors.RedLight
                            }
                            Text(state.pingText, color = pColor, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                            val avg = if (state.pingHistory.isNotEmpty()) {
                                "Avg ${state.pingHistory.average().toInt()} ms"
                            } else "Tap Ping to test"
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
                                .height(26.dp)
                        )
                    }
                }
            }
        }

        // Service Controls + Activity Log
        item {
            CyberCard {
                SectionHeader(
                    title = "SERVICE CONTROL",
                    icon = Icons.Rounded.Terminal,
                    iconTint = CyberColors.PurpleLight
                )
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
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF070B12))
                        .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(10.dp))
                        .padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    state.logs.takeLast(5).forEach { log ->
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

        // Active Configuration & Toggles
        item {
            CyberCard {
                SectionHeader(
                    title = "CONFIGURATION & TOGGLES",
                    icon = Icons.Rounded.Tune,
                    iconTint = CyberColors.Cyan
                )
                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KvRow("Server Host", state.server, CyberColors.Cyan)
                    KvRow("Protocol / Network", "${state.protocol} / ${state.network}", CyberColors.TextMain)
                    KvRow("Services", "${state.xray} / ${state.tun2socks} / ${state.tun0}", CyberColors.TextSecondary)

                    ToggleRow(
                        title = "UDP Routes",
                        subtitle = if (state.udpEnabled) "Enabled" else "Disabled (TCP + DNS)",
                        subtitleColor = if (state.udpEnabled) CyberColors.GreenLight else CyberColors.AmberLight,
                        checked = state.udpEnabled,
                        enabled = !state.isBusy,
                        onCheckedChange = onToggleUdp
                    )

                    ToggleRow(
                        title = "Auto Start on Boot",
                        subtitle = if (state.autoStartEnabled) "Enabled" else "Disabled",
                        subtitleColor = if (state.autoStartEnabled) CyberColors.GreenLight else CyberColors.TextMuted,
                        checked = state.autoStartEnabled,
                        enabled = !state.isBusy,
                        onCheckedChange = onToggleAutoStart
                    )
                }
            }
        }

        // Import New Server Link Card
        item {
            CyberCard {
                SectionHeader(
                    title = "IMPORT SERVER LINK",
                    icon = Icons.Rounded.Download,
                    iconTint = CyberColors.PurpleLight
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
                    shape = RoundedCornerShape(10.dp),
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
                        shape = RoundedCornerShape(10.dp),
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
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberColors.PurpleDark)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Import", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Saved Profiles Card
        item {
            CyberCard {
                SectionHeader(
                    title = "SAVED PROFILES (${state.profiles.size})",
                    icon = Icons.Rounded.Dns,
                    iconTint = CyberColors.Cyan,
                    trailing = {
                        Button(
                            onClick = onReloadProfiles,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberColors.BgCardElevated)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CyberColors.TextMain, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reload", color = CyberColors.TextMain, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (state.profiles.isEmpty()) {
                    Text("No saved profiles found.", color = CyberColors.TextMuted, fontSize = 12.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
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
private fun SmallActionChip(
    label: String,
    icon: ImageVector,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(7.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
        Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold, softWrap = false)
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
        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 6.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = accent.copy(alpha = 0.16f))
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, softWrap = false)
    }
}

@Composable
private fun KvRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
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
private fun ToggleRow(
    title: String,
    subtitle: String,
    subtitleColor: Color,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CyberColors.BgInner)
            .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(title, color = CyberColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = subtitleColor, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = CyberColors.Green,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFF263248)
            )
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
    val border = if (profile.current) CyberColors.Green.copy(alpha = 0.55f) else CyberColors.BorderSubtle
    val bg = if (profile.current) CyberColors.Green.copy(alpha = 0.06f) else CyberColors.BgInner

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .padding(12.dp)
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
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (profile.current) CyberColors.Green.copy(alpha = 0.16f) else CyberColors.BgCardElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VpnKey,
                        contentDescription = null,
                        tint = if (profile.current) CyberColors.GreenLight else CyberColors.PurpleLight,
                        modifier = Modifier.size(16.dp)
                    )
                }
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
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (profile.current) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberColors.Green.copy(alpha = 0.15f))
                            .border(1.dp, CyberColors.Green.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = CyberColors.GreenLight, modifier = Modifier.size(14.dp))
                            Text("Active", color = CyberColors.GreenLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Button(
                        onClick = onActivate,
                        enabled = enabled,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberColors.PurpleDark)
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Activate", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onDelete,
                        enabled = enabled,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Red.copy(alpha = 0.18f))
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = CyberColors.RedLight, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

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
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, color = color, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
    }
}
