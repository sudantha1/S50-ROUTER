package com.zlt.s50pro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.zlt.s50pro.data.AppTab
import com.zlt.s50pro.ui.components.FilterChipPill
import com.zlt.s50pro.ui.components.FloatingGlassMenuOverlay
import com.zlt.s50pro.ui.components.GlobalSearchOverlay
import com.zlt.s50pro.ui.components.PulseDot
import com.zlt.s50pro.ui.components.TelegramFloatingBottomBar
import com.zlt.s50pro.ui.components.cyberInputColors
import com.zlt.s50pro.ui.screens.DashboardScreen
import com.zlt.s50pro.ui.screens.DeviceWanScreen
import com.zlt.s50pro.ui.screens.NetworkHubScreen
import com.zlt.s50pro.ui.screens.SmsScreen
import com.zlt.s50pro.ui.screens.V2RayScreen
import com.zlt.s50pro.ui.theme.CyberColors
import com.zlt.s50pro.ui.theme.ZltS50ProTheme
import com.zlt.s50pro.viewmodel.MainViewModel
import kotlinx.coroutines.delay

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

@Composable
fun ZltS50ProApp(vm: MainViewModel = viewModel()) {
    val selectedTab by vm.selectedTab.collectAsState()
    val networkSubTab by vm.networkSubTab.collectAsState()
    val wifiBandIdx by vm.wifiBandIdx.collectAsState()
    val deviceSubTab by vm.deviceSubTab.collectAsState()
    val smsSubTab by vm.smsSubTab.collectAsState()
    val scrollDirective by vm.scrollDirective.collectAsState()

    val routerState by vm.routerState.collectAsState()
    val configState by vm.configState.collectAsState()
    val v2rayState by vm.v2rayState.collectAsState()

    var showRebootDialog by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var preloadedConfigs by remember { mutableStateOf(false) }

    LaunchedEffect(routerState.isConnected) {
        if (routerState.isConnected && !preloadedConfigs) {
            preloadedConfigs = true
            vm.loadAllNetworkConfigs()
        }
    }

    var showSplash by remember { mutableStateOf(true) }
    var minAnimElapsed by remember { mutableStateOf(false) }
    var maxTimeoutHit by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(2700L)
        minAnimElapsed = true
    }
    LaunchedEffect(Unit) {
        delay(5000L)
        maxTimeoutHit = true
    }

    val backgroundReady = routerState.isConnected || routerState.isError || routerState.needsLogin
    LaunchedEffect(minAnimElapsed, backgroundReady, maxTimeoutHit) {
        if ((minAnimElapsed && backgroundReady) || maxTimeoutHit) {
            showSplash = false
        }
    }

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // When keyboard opens, hide floating bottom bar & shrink bottom inset so active inputs stay cleanly above keyboard
    val screenContentPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = statusBarTop + 10.dp,
        bottom = if (isImeVisible) 20.dp else navBarBottom + 104.dp
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain)
    ) {
        // Content container lifts cleanly above the soft keyboard via imePadding()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            when (selectedTab) {
                AppTab.HOME -> DashboardScreen(
                    state = routerState,
                    configState = configState,
                    bandHexMask = vm.currentBandHexMask(),
                    contentPadding = screenContentPadding,
                    scrollDirective = scrollDirective,
                    onConsumeScroll = vm::clearScrollDirective,
                    onOpenSearch = { showSearch = true },
                    onToggleBand4g = vm::toggleBand4gSwitch,
                    onToggleBand = vm::toggleBandSelection,
                    onSaveBandLock = vm::saveBandLock,
                    onOpenClients = {
                        vm.setNetworkSubTab(0)
                        vm.selectTab(AppTab.NETWORK)
                    },
                    onOpenSms = { vm.selectTab(AppTab.SMS) },
                    onOpenDeviceSpecs = { vm.selectTab(AppTab.DEVICE) }
                )

                AppTab.NETWORK -> NetworkHubScreen(
                    routerState = routerState,
                    configState = configState,
                    subTab = networkSubTab,
                    onSelectSubTab = vm::setNetworkSubTab,
                    wifiBandIdx = wifiBandIdx,
                    onSelectWifiBand = vm::setWifiBandIdx,
                    contentPadding = screenContentPadding,
                    scrollDirective = scrollDirective,
                    onConsumeScroll = vm::clearScrollDirective,
                    onOpenSearch = { showSearch = true },
                    onReloadConfigs = vm::loadAllNetworkConfigs,
                    onBlockDevice = vm::blockDevice,
                    onUnblockDevice = vm::unblockDevice,
                    onSyncBlacklist = vm::syncBlacklist,
                    onSelectWifiSub = vm::selectWifiSub,
                    onSaveWifiBasic = vm::saveWifiBasic,
                    onSaveWifiAdvance = vm::saveWifiAdvance,
                    onSaveSpeedLimit = vm::saveSpeedLimitRule,
                    onToggleSpeedLimit = vm::toggleSpeedLimitRule,
                    onDeleteSpeedLimit = vm::deleteSpeedLimitRule,
                    onClearAllSpeedLimits = vm::clearAllSpeedLimitRules,
                    onSaveApnMain = vm::saveApnMain,
                    onSetDefaultApn = vm::setDefaultApn,
                    onAddCustomApn = vm::addCustomApn,
                    onDeleteCustomApn = vm::deleteCustomApn,
                    onResetApn = vm::resetApnProfiles,
                    onSaveDhcpDns = vm::saveDhcpDns,
                    onSaveIpReservation = vm::saveIpReservation,
                    onDeleteIpReservation = vm::deleteIpReservation,
                    onDeleteAllIpReservations = vm::deleteAllIpReservations
                )

                AppTab.DEVICE -> DeviceWanScreen(
                    state = routerState,
                    subTab = deviceSubTab,
                    onSelectSubTab = vm::setDeviceSubTab,
                    contentPadding = screenContentPadding,
                    scrollDirective = scrollDirective,
                    onConsumeScroll = vm::clearScrollDirective,
                    onOpenSearch = { showSearch = true }
                )

                AppTab.SMS -> SmsScreen(
                    state = routerState,
                    tabIdx = smsSubTab,
                    onSelectTab = vm::setSmsSubTab,
                    contentPadding = screenContentPadding,
                    scrollDirective = scrollDirective,
                    onConsumeScroll = vm::clearScrollDirective,
                    onOpenSearch = { showSearch = true },
                    onFetchBox = vm::fetchSmsBox,
                    onMarkRead = vm::markSmsRead,
                    onDeleteSms = vm::deleteSms,
                    onSendSms = vm::sendSms
                )

                AppTab.V2RAY -> V2RayScreen(
                    state = v2rayState,
                    contentPadding = screenContentPadding,
                    scrollDirective = scrollDirective,
                    onConsumeScroll = vm::clearScrollDirective,
                    onOpenSearch = { showSearch = true },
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

        // Subtle status bar fade scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(statusBarTop + 14.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CyberColors.BgMain.copy(alpha = 0.94f),
                            CyberColors.BgMain.copy(alpha = 0.65f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Stationary Floating 3-Dots Glass Menu
        if (!showSearch) {
            FloatingGlassMenuOverlay(
                onRefresh = { vm.manualRefreshCurrentTab() },
                onOpenSettings = { vm.openLoginDialog() },
                onOpenReboot = { showRebootDialog = true }
            )
        }

        // Floating Curved Telegram-Style Glass Bottom Bar (auto-hides while typing so keyboard never overlaps fields)
        if (!isImeVisible && !showSearch) {
            TelegramFloatingBottomBar(
                selectedTab = selectedTab,
                unreadSms = routerState.smsUnread,
                onSelectTab = { vm.selectTab(it) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Telegram-Style Full-Screen Global Search Overlay (Auto-Keyboard + Direct Deep Mapping)
        if (showSearch) {
            GlobalSearchOverlay(
                routerState = routerState,
                configState = configState,
                v2rayState = v2rayState,
                onDismiss = { showSearch = false },
                onSelectTarget = { target ->
                    showSearch = false
                    when (target.specialAction) {
                        "OPEN_SETTINGS" -> vm.openLoginDialog()
                        "OPEN_REBOOT" -> showRebootDialog = true
                        else -> vm.navigateToTarget(target)
                    }
                }
            )
        }

        // Full-screen Lottie Loading Splash (disposed completely once finished)
        if (showSplash) {
            RouterLottieSplashOverlay(
                statusHint = when {
                    routerState.isConnected -> "Connected · Loading workspace..."
                    routerState.needsLogin -> "Waiting for login..."
                    else -> "Connecting to ZLT S50..."
                }
            )
        }
    }

    if (!showSplash && routerState.needsLogin) {
        var user by remember { mutableStateOf(vm.getSavedUsername()) }
        var pass by remember { mutableStateOf(vm.getSavedPassword()) }

        AlertDialog(
            onDismissRequest = { vm.dismissLoginDialog() },
            shape = RoundedCornerShape(24.dp),
            containerColor = CyberColors.BgCardElevated,
            tonalElevation = 0.dp,
            title = { Text("Router Login & Settings", color = CyberColors.Violet, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = user,
                        onValueChange = { user = it },
                        label = { Text("Username", fontSize = 13.sp) },
                        placeholder = { Text("user", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = cyberInputColors()
                    )
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        label = { Text("Password", fontSize = 13.sp) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = cyberInputColors()
                    )

                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Refresh Poll Interval", color = CyberColors.TextMuted, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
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
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Primary)
                ) { Text("Save & Connect", color = Color(0xFF04121A), fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissLoginDialog() }) {
                    Text("Cancel", color = CyberColors.TextMuted, fontSize = 14.sp)
                }
            }
        )
    }

    if (showRebootDialog) {
        AlertDialog(
            onDismissRequest = { showRebootDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = CyberColors.BgCardElevated,
            tonalElevation = 0.dp,
            title = { Text("Reboot ZLT S50?", color = CyberColors.Danger, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to reboot the router? Connection will drop for ~60–90 seconds.", color = CyberColors.TextMain, fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        vm.rebootRouter()
                        showRebootDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.DangerDark)
                ) { Text("Reboot", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showRebootDialog = false }) {
                    Text("Cancel", color = CyberColors.TextMuted, fontSize = 14.sp)
                }
            }
        )
    }
}

@Composable
private fun RouterLottieSplashOverlay(statusHint: String) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.router_loading))
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = LottieConstants.IterateForever,
        speed = 1.25f
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            LottieAnimation(
                composition = composition,
                progress = { progress },
                modifier = Modifier.size(270.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PulseDot(color = CyberColors.Primary, size = 7.dp)
                Text(
                    text = statusHint,
                    color = CyberColors.TextMuted,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp
                )
            }
        }
    }
}
