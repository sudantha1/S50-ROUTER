package com.zlt.s50pro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.graphics.Color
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
import com.zlt.s50pro.ui.components.GlassTopBar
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
    val routerState by vm.routerState.collectAsState()
    val configState by vm.configState.collectAsState()
    val v2rayState by vm.v2rayState.collectAsState()

    var showRebootDialog by remember { mutableStateOf(false) }
    var preloadedConfigs by remember { mutableStateOf(false) }

    // Background preload of Wi-Fi/APN/DHCP configs as soon as router session connects
    LaunchedEffect(routerState.isConnected) {
        if (routerState.isConnected && !preloadedConfigs) {
            preloadedConfigs = true
            vm.loadAllNetworkConfigs()
        }
    }

    // Lottie Splash Screen state (plays Router.json while logging in & loading in background)
    var showSplash by remember { mutableStateOf(true) }
    var minAnimElapsed by remember { mutableStateOf(false) }
    var maxTimeoutHit by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(2700L) // Lets Router.json build-up animation play cleanly
        minAnimElapsed = true
    }
    LaunchedEffect(Unit) {
        delay(5000L) // Failsafe so splash never gets stuck if router is offline
        maxTimeoutHit = true
    }

    val backgroundReady = routerState.isConnected || routerState.isError || routerState.needsLogin
    LaunchedEffect(minAnimElapsed, backgroundReady, maxTimeoutHit) {
        if ((minAnimElapsed && backgroundReady) || maxTimeoutHit) {
            showSplash = false
        }
    }

    // Compute exact insets so scrollable content glides underneath both Glass Top Bar & Curved Bottom Bar
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val glassContentPadding = PaddingValues(
        start = 14.dp,
        end = 14.dp,
        top = statusBarTop + 76.dp,
        bottom = navBarBottom + 104.dp
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberColors.BgMain)
    ) {
        // Layer 1: Full-screen scrollable tab content (scrolls underneath top & bottom glass bars)
        Crossfade(
            targetState = selectedTab,
            animationSpec = tween(durationMillis = 160),
            label = "tabCrossfade",
            modifier = Modifier.fillMaxSize()
        ) { tab ->
            when (tab) {
                AppTab.HOME -> DashboardScreen(
                    state = routerState,
                    configState = configState,
                    bandHexMask = vm.currentBandHexMask(),
                    contentPadding = glassContentPadding,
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
                    contentPadding = glassContentPadding,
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

                AppTab.DEVICE -> DeviceWanScreen(
                    state = routerState,
                    contentPadding = glassContentPadding
                )

                AppTab.SMS -> SmsScreen(
                    state = routerState,
                    contentPadding = glassContentPadding,
                    onFetchBox = vm::fetchSmsBox,
                    onMarkRead = vm::markSmsRead,
                    onDeleteSms = vm::deleteSms,
                    onSendSms = vm::sendSms
                )

                AppTab.V2RAY -> V2RayScreen(
                    state = v2rayState,
                    contentPadding = glassContentPadding,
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

        // Layer 2: Stationary Glass Top Bar (No "Live" pill, Minimalist XML Animation)
        GlassTopBar(
            onRefresh = { vm.manualRefreshCurrentTab() },
            onOpenSettings = { vm.openLoginDialog() },
            onOpenReboot = { showRebootDialog = true },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Layer 3: Floating Curved Telegram-Style Glass Bottom Bar
        TelegramFloatingBottomBar(
            selectedTab = selectedTab,
            unreadSms = routerState.smsUnread,
            onSelectTab = { vm.selectTab(it) },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Layer 4: Full-screen Lottie Loading Splash Overlay (Router.json)
        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(animationSpec = tween(420)),
            modifier = Modifier.fillMaxSize()
        ) {
            RouterLottieSplashOverlay(
                statusHint = when {
                    routerState.isConnected -> "Connected · Loading workspace..."
                    routerState.needsLogin -> "Waiting for login..."
                    else -> "Connecting to ZLT S50..."
                }
            )
        }
    }

    // Login & Poll Settings Dialog (waits until splash finishes so it doesn't cover animation)
    if (!showSplash && routerState.needsLogin) {
        var user by remember { mutableStateOf(vm.getSavedUsername()) }
        var pass by remember { mutableStateOf(vm.getSavedPassword()) }

        AlertDialog(
            onDismissRequest = { vm.dismissLoginDialog() },
            containerColor = CyberColors.BgCard,
            title = { Text("Router Login & Settings", color = CyberColors.CyanLight, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = user,
                        onValueChange = { user = it },
                        label = { Text("Username", fontSize = 13.sp) },
                        placeholder = { Text("user", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = cyberInputColors()
                    )
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        label = { Text("Password", fontSize = 13.sp) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(11.dp),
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
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.CyanDark)
                ) { Text("Save & Connect", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissLoginDialog() }) {
                    Text("Cancel", color = CyberColors.TextMuted, fontSize = 14.sp)
                }
            }
        )
    }

    // Reboot Confirmation Dialog
    if (showRebootDialog) {
        AlertDialog(
            onDismissRequest = { showRebootDialog = false },
            containerColor = CyberColors.BgCard,
            title = { Text("Reboot ZLT S50?", color = CyberColors.RedLight, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to reboot the router? Connection will drop for ~60–90 seconds.", color = CyberColors.TextMain, fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        vm.rebootRouter()
                        showRebootDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberColors.Red)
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
