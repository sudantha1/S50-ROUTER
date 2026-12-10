package com.zlt.s50pro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zlt.s50pro.data.AppTab
import com.zlt.s50pro.ui.components.FilterChipPill
import com.zlt.s50pro.ui.components.StatusPill
import com.zlt.s50pro.ui.components.cyberInputColors
import com.zlt.s50pro.ui.screens.DashboardScreen
import com.zlt.s50pro.ui.screens.DeviceWanScreen
import com.zlt.s50pro.ui.screens.NetworkHubScreen
import com.zlt.s50pro.ui.screens.SmsScreen
import com.zlt.s50pro.ui.screens.V2RayScreen
import com.zlt.s50pro.ui.theme.CyberColors
import com.zlt.s50pro.ui.theme.ZltS50ProTheme
import com.zlt.s50pro.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZltS50ProTheme {
                ZltS50ProApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZltS50ProApp(vm: MainViewModel = viewModel()) {
    val selectedTab by vm.selectedTab.collectAsState()
    val routerState by vm.routerState.collectAsState()
    val configState by vm.configState.collectAsState()
    val v2rayState by vm.v2rayState.collectAsState()

    var showRebootDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = CyberColors.BgMain,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = CyberColors.BgCard,
                        titleContentColor = CyberColors.TextMain
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "ZLT S50 PRO",
                                color = if (selectedTab == AppTab.V2RAY) CyberColors.PurpleLight else CyberColors.CyanLight,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            )
                            val live = routerState.isConnected
                            StatusPill(
                                text = routerState.statusText,
                                dotColor = if (live) CyberColors.Green else if (routerState.isError) CyberColors.Red else CyberColors.Amber,
                                textColor = if (live) CyberColors.GreenLight else if (routerState.isError) CyberColors.RedLight else CyberColors.TextMuted,
                                bgColor = (if (live) CyberColors.Green else if (routerState.isError) CyberColors.Red else CyberColors.BorderHover).copy(alpha = 0.14f),
                                borderColor = (if (live) CyberColors.Green else if (routerState.isError) CyberColors.Red else CyberColors.Border).copy(alpha = 0.4f)
                            )
                        }
                    },
                    actions = {
                        TopIconBtn(Icons.Rounded.Refresh, "Refresh", CyberColors.TextSecondary) {
                            vm.manualRefreshCurrentTab()
                        }
                        TopIconBtn(Icons.Rounded.Settings, "Login & Poll Settings", CyberColors.TextSecondary) {
                            vm.openLoginDialog()
                        }
                        TopIconBtn(Icons.Rounded.PowerSettingsNew, "Reboot Router", CyberColors.RedLight) {
                            showRebootDialog = true
                        }
                    }
                )
                HorizontalDivider(color = CyberColors.BorderSubtle)
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = CyberColors.BorderSubtle)
                NavigationBar(
                    containerColor = CyberColors.BgCard,
                    tonalElevation = 0.dp
                ) {
                    AppTab.entries.forEach { tab ->
                        val icon = when (tab) {
                            AppTab.HOME -> Icons.Rounded.Dashboard
                            AppTab.NETWORK -> Icons.Rounded.Hub
                            AppTab.DEVICE -> Icons.Rounded.DeveloperBoard
                            AppTab.SMS -> Icons.Rounded.Sms
                            AppTab.V2RAY -> Icons.Rounded.VpnKey
                        }
                        val accent = if (tab == AppTab.V2RAY) CyberColors.PurpleLight else CyberColors.CyanLight
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { vm.selectTab(tab) },
                            icon = {
                                if (tab == AppTab.SMS && routerState.smsUnread > 0) {
                                    BadgedBox(badge = {
                                        Badge(containerColor = CyberColors.CyanLight, contentColor = Color(0xFF06131A)) {
                                            Text("${routerState.smsUnread}")
                                        }
                                    }) {
                                        Icon(icon, contentDescription = tab.label, modifier = Modifier.size(21.dp))
                                    }
                                } else {
                                    Icon(icon, contentDescription = tab.label, modifier = Modifier.size(21.dp))
                                }
                            },
                            label = { Text(tab.label, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = accent,
                                selectedTextColor = accent,
                                indicatorColor = accent.copy(alpha = 0.14f),
                                unselectedIconColor = CyberColors.TextMuted,
                                unselectedTextColor = CyberColors.TextMuted
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CyberColors.BgMain)
                .padding(innerPadding)
        ) {
            Crossfade(
                targetState = selectedTab,
                animationSpec = tween(durationMillis = 150),
                label = "tabCrossfade"
            ) { tab ->
                when (tab) {
                    AppTab.HOME -> DashboardScreen(
                        state = routerState,
                        configState = configState,
                        bandHexMask = vm.currentBandHexMask(),
                        onToggleBand4g = vm::toggleBand4gSwitch,
                        onToggleBand = vm::toggleBandSelection,
                        onSaveBandLock = vm::saveBandLock,
                        onOpenClients = { vm.selectTab(AppTab.NETWORK) },
                        onOpenSms = { vm.selectTab(AppTab.SMS) },
                        onOpenDeviceSpecs = { vm.selectTab(AppTab.DEVICE) }
                    )

                    AppTab.NETWORK -> NetworkHubScreen(
                        routerState = routerState,
                        configState = configState,
                        onReloadConfigs = vm::loadAllNetworkConfigs,
                        onBlockDevice = vm::blockDevice,
                        onUnblockDevice = vm::unblockDevice,
                        onSyncBlacklist = vm::syncBlacklist,
                        onSelectWifiSub = vm::selectWifiSub,
                        onSaveWifiBasic = vm::saveWifiBasic,
                        onSaveWifiAdvance = vm::saveWifiAdvance,
                        onSaveApnMain = vm::saveApnMain,
                        onSetDefaultApn = vm::setDefaultApn,
                        onAddCustomApn = vm::addCustomApn,
                        onDeleteCustomApn = vm::deleteCustomApn,
                        onResetApn = vm::resetApnProfiles,
                        onSaveDhcpDns = vm::saveDhcpDns
                    )

                    AppTab.DEVICE -> DeviceWanScreen(state = routerState)

                    AppTab.SMS -> SmsScreen(
                        state = routerState,
                        onFetchBox = vm::fetchSmsBox,
                        onMarkRead = vm::markSmsRead,
                        onDeleteSms = vm::deleteSms,
                        onSendSms = vm::sendSms
                    )

                    AppTab.V2RAY -> V2RayScreen(
                        state = v2rayState,
                        onServiceAction = vm::runV2RayServiceAction,
                        onPing = vm::runV2RayPing,
                        onCheckIp = vm::fetchV2RayIp,
                        onToggleUdp = vm::toggleV2RayUdp,
                        onToggleAutoStart = vm::toggleV2RayAutoStart,
                        onReloadProfiles = vm::fetchV2RayProfiles,
                        onActivateProfile = vm::activateV2RayProfile,
                        onDeleteProfile = vm::deleteV2RayProfile,
                        onImportLink = vm::importV2RayLink
                    )
                }
            }
        }
    }

    // Login & Poll Settings Dialog
    if (routerState.needsLogin) {
        var user by remember { mutableStateOf(vm.getSavedUsername()) }
        var pass by remember { mutableStateOf(vm.getSavedPassword()) }

        AlertDialog(
            onDismissRequest = { vm.dismissLoginDialog() },
            containerColor = CyberColors.BgCard,
            title = { Text("Router Login & Settings", color = CyberColors.CyanLight, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = user,
                        onValueChange = { user = it },
                        label = { Text("Username", fontSize = 12.sp) },
                        placeholder = { Text("user", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = cyberInputColors()
                    )
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        label = { Text("Password", fontSize = 12.sp) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = cyberInputColors()
                    )

                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Refresh Poll Interval", color = CyberColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1000L to "1s", 2000L to "2s", 3000L to "3s", 5000L to "5s").forEach { (ms, lbl) ->
                            FilterChipPill(lbl, routerState.pollMs == ms) {
                                vm.setPollInterval(ms)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { vm.saveCredentialsAndLogin(user, pass) },
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.CyanDark)
                ) { Text("Save & Connect", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissLoginDialog() }) {
                    Text("Cancel", color = CyberColors.TextMuted)
                }
            }
        )
    }

    // Reboot Confirmation Dialog
    if (showRebootDialog) {
        AlertDialog(
            onDismissRequest = { showRebootDialog = false },
            containerColor = CyberColors.BgCard,
            title = { Text("Reboot ZLT S50?", color = CyberColors.RedLight, fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to reboot the router? Connection will drop for ~60–90 seconds.", color = CyberColors.TextMain) },
            confirmButton = {
                Button(
                    onClick = {
                        vm.rebootRouter()
                        showRebootDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Red)
                ) { Text("Reboot", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showRebootDialog = false }) {
                    Text("Cancel", color = CyberColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun TopIconBtn(
    icon: ImageVector,
    desc: String,
    tint: Color,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CyberColors.BgInner)
                .border(1.dp, CyberColors.BorderSubtle, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(18.dp))
        }
    }
}
