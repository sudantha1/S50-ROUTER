package com.zlt.s50pro.viewmodel

import android.app.Application
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zlt.s50pro.data.ApnMainConfig
import com.zlt.s50pro.data.ApnProfile
import com.zlt.s50pro.data.AppTab
import com.zlt.s50pro.data.BlockedEntry
import com.zlt.s50pro.data.DhcpDnsConfig
import com.zlt.s50pro.data.DhcpLeaseEntry
import com.zlt.s50pro.data.DhcpPoolInfo
import com.zlt.s50pro.data.IpReservationEntry
import com.zlt.s50pro.data.MacFilterBandState
import com.zlt.s50pro.data.NavTarget
import com.zlt.s50pro.data.NetworkConfigUiState
import com.zlt.s50pro.data.PrefsStore
import com.zlt.s50pro.data.RouterApi
import com.zlt.s50pro.data.RouterUiState
import com.zlt.s50pro.data.ScrollDirective
import com.zlt.s50pro.data.SmsMessage
import com.zlt.s50pro.data.SpeedLimitRule
import com.zlt.s50pro.data.V2RayLogEntry
import com.zlt.s50pro.data.V2RayProfile
import com.zlt.s50pro.data.V2RayUiState
import com.zlt.s50pro.data.WifiAdvanceConfig
import com.zlt.s50pro.data.WifiBasicConfig
import com.zlt.s50pro.data.WifiClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        val SUPPORTED_4G_BANDS = listOf(1, 3, 5, 8, 38, 40, 41)
        const val MAX_POINTS = 60
        const val SMS_PAGE_SIZE = 10
    }

    private val prefs = PrefsStore(application)
    private val api = RouterApi()

    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    // Lifted sub-tab & deep-link scroll states for direct Search mapping
    private val _networkSubTab = MutableStateFlow(0)
    val networkSubTab: StateFlow<Int> = _networkSubTab.asStateFlow()

    private val _wifiBandIdx = MutableStateFlow(0)
    val wifiBandIdx: StateFlow<Int> = _wifiBandIdx.asStateFlow()

    private val _deviceSubTab = MutableStateFlow(0)
    val deviceSubTab: StateFlow<Int> = _deviceSubTab.asStateFlow()

    private val _smsSubTab = MutableStateFlow(0)
    val smsSubTab: StateFlow<Int> = _smsSubTab.asStateFlow()

    private val _scrollDirective = MutableStateFlow<ScrollDirective?>(null)
    val scrollDirective: StateFlow<ScrollDirective?> = _scrollDirective.asStateFlow()

    private val _routerState = MutableStateFlow(RouterUiState(pollMs = prefs.pollMs))
    val routerState: StateFlow<RouterUiState> = _routerState.asStateFlow()

    private val _configState = MutableStateFlow(NetworkConfigUiState())
    val configState: StateFlow<NetworkConfigUiState> = _configState.asStateFlow()

    private val _v2rayState = MutableStateFlow(V2RayUiState())
    val v2rayState: StateFlow<V2RayUiState> = _v2rayState.asStateFlow()

    private var routerPollJob: Job? = null
    private var v2rayPollJob: Job? = null
    private var isUpdatingRouter = false
    private var isPollingV2Ray = false
    private var smsSettingsLoaded = false
    private var networkConfigsLoaded = false
    private var scrollSeq = 0L

    private val macState = mutableMapOf(
        "1" to MacFilterBandState(),
        "0" to MacFilterBandState()
    )

    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val leaseDateFmt = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())

    init {
        if (prefs.username.isBlank() || prefs.password.isBlank()) {
            _routerState.update { it.copy(needsLogin = true, statusText = "Login Needed") }
        }
        startRouterPolling()
        startV2RayPolling()
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
        when (tab) {
            AppTab.NETWORK -> {
                if (!networkConfigsLoaded) loadAllNetworkConfigs()
            }
            AppTab.SMS -> {
                fetchSmsBox(isOutbox = false)
                fetchSmsBox(isOutbox = true)
                if (!smsSettingsLoaded) fetchSmsSettings()
            }
            AppTab.V2RAY -> refreshV2RayAll()
            else -> Unit
        }
    }

    fun setNetworkSubTab(idx: Int) {
        _networkSubTab.value = idx.coerceIn(0, 3)
    }

    fun setWifiBandIdx(idx: Int) {
        _wifiBandIdx.value = idx.coerceIn(0, 1)
    }

    fun setDeviceSubTab(idx: Int) {
        _deviceSubTab.value = idx.coerceIn(0, 1)
    }

    fun setSmsSubTab(idx: Int) {
        val safe = idx.coerceIn(0, 2)
        _smsSubTab.value = safe
        if (safe == 0) fetchSmsBox(isOutbox = false)
        else if (safe == 1) fetchSmsBox(isOutbox = true)
    }

    fun navigateToTarget(target: NavTarget) {
        when (target.tab) {
            AppTab.NETWORK -> {
                _networkSubTab.value = target.subTab.coerceIn(0, 3)
                target.wifiBandIdx?.let { _wifiBandIdx.value = it.coerceIn(0, 1) }
            }
            AppTab.DEVICE -> {
                _deviceSubTab.value = target.subTab.coerceIn(0, 1)
            }
            AppTab.SMS -> {
                _smsSubTab.value = target.subTab.coerceIn(0, 2)
            }
            else -> Unit
        }
        selectTab(target.tab)
        if (!target.sectionKey.isNullOrBlank()) {
            scrollSeq += 1
            _scrollDirective.value = ScrollDirective(
                id = scrollSeq,
                tab = target.tab,
                sectionKey = target.sectionKey
            )
        }
    }

    fun clearScrollDirective(id: Long) {
        if (_scrollDirective.value?.id == id) {
            _scrollDirective.value = null
        }
    }

    fun getSavedUsername(): String = prefs.username
    fun getSavedPassword(): String = prefs.password

    fun saveCredentialsAndLogin(user: String, pass: String) {
        prefs.username = user.trim()
        prefs.password = pass
        _routerState.update { it.copy(needsLogin = false, bandUiInitialized = false) }
        viewModelScope.launch {
            updateRouterDashboard(forceReLogin = true)
            loadAllNetworkConfigs()
        }
    }

    fun dismissLoginDialog() = _routerState.update { it.copy(needsLogin = false) }
    fun openLoginDialog() = _routerState.update { it.copy(needsLogin = true) }

    fun setPollInterval(ms: Long) {
        prefs.pollMs = ms
        _routerState.update { it.copy(pollMs = ms) }
        startRouterPolling()
    }

    fun manualRefreshCurrentTab() {
        when (_selectedTab.value) {
            AppTab.V2RAY -> refreshV2RayAll()
            AppTab.NETWORK -> {
                viewModelScope.launch { updateRouterDashboard(forceReLogin = false) }
                loadAllNetworkConfigs()
            }
            AppTab.SMS -> {
                fetchSmsBox(isOutbox = false)
                fetchSmsBox(isOutbox = true)
                fetchSmsSettings()
            }
            else -> {
                _routerState.update { it.copy(bandUiInitialized = false) }
                viewModelScope.launch { updateRouterDashboard(forceReLogin = false) }
            }
        }
    }

    /* ==================== Router Live Polling & Auth ==================== */

    private fun startRouterPolling() {
        routerPollJob?.cancel()
        routerPollJob = viewModelScope.launch {
            while (isActive) {
                updateRouterDashboard(forceReLogin = false)
                delay(_routerState.value.pollMs)
            }
        }
    }

    private suspend fun sendAuthedCgi(makePayload: (String) -> JSONObject): JSONObject {
        var sid = prefs.sessionId
        var res = api.postCgi(makePayload(sid))
        if (!res.optBoolean("success", false) && res.optString("message") == "NO_AUTH") {
            if (prefs.username.isNotBlank() && prefs.password.isNotBlank()) {
                sid = api.performLogin(prefs.username, prefs.password, sid)
                prefs.sessionId = sid
                res = api.postCgi(makePayload(sid))
            }
        }
        return res
    }

    private suspend fun safeCgi(payload: JSONObject): JSONObject =
        runCatching { api.postCgi(payload) }.getOrDefault(JSONObject())

    private suspend fun updateRouterDashboard(forceReLogin: Boolean) {
        if (isUpdatingRouter) return
        isUpdatingRouter = true

        try {
            var sid = prefs.sessionId
            if (forceReLogin) {
                _routerState.update { it.copy(statusText = "Logging in...") }
                sid = api.performLogin(prefs.username, prefs.password, sid)
                prefs.sessionId = sid
            }

            suspend fun fetchBatch(sessionId: String): List<JSONObject> = coroutineScope {
                val r133 = async { safeCgi(JSONObject().put("cmd", 133).put("method", "GET").put("language", "EN").put("sessionId", sessionId)) }
                val r205 = async { safeCgi(JSONObject().put("cmd", 205).put("method", "GET").put("language", "EN").put("sessionId", sessionId)) }
                val r12 = async { safeCgi(JSONObject().put("cmd", 12).put("page_num", 1).put("subcmd", 0).put("method", "GET").put("language", "EN").put("sessionId", sessionId)) }
                val r161 = async { safeCgi(JSONObject().put("cmd", 161).put("method", "GET").put("language", "EN").put("sessionId", sessionId)) }
                val r207 = async { safeCgi(JSONObject().put("cmd", 207).put("method", "GET").put("language", "EN").put("sessionId", sessionId)) }
                val r224 = async { safeCgi(JSONObject().put("cmd", 224).put("method", "GET").put("language", "EN").put("sessionId", sessionId)) }
                val r225 = async { safeCgi(JSONObject().put("cmd", 225).put("method", "GET").put("language", "EN").put("sessionId", sessionId)) }
                val r278_24 = async { safeCgi(JSONObject().put("cmd", 278).put("method", "GET").put("subcmd", "1").put("language", "EN").put("sessionId", sessionId)) }
                val r278_5 = async { safeCgi(JSONObject().put("cmd", 278).put("method", "GET").put("subcmd", "0").put("language", "EN").put("sessionId", sessionId)) }
                val r113 = async { safeCgi(JSONObject().put("cmd", 113).put("method", "GET").put("language", "EN").put("sessionId", sessionId)) }
                listOf(r133.await(), r205.await(), r12.await(), r161.await(), r207.await(), r224.await(), r225.await(), r278_24.await(), r278_5.await(), r113.await())
            }

            var batch = fetchBatch(sid)
            val needsAuth = listOf(0, 2, 3, 4, 5, 6, 7, 8).any { batch[it].optString("message") == "NO_AUTH" }
            if (needsAuth && prefs.username.isNotBlank() && prefs.password.isNotBlank()) {
                _routerState.update { it.copy(statusText = "Re-auth...") }
                sid = api.performLogin(prefs.username, prefs.password, sid)
                prefs.sessionId = sid
                batch = fetchBatch(sid)
            }

            val d133 = batch[0]
            if (!d133.optBoolean("success", false)) {
                _routerState.update {
                    it.copy(isConnected = false, isError = true, statusText = "Auth Needed", needsLogin = true)
                }
                return
            }

            applyRouterData(
                d133 = d133,
                d205 = batch[1],
                d12 = batch[2],
                d161 = batch[3],
                d207 = batch[4],
                d224 = batch[5],
                d225 = batch[6],
                d278_24 = batch[7],
                d278_5 = batch[8],
                d113 = batch[9]
            )

            if (!smsSettingsLoaded) {
                fetchSmsSettings()
                fetchSmsBox(isOutbox = true)
            }
        } catch (e: Exception) {
            _routerState.update {
                it.copy(isConnected = false, isError = true, statusText = "Offline", bandActionMsg = e.message ?: "Router unreachable")
            }
        } finally {
            isUpdatingRouter = false
        }
    }

    private fun applyRouterData(
        d133: JSONObject,
        d205: JSONObject,
        d12: JSONObject,
        d161: JSONObject,
        d207: JSONObject,
        d224: JSONObject,
        d225: JSONObject,
        d278_24: JSONObject,
        d278_5: JSONObject,
        d113: JSONObject
    ) {
        val nowStr = timeFmt.format(Date())

        val sinr = (d205.optString("SINR").ifEmpty { d133.optString("SINR") }).toFloatOrNull()
        val rsrp = (d205.optString("RSRP").ifEmpty { d133.optString("RSRP") }).toFloatOrNull()
        val rsrq = (d205.optString("RSRQ").ifEmpty { d133.optString("RSRQ") }).toFloatOrNull()
        val cpu = d207.optString("cpu_usage").toFloatOrNull()

        val dlRaw = d133.optString("dlSpeed").ifEmpty { d205.optString("lte_dl_speed", "0 Kb/s") }
        val ulRaw = d133.optString("ulSpeed").ifEmpty { d205.optString("lte_ul_speed", "0 Kb/s") }
        val dlMbps = parseSpeedToMbps(dlRaw)
        val ulMbps = parseSpeedToMbps(ulRaw)

        val caActive = d205.optString("CA_ACTIVE_STATUS") == "1" || d205.optString("ca_state") == "1"
        val sigLvlRaw = d205.optString("signal_lvl").ifEmpty { d113.optString("signal_lvl") }.toIntOrNull()
        val sigLvl = (sigLvlRaw ?: when {
            rsrp == null -> 0
            rsrp >= -85 -> 5
            rsrp >= -95 -> 4
            rsrp >= -105 -> 3
            rsrp >= -115 -> 2
            else -> 1
        }).coerceIn(0, 5)
        val qLabels = listOf("No Signal", "Poor", "Fair", "Good", "Strong", "Excellent")

        val memParts = d207.optString("memory").split(",").map { parseKbInt(it) }
        val memTotalKb = memParts.getOrElse(0) { 0 }
        val memFreeKb = memParts.getOrElse(1) { parseKbInt(d207.optString("memoryFree")) }
        val memCacheKb = memParts.getOrElse(2) { 0 }
        val memAvailKb = memParts.getOrElse(3) { memFreeKb + memCacheKb }
        val memUsedKb = (memTotalKb - memAvailKb).coerceAtLeast(0)
        val memPct = if (memTotalKb > 0) ((memUsedKb * 100) / memTotalKb).coerceIn(0, 100) else 0

        val tmpfsKb = parseKbInt(d207.optString("tmpfsDiskinfo"))
        val flashTotalKb = parseKbInt(d207.optString("flash_total"))
        val flashAvailKb = parseKbInt(d207.optString("flash_availeble"))
        val ubiUsedKb = parseKbInt(d207.optString("ubi0UserdataDiskinfo"))
            .takeIf { it > 0 } ?: (flashTotalKb - flashAvailKb).coerceAtLeast(0)
        val flashPct = if (flashTotalKb > 0) ((ubiUsedKb * 100) / flashTotalKb).coerceIn(0, 100) else 0

        val freeRamMb = if (memFreeKb > 0) "${memFreeKb / 1024} MB" else "-"
        val freeFlashMb = if (flashAvailKb > 0) "${flashAvailKb / 1024} MB" else "-"

        val uptimeRaw = d207.optString("uptime").ifEmpty { d133.optString("uptime") }

        val clients = buildList {
            parseClientsArray(d224.optJSONArray("wlan24g_wifi_info"), "2.4G", this)
            parseClientsArray(d225.optJSONArray("wlan5g_wifi_info"), "5G", this)
        }

        if (d278_24.optBoolean("success", false)) macState["1"] = parseMacFilter(d278_24)
        if (d278_5.optBoolean("success", false)) macState["0"] = parseMacFilter(d278_5)
        val blockedList = buildBlockedEntries()

        val modTypeStr = listOf(d207.optString("module_type"), d207.optString("module_hardver"))
            .filter { it.isNotBlank() }.joinToString(" · ").ifEmpty { "-" }

        _routerState.update { cur ->
            val bandInit = cur.bandUiInitialized
            val new4gSwitch = if (!bandInit && d161.optBoolean("success", false)) {
                d161.optString("band_4g_switch") == "1"
            } else cur.band4gEnabled

            val newSelectedBands = if (!bandInit && d161.optBoolean("success", false)) {
                hexMaskToBands(d161.optString("band_4g_mask"))
            } else cur.selectedBands

            val nextInbox = if (d12.optBoolean("success", false) && cur.smsInboxPage == 1) {
                parseSmsList(d12.optString("sms_list"))
            } else cur.smsInbox

            cur.copy(
                isConnected = true,
                isError = false,
                statusText = "Live",
                operatorName = d205.optString("network_operator")
                    .ifEmpty { d133.optString("network_operator") }
                    .ifEmpty { d113.optString("network_operator", "-") },
                wanIp = d133.optString("wan_ip", "-").ifEmpty { "-" },
                uptimeText = formatUptimeShort(uptimeRaw),
                runningTimeClock = formatUptimeClock(uptimeRaw),
                routerSysTime = d205.optString("systime", "-").ifEmpty { "-" },
                signalLevel = sigLvl,
                signalLabel = qLabels[sigLvl],
                networkMode = if (caActive) "LTE+" else d205.optString("network_type_str")
                    .ifEmpty { d113.optString("network_type_str") }
                    .ifEmpty { d133.optString("network_type_str", "LTE") },
                caActive = caActive,
                caCombo = d205.optString("CA_COMBINATION", "-").ifEmpty { "-" },

                sinr = sinr,
                rsrp = rsrp,
                rsrq = rsrq,
                rssi = d205.optString("RSSI").ifEmpty { d133.optString("RSSI", "-") },
                cqi = d205.optString("CQI").ifEmpty { d133.optString("CQI", "-") },
                dlMcs = d205.optString("dl_mcs").ifEmpty { d133.optString("dl_mcs", "-") },
                ulMcs = d205.optString("ul_mcs").ifEmpty { d133.optString("ul_mcs", "-") },
                maxDlQam = d205.optString("max_dl_qam", "-").ifEmpty { "-" },
                maxUlQam = d205.optString("max_ul_qam", "-").ifEmpty { "-" },
                plmn = d205.optString("PLMN", "-").ifEmpty { "-" },
                fplmn = d205.optString("fplmn_list", "-").ifEmpty { "-" },
                ecgi = d205.optString("ECGI", "-").ifEmpty { "-" },
                band = d205.optString("currentband").ifEmpty { d133.optString("currentband", "-") },
                freq = d205.optString("FREQ").ifEmpty { d133.optString("FREQ", "-") },
                bandwidth = d205.optString("bandwidth", "-").ifEmpty { "-" },
                pci = d205.optString("PCI").ifEmpty { d133.optString("PCI", "-") },
                cellId = d205.optString("CELL_ID").ifEmpty { d133.optString("CELL_ID", "-") },
                enodebId = d205.optString("ENODEBID", "-").ifEmpty { "-" },
                tac = d205.optString("tac_4g", "-").ifEmpty { "-" },
                rank4g = d205.optString("rank_4g", "-").ifEmpty { "-" },
                bler4g = d205.optString("bler_4g", "-").ifEmpty { "-" },
                gprsAttached = d205.optString("gprs_attached") == "1",
                roaming = d113.optString("roam_status") == "1",

                secRsrp = d205.optString("S_RSRP").ifEmpty { d205.optString("ca_rsrp") },
                secRsrq = d205.optString("S_RSRQ").ifEmpty { d205.optString("ca_rsrq") },
                secRssi = d205.optString("S_RSSI").ifEmpty { d205.optString("ca_rssi") },
                secSinr = d205.optString("S_SINR"),
                secPci = d205.optString("S_PCI").ifEmpty { d205.optString("ca_pci") },
                secFreq = d205.optString("S_FREQ").ifEmpty { d205.optString("ca_freq") },

                startupFlowDlMb = d205.optString("flow_dl").toFloatOrNull() ?: cur.startupFlowDlMb,
                startupFlowUlMb = d205.optString("flow_ul").toFloatOrNull() ?: cur.startupFlowUlMb,
                historicalFlowMb = d205.optString("sysTotalFlow").toFloatOrNull() ?: cur.historicalFlowMb,

                cpuUsage = cpu,
                cpuLoadAvg = d207.optString("cpuload", "-").ifEmpty { "-" },
                memTotalKb = memTotalKb,
                memFreeKb = memFreeKb,
                memCacheKb = memCacheKb,
                memAvailKb = memAvailKb,
                memUsedPercent = memPct,
                memStatus = d207.optString("memoryStatus", "OK").ifEmpty { "OK" },
                tmpfsKb = tmpfsKb,
                flashTotalKb = flashTotalKb,
                flashAvailKb = flashAvailKb,
                flashUsedKb = ubiUsedKb,
                flashUsedPercent = flashPct,
                flashStatus = d207.optString("flashStatus", "OK").ifEmpty { "OK" },
                freeRamMb = freeRamMb,
                freeFlashMb = freeFlashMb,

                boardModel = d207.optString("board_type").ifEmpty { d207.optString("real_device", "ZLT S50") },
                fwVersion = d207.optString("real_fwversion").ifEmpty { d207.optString("idu_firmware_version", "-") },
                hwVersion = d207.optString("hwversion", "-").ifEmpty { "-" },
                deviceSn = d207.optString("device_sn", "-").ifEmpty { "-" },
                configVersion = d207.optString("config_version", "-").ifEmpty { "-" },
                buildDate = d207.optString("build_date", "-").ifEmpty { "-" },
                systemKernel = d207.optString("system_version", "-").ifEmpty { "-" },
                eth0FwVersion = d207.optString("eth0_firmware_version", "-").ifEmpty { "-" },

                simSlot = d207.optString("sim_slot", "SIM0").ifEmpty { "SIM0" },
                imei = d207.optString("module_imei").ifEmpty { d207.optString("device_cmei", "-") },
                imsi = d207.optString("IMSI", "-").ifEmpty { "-" },
                iccid = d207.optString("ICCID", "-").ifEmpty { "-" },
                msisdn = d207.optString("device_msisdn", "-").ifEmpty { "-" },
                moduleType = modTypeStr,
                moduleSn = d207.optString("module_sn", "-").ifEmpty { "-" },
                moduleSoftVer = d207.optString("module_softver", "-").ifEmpty { "-" },
                cpBaseVersion = d207.optString("cp_base_version", "-").ifEmpty { "-" },

                dlMbps = dlMbps,
                ulMbps = ulMbps,
                dlSpeedRaw = dlRaw,
                ulSpeedRaw = ulRaw,
                peakDlMbps = maxOf(cur.peakDlMbps, dlMbps),
                peakUlMbps = maxOf(cur.peakUlMbps, ulMbps),
                totalDlText = formatBytes(d133.optString("wan_rx_bytes")),
                totalUlText = formatBytes(d133.optString("wan_tx_bytes")),

                timeLabels = (cur.timeLabels + nowStr).takeLast(MAX_POINTS),
                sinrHistory = if (sinr != null) (cur.sinrHistory + sinr).takeLast(MAX_POINTS) else cur.sinrHistory,
                rsrpHistory = if (rsrp != null) (cur.rsrpHistory + rsrp).takeLast(MAX_POINTS) else cur.rsrpHistory,
                rsrqHistory = if (rsrq != null) (cur.rsrqHistory + rsrq).takeLast(MAX_POINTS) else cur.rsrqHistory,
                cpuHistory = if (cpu != null) (cur.cpuHistory + cpu).takeLast(MAX_POINTS) else cur.cpuHistory,
                dlHistory = (cur.dlHistory + dlMbps).takeLast(MAX_POINTS),
                ulHistory = (cur.ulHistory + ulMbps).takeLast(MAX_POINTS),

                bandUiInitialized = bandInit || d161.optBoolean("success", false),
                band4gEnabled = new4gSwitch,
                selectedBands = newSelectedBands,
                band3gSwitch = d161.optString("band_3g_switch").ifEmpty { cur.band3gSwitch },
                band3gMask = d161.optString("band_3g_mask").ifEmpty { cur.band3gMask },
                latestBand4gMask = d161.optString("band_4g_mask").ifEmpty { cur.latestBand4gMask },

                clients = clients,
                filter24Mode = macState["1"]?.macfilter ?: "close",
                filter5Mode = macState["0"]?.macfilter ?: "close",
                blockedEntries = blockedList,

                smsUnread = if (d12.optBoolean("success", false)) d12.optString("sms_unread").toIntOrNull() ?: cur.smsUnread else cur.smsUnread,
                smsInboxTotal = if (d12.optBoolean("success", false)) d12.optString("sms_total").toIntOrNull() ?: cur.smsInboxTotal else cur.smsInboxTotal,
                smsInbox = nextInbox
            )
        }
    }

    /* ==================== Network Settings (Wi-Fi, Speed Limit, APN, DHCP/DNS, Reservations) ==================== */

    fun loadAllNetworkConfigs() {
        viewModelScope.launch {
            _configState.update { it.copy(isLoading = true) }
            try {
                val curSub24 = _configState.value.sub24
                val curSub5 = _configState.value.sub5

                coroutineScope {
                    val jW24 = async { runCatching { sendAuthedCgi { sid -> JSONObject().put("cmd", 2).put("subcmd", curSub24).put("method", "GET").put("language", "EN").put("sessionId", sid) } }.getOrDefault(JSONObject()) }
                    val jW5 = async { runCatching { sendAuthedCgi { sid -> JSONObject().put("cmd", 211).put("subcmd", curSub5).put("method", "GET").put("language", "EN").put("sessionId", sid) } }.getOrDefault(JSONObject()) }
                    val jAdv24 = async { runCatching { sendAuthedCgi { sid -> JSONObject().put("cmd", 230).put("methods", "GET").put("method", "GET").put("language", "EN").put("sessionId", sid) } }.getOrDefault(JSONObject()) }
                    val jAdv5 = async { runCatching { sendAuthedCgi { sid -> JSONObject().put("cmd", 231).put("methods", "GET").put("method", "GET").put("language", "EN").put("sessionId", sid) } }.getOrDefault(JSONObject()) }
                    val jSpeed = async { runCatching { sendAuthedCgi { sid -> JSONObject().put("cmd", 25).put("method", "GET").put("getfun", true).put("language", "EN").put("sessionId", sid) } }.getOrDefault(JSONObject()) }
                    val jApnMain = async { runCatching { sendAuthedCgi { sid -> JSONObject().put("cmd", 213).put("methods", "GET").put("subcmd", 3).put("method", "GET").put("language", "EN").put("sessionId", sid) } }.getOrDefault(JSONObject()) }
                    val jApnList = async { runCatching { sendAuthedCgi { sid -> JSONObject().put("cmd", 248).put("method", "GET").put("language", "EN").put("sessionId", sid) } }.getOrDefault(JSONObject()) }
                    val jDhcp = async { runCatching { sendAuthedCgi { sid -> JSONObject().put("cmd", 3).put("methods", "GET").put("method", "GET").put("language", "EN").put("sessionId", sid) } }.getOrDefault(JSONObject()) }
                    val jRes = async { runCatching { sendAuthedCgi { sid -> JSONObject().put("cmd", 115).put("method", "GET").put("language", "EN").put("sessionId", sid) } }.getOrDefault(JSONObject()) }
                    val jPool0 = async { runCatching { sendAuthedCgi { sid -> JSONObject().put("cmd", 208).put("subcmd", 0).put("method", "GET").put("language", "EN").put("sessionId", sid) } }.getOrDefault(JSONObject()) }
                    val jPool1 = async { runCatching { sendAuthedCgi { sid -> JSONObject().put("cmd", 208).put("subcmd", 1).put("method", "GET").put("language", "EN").put("sessionId", sid) } }.getOrDefault(JSONObject()) }
                    val jPool2 = async { runCatching { sendAuthedCgi { sid -> JSONObject().put("cmd", 208).put("subcmd", 2).put("method", "GET").put("language", "EN").put("sessionId", sid) } }.getOrDefault(JSONObject()) }
                    val jLeases = async { runCatching { sendAuthedCgi { sid -> JSONObject().put("cmd", 223).put("method", "GET").put("language", "EN").put("sessionId", sid) } }.getOrDefault(JSONObject()) }

                    val w24 = jW24.await()
                    val w5 = jW5.await()
                    val a24 = jAdv24.await()
                    val a5 = jAdv5.await()
                    val sl = jSpeed.await()
                    val apnM = jApnMain.await()
                    val apnL = jApnList.await()
                    val dhcp = jDhcp.await()
                    val resv = jRes.await()
                    val pools = listOf(
                        parseDhcpPool(0, "DHCP (Primary)", jPool0.await()),
                        parseDhcpPool(1, "DHCP 1", jPool1.await()),
                        parseDhcpPool(2, "DHCP 2", jPool2.await())
                    ).filterNotNull()
                    val leases = parseDhcpLeases(jLeases.await())
                    val reservations = parseReservations(resv)
                    val speedRules = parseSpeedLimits(sl)

                    networkConfigsLoaded = true
                    _configState.update { cur ->
                        cur.copy(
                            wifi24Basic = if (w24.optBoolean("success")) parseWifiBasic(curSub24, w24, false) else cur.wifi24Basic,
                            wifi5Basic = if (w5.optBoolean("success")) parseWifiBasic(curSub5, w5, true) else cur.wifi5Basic,
                            wifi24Adv = if (a24.optBoolean("success")) parseWifiAdvance(a24, false) else cur.wifi24Adv,
                            wifi5Adv = if (a5.optBoolean("success")) parseWifiAdvance(a5, true) else cur.wifi5Adv,
                            speedLimitRules = if (sl.optBoolean("success")) speedRules else cur.speedLimitRules,
                            apnMain = if (apnM.optBoolean("success")) ApnMainConfig(
                                natEnabled = apnM.optString("apnNatName") == "1",
                                mtu = apnM.optString("apnMTU", "1500"),
                                pdpType = apnM.optString("selectType", "IP")
                            ) else cur.apnMain,
                            apnProfiles = if (apnL.optBoolean("success")) parseApnProfiles(apnL) else cur.apnProfiles,
                            dhcpDns = if (dhcp.optBoolean("success")) DhcpDnsConfig(
                                lanIp = dhcp.optString("lanIp", "192.168.8.1"),
                                netMask = dhcp.optString("netMask", "255.255.255.0"),
                                dhcpServer = dhcp.optString("dhcpServer") == "1",
                                mainDns = dhcp.optString("main_dns", ""),
                                viceDns = dhcp.optString("vice_dns", ""),
                                ipBegin = dhcp.optString("ipBegin", "192.168.8.100"),
                                ipEnd = dhcp.optString("ipEnd", "192.168.8.200"),
                                leaseHours = dhcp.optString("expireTime", "24h").replace(Regex("[^0-9]"), "").ifEmpty { "24" }
                            ) else cur.dhcpDns,
                            dhcpPools = pools.ifEmpty { cur.dhcpPools },
                            dhcpLeases = leases,
                            ipReservations = if (resv.optBoolean("success")) reservations else cur.ipReservations
                        )
                    }
                }
            } finally {
                _configState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun selectWifiSub(is5g: Boolean, sub: Int) {
        viewModelScope.launch {
            _configState.update {
                if (is5g) it.copy(sub5 = sub, wifiMsg = "Loading 5G SSID #$sub...")
                else it.copy(sub24 = sub, wifiMsg = "Loading 2.4G SSID #$sub...")
            }
            try {
                val cmd = if (is5g) 211 else 2
                val d = sendAuthedCgi { sid ->
                    JSONObject().put("cmd", cmd).put("subcmd", sub).put("method", "GET").put("language", "EN").put("sessionId", sid)
                }
                if (d.optBoolean("success")) {
                    val parsed = parseWifiBasic(sub, d, is5g)
                    _configState.update {
                        if (is5g) it.copy(wifi5Basic = parsed, wifiMsg = "")
                        else it.copy(wifi24Basic = parsed, wifiMsg = "")
                    }
                } else {
                    _configState.update { it.copy(wifiMsg = "Load failed: ${d.optString("message")}") }
                }
            } catch (e: Exception) {
                _configState.update { it.copy(wifiMsg = "Error: ${e.message}") }
            }
        }
    }

    fun saveWifiBasic(is5g: Boolean, cfg: WifiBasicConfig) {
        val cleanSsid = cfg.ssid.trim()
        if (cleanSsid.isEmpty()) {
            _configState.update { it.copy(wifiMsg = "SSID cannot be empty.") }
            return
        }
        if (cfg.authType != "0" && cfg.key.length < 8) {
            _configState.update { it.copy(wifiMsg = "Password must be at least 8 characters.") }
            return
        }

        viewModelScope.launch {
            _configState.update { it.copy(isSaving = true, wifiMsg = "Applying ${if (is5g) "5G" else "2.4G"} Wi-Fi settings...") }
            try {
                val encodedSsid = Base64.encodeToString(cleanSsid.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                val res = sendAuthedCgi { sid ->
                    JSONObject().apply {
                        put("wifiOpen", if (cfg.wifiOpen) "1" else "0")
                        put("broadcast", if (cfg.broadcast) "1" else "0")
                        put("ssid", encodedSsid)
                        put("cipherSuite", cfg.cipherSuite.ifEmpty { "2" })
                        put("key", if (cfg.authType == "0") "" else cfg.key)
                        put("authenticationType", cfg.authType)
                        put("method", "POST")
                        put("cmd", if (is5g) 211 else 2)
                        put("subcmd", cfg.subcmd)
                        if (is5g && cfg.subcmd == 0) {
                            put("wifiSames", if (cfg.wifiSames) "1" else "0")
                            if (cfg.wifiSames) {
                                val w24 = _configState.value.wifi24Basic
                                put("wifiOpen_24", if (w24.wifiOpen) "1" else "0")
                                put("broadcast_24", if (w24.broadcast) "1" else "0")
                            }
                        }
                        put("language", "EN")
                        put("sessionId", sid)
                    }
                }
                if (res.optBoolean("success")) {
                    _configState.update {
                        if (is5g) it.copy(wifi5Basic = cfg, wifiMsg = "5G Wi-Fi applied! Reconnecting briefly...")
                        else it.copy(wifi24Basic = cfg, wifiMsg = "2.4G Wi-Fi applied! Reconnecting briefly...")
                    }
                    delay(2000)
                    selectWifiSub(is5g, cfg.subcmd)
                } else {
                    _configState.update { it.copy(wifiMsg = "Save failed: ${res.optString("message")}") }
                }
            } catch (e: Exception) {
                _configState.update { it.copy(wifiMsg = "Error: ${e.message}") }
            } finally {
                _configState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun saveWifiAdvance(is5g: Boolean, cfg: WifiAdvanceConfig) {
        viewModelScope.launch {
            _configState.update { it.copy(isSaving = true, wifiMsg = "Applying ${if (is5g) "5G" else "2.4G"} Advance settings...") }
            try {
                val res = sendAuthedCgi { sid ->
                    JSONObject().apply {
                        put("wifiOpen", cfg.wifiOpen.ifEmpty { "1" })
                        put("wifiwmm", if (cfg.wmm) "1" else "0")
                        put("txPower", cfg.txPower)
                        put("channel", cfg.channel)
                        put("countryCode", cfg.countryCode.ifEmpty { "LK" })
                        put("wifiWorkMode", cfg.workMode)
                        put("bandWidth", cfg.bandwidth)
                        put("maxNum", cfg.maxNum.ifEmpty { "32" })
                        put("eliminateNum", cfg.eliminateNum.ifEmpty { "0" })
                        put("connectNum", cfg.connectNum.ifEmpty { "0" })
                        if (is5g) put("dfsSwitch", cfg.dfsSwitch.ifEmpty { "1" })
                        put("method", "POST")
                        put("cmd", if (is5g) 231 else 230)
                        put("language", "EN")
                        put("sessionId", sid)
                    }
                }
                if (res.optBoolean("success")) {
                    _configState.update {
                        if (is5g) it.copy(wifi5Adv = cfg, wifiMsg = "5G Advance settings saved!")
                        else it.copy(wifi24Adv = cfg, wifiMsg = "2.4G Advance settings saved!")
                    }
                } else {
                    _configState.update { it.copy(wifiMsg = "Save failed: ${res.optString("message")}") }
                }
            } catch (e: Exception) {
                _configState.update { it.copy(wifiMsg = "Error: ${e.message}") }
            } finally {
                _configState.update { it.copy(isSaving = false) }
            }
        }
    }

    /* ==================== Speed Limit Rules (CMD 25 / CMD 20) ==================== */

    fun saveSpeedLimitRule(
        ippro: String,
        ip: String,
        maxSpeed: String,
        remark: String,
        editIndex: Int = -1
    ) {
        val proto = ippro.trim().uppercase(Locale.US).ifEmpty { "IPV4" }
        val cleanIp = ip.trim()
        val spd = maxSpeed.trim().toIntOrNull()
        val cleanRemark = remark.trim()

        if (proto == "IPV4" && !isValidIpv4(cleanIp)) {
            _configState.update { it.copy(speedLimitMsg = "Enter a valid IPv4 address (e.g. 192.168.8.124).") }
            return
        }
        if (proto == "IPV6" && !isValidIpv6(cleanIp)) {
            _configState.update { it.copy(speedLimitMsg = "Enter a valid IPv6 address.") }
            return
        }
        if (spd == null || spd < 1) {
            _configState.update { it.copy(speedLimitMsg = "Enter a valid Max Speed in KB/s (min 1).") }
            return
        }

        val cur = _configState.value.speedLimitRules
        val dup = cur.indexOfFirst { it.ip.equals(cleanIp, ignoreCase = true) }
        if (dup != -1 && dup != editIndex) {
            _configState.update { it.copy(speedLimitMsg = "A speed limit rule for $cleanIp already exists.") }
            return
        }

        val next = if (editIndex in cur.indices) {
            val keepEnabled = cur[editIndex].enableRule
            cur.mapIndexed { i, r ->
                if (i == editIndex) SpeedLimitRule(cleanIp, spd.toString(), cleanRemark, proto, keepEnabled) else r
            }
        } else {
            cur + SpeedLimitRule(cleanIp, spd.toString(), cleanRemark, proto, true)
        }

        val msg = if (editIndex in cur.indices) {
            "Updated & applied speed limit for $cleanIp ($spd KB/s)."
        } else {
            "Added & applied speed limit for $cleanIp ($spd KB/s)."
        }
        postSpeedLimitRules(next, msg)
    }

    fun toggleSpeedLimitRule(index: Int, enabled: Boolean) {
        val cur = _configState.value.speedLimitRules
        if (index !in cur.indices) return
        val target = cur[index]
        val next = cur.mapIndexed { i, r -> if (i == index) r.copy(enableRule = enabled) else r }
        postSpeedLimitRules(next, "${if (enabled) "Enabled" else "Disabled"} speed limit for ${target.ip}.")
    }

    fun deleteSpeedLimitRule(index: Int) {
        val cur = _configState.value.speedLimitRules
        if (index !in cur.indices) return
        val target = cur[index]
        val next = cur.filterIndexed { i, _ -> i != index }
        postSpeedLimitRules(next, "Deleted speed limit rule for ${target.ip}.")
    }

    fun clearAllSpeedLimitRules() {
        postSpeedLimitRules(emptyList(), "Cleared & applied all speed limit rules.")
    }

    private fun postSpeedLimitRules(nextList: List<SpeedLimitRule>, successMsg: String) {
        viewModelScope.launch {
            _configState.update { it.copy(isSaving = true, speedLimitMsg = "Saving & applying speed limits...") }
            try {
                val arr = JSONArray().apply {
                    nextList.forEach { r ->
                        put(
                            JSONObject()
                                .put("ip", r.ip)
                                .put("maxSpeed", r.maxSpeed)
                                .put("remark", r.remark)
                                .put("ippro", r.ippro)
                                .put("enableRule", r.enableRule)
                        )
                    }
                }
                val saveRes = sendAuthedCgi { sid ->
                    JSONObject()
                        .put("cmd", 25)
                        .put("method", "POST")
                        .put("success", true)
                        .put("datas", arr)
                        .put("language", "EN")
                        .put("sessionId", sid)
                }
                if (!saveRes.optBoolean("success")) {
                    _configState.update { it.copy(speedLimitMsg = "Save failed: ${saveRes.optString("message")}") }
                    return@launch
                }

                val applyRes = sendAuthedCgi { sid ->
                    JSONObject()
                        .put("cmd", 20)
                        .put("method", "POST")
                        .put("language", "EN")
                        .put("sessionId", sid)
                }
                if (!applyRes.optBoolean("success")) {
                    _configState.update { it.copy(speedLimitMsg = "Apply failed: ${applyRes.optString("message")}") }
                    return@launch
                }

                _configState.update { it.copy(speedLimitRules = nextList, speedLimitMsg = successMsg) }
                delay(450)
                val fresh = runCatching {
                    sendAuthedCgi { sid ->
                        JSONObject().put("cmd", 25).put("method", "GET").put("getfun", true).put("language", "EN").put("sessionId", sid)
                    }
                }.getOrNull()
                if (fresh != null && fresh.optBoolean("success")) {
                    _configState.update { it.copy(speedLimitRules = parseSpeedLimits(fresh)) }
                }
            } catch (e: Exception) {
                _configState.update { it.copy(speedLimitMsg = "Error: ${e.message}") }
            } finally {
                _configState.update { it.copy(isSaving = false) }
            }
        }
    }

    /* ==================== IP Address Reservation (CMD 115) ==================== */

    fun saveIpReservation(ip: String, mac: String, editIndex: Int = -1) {
        val cleanIp = ip.trim()
        val cleanMac = normalizeMac(mac)

        if (!isValidIpv4(cleanIp)) {
            _configState.update { it.copy(resMsg = "Enter a valid IPv4 address (e.g. 192.168.8.124).") }
            return
        }
        if (!isValidMac(cleanMac)) {
            _configState.update { it.copy(resMsg = "Enter a valid MAC address (XX:XX:XX:XX:XX:XX).") }
            return
        }

        val cur = _configState.value.ipReservations
        val dupIp = cur.indexOfFirst { it.ip == cleanIp }
        if (dupIp != -1 && dupIp != editIndex) {
            _configState.update { it.copy(resMsg = "IP $cleanIp is already reserved.") }
            return
        }
        val dupMac = cur.indexOfFirst { it.mac.equals(cleanMac, ignoreCase = true) }
        if (dupMac != -1 && dupMac != editIndex) {
            _configState.update { it.copy(resMsg = "MAC $cleanMac is already reserved.") }
            return
        }

        val next = if (editIndex in cur.indices) {
            cur.mapIndexed { i, item -> if (i == editIndex) IpReservationEntry(cleanMac, cleanIp) else item }
        } else {
            cur + IpReservationEntry(cleanMac, cleanIp)
        }
        val msg = if (editIndex in cur.indices) {
            "Updated reservation: $cleanIp ↔ $cleanMac"
        } else {
            "Added reservation: $cleanIp ↔ $cleanMac"
        }
        postIpReservations(next, msg)
    }

    fun deleteIpReservation(index: Int) {
        val cur = _configState.value.ipReservations
        if (index !in cur.indices) return
        val target = cur[index]
        val next = cur.filterIndexed { i, _ -> i != index }
        postIpReservations(next, "Deleted reservation ${target.ip} (${target.mac}).")
    }

    fun deleteAllIpReservations() {
        postIpReservations(emptyList(), "Deleted all static IP reservations.")
    }

    private fun postIpReservations(nextList: List<IpReservationEntry>, successMsg: String) {
        viewModelScope.launch {
            _configState.update { it.copy(isSaving = true, resMsg = "Saving IP reservations...") }
            try {
                val arr = JSONArray().apply {
                    nextList.forEach { r ->
                        put(JSONObject().put("ip", r.ip).put("mac", r.mac))
                    }
                }
                val res = sendAuthedCgi { sid ->
                    JSONObject()
                        .put("datas", arr)
                        .put("method", "POST")
                        .put("success", true)
                        .put("cmd", 115)
                        .put("language", "EN")
                        .put("sessionId", sid)
                }
                if (!res.optBoolean("success")) {
                    _configState.update { it.copy(resMsg = "Save failed: ${res.optString("message")}") }
                    return@launch
                }

                _configState.update { it.copy(ipReservations = nextList, resMsg = successMsg) }
                delay(400)
                val fresh = runCatching {
                    sendAuthedCgi { sid ->
                        JSONObject().put("cmd", 115).put("method", "GET").put("language", "EN").put("sessionId", sid)
                    }
                }.getOrNull()
                if (fresh != null && fresh.optBoolean("success")) {
                    _configState.update { it.copy(ipReservations = parseReservations(fresh)) }
                }
            } catch (e: Exception) {
                _configState.update { it.copy(resMsg = "Error: ${e.message}") }
            } finally {
                _configState.update { it.copy(isSaving = false) }
            }
        }
    }

    /* ==================== APN & DHCP/DNS ==================== */

    fun saveApnMain(cfg: ApnMainConfig) {
        val mtu = cfg.mtu.toIntOrNull()
        val minMtu = if (cfg.pdpType == "IPV6") 1280 else 576
        if (mtu == null || mtu !in minMtu..1500) {
            _configState.update { it.copy(apnMsg = "MTU must be between $minMtu and 1500.") }
            return
        }
        viewModelScope.launch {
            _configState.update { it.copy(isSaving = true, apnMsg = "Saving Main APN config...") }
            try {
                val res = sendAuthedCgi { sid ->
                    JSONObject()
                        .put("selectType", cfg.pdpType)
                        .put("apnMTU", mtu.toString())
                        .put("apnNatName", if (cfg.natEnabled) "1" else "0")
                        .put("method", "POST")
                        .put("subcmd", 3)
                        .put("cmd", 213)
                        .put("language", "EN")
                        .put("sessionId", sid)
                }
                if (res.optBoolean("success")) {
                    _configState.update { it.copy(apnMain = cfg, apnMsg = "Main APN settings saved!") }
                } else {
                    _configState.update { it.copy(apnMsg = "Failed: ${res.optString("message")}") }
                }
            } catch (e: Exception) {
                _configState.update { it.copy(apnMsg = "Error: ${e.message}") }
            } finally {
                _configState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun setDefaultApn(index: Int) {
        val cur = _configState.value.apnProfiles
        if (index !in cur.indices) return
        val next = cur.mapIndexed { i, p -> p.copy(defaultFlag = i == index) }
        postApnProfiles(next, "Switched default APN to \"${cur[index].name}\".")
    }

    fun addCustomApn(name: String, apnName: String) {
        val cleanName = name.trim()
        val cleanApn = apnName.trim()
        if (cleanName.isEmpty() || cleanApn.isEmpty()) {
            _configState.update { it.copy(apnMsg = "Enter both Profile Name and APN.") }
            return
        }
        val next = _configState.value.apnProfiles + ApnProfile(false, true, cleanName, cleanApn)
        postApnProfiles(next, "Added custom APN \"$cleanName\".")
    }

    fun deleteCustomApn(index: Int) {
        val cur = _configState.value.apnProfiles
        if (index !in cur.indices) return
        val next = cur.filterIndexed { i, _ -> i != index }
        postApnProfiles(next, "Deleted APN \"${cur[index].name}\".")
    }

    private fun postApnProfiles(nextList: List<ApnProfile>, successMsg: String) {
        viewModelScope.launch {
            _configState.update { it.copy(isSaving = true, apnMsg = "Updating APN profiles...") }
            try {
                val arr = JSONArray().apply {
                    nextList.forEach { p ->
                        put(
                            JSONObject()
                                .put("default_flag", if (p.defaultFlag) "1" else "0")
                                .put("edit_flag", if (p.editFlag) "1" else "0")
                                .put("name", p.name)
                                .put("apnName", p.apnName)
                        )
                    }
                }
                val res = sendAuthedCgi { sid ->
                    JSONObject()
                        .put("method", "POST")
                        .put("cmd", 248)
                        .put("apn_list", arr)
                        .put("language", "EN")
                        .put("sessionId", sid)
                }
                if (res.optBoolean("success")) {
                    _configState.update { it.copy(apnProfiles = nextList, apnMsg = successMsg) }
                } else {
                    _configState.update { it.copy(apnMsg = "Update failed: ${res.optString("message")}") }
                }
            } catch (e: Exception) {
                _configState.update { it.copy(apnMsg = "Error: ${e.message}") }
            } finally {
                _configState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun resetApnProfiles() {
        viewModelScope.launch {
            _configState.update { it.copy(isSaving = true, apnMsg = "Resetting APN profiles...") }
            try {
                val res = sendAuthedCgi { sid ->
                    JSONObject()
                        .put("method", "POST")
                        .put("cmd", 248)
                        .put("apn_reset", "1")
                        .put("language", "EN")
                        .put("sessionId", sid)
                }
                if (res.optBoolean("success")) {
                    _configState.update { it.copy(apnMsg = "APN profiles reset to default!") }
                    delay(2000)
                    loadAllNetworkConfigs()
                } else {
                    _configState.update { it.copy(apnMsg = "Reset failed: ${res.optString("message")}") }
                }
            } catch (e: Exception) {
                _configState.update { it.copy(apnMsg = "Error: ${e.message}") }
            } finally {
                _configState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun saveDhcpDns(cfg: DhcpDnsConfig) {
        if (!isValidIpv4(cfg.lanIp) || !isValidIpv4(cfg.netMask)) {
            _configState.update { it.copy(dhcpMsg = "Enter valid LAN IP and Subnet Mask.") }
            return
        }
        if (!isValidIpv4(cfg.ipBegin) || !isValidIpv4(cfg.ipEnd)) {
            _configState.update { it.copy(dhcpMsg = "Enter valid Begin and End pool IPs.") }
            return
        }
        if (cfg.mainDns.isNotBlank() && !isValidIpv4(cfg.mainDns)) {
            _configState.update { it.copy(dhcpMsg = "Primary DNS must be a valid IPv4.") }
            return
        }
        if (cfg.viceDns.isNotBlank() && !isValidIpv4(cfg.viceDns)) {
            _configState.update { it.copy(dhcpMsg = "Secondary DNS must be a valid IPv4.") }
            return
        }
        val hrs = cfg.leaseHours.toIntOrNull()?.coerceIn(1, 168) ?: 24

        viewModelScope.launch {
            _configState.update { it.copy(isSaving = true, dhcpMsg = "Saving DHCP & DNS settings...") }
            try {
                val res = sendAuthedCgi { sid ->
                    JSONObject()
                        .put("lanIp", cfg.lanIp.trim())
                        .put("netMask", cfg.netMask.trim())
                        .put("dhcpServer", if (cfg.dhcpServer) "1" else "0")
                        .put("main_dns", cfg.mainDns.trim())
                        .put("vice_dns", cfg.viceDns.trim())
                        .put("ipBegin", cfg.ipBegin.trim())
                        .put("ipEnd", cfg.ipEnd.trim())
                        .put("expireTime", "${hrs}h")
                        .put("method", "POST")
                        .put("cmd", 3)
                        .put("language", "EN")
                        .put("sessionId", sid)
                }
                if (res.optBoolean("success")) {
                    _configState.update { it.copy(dhcpDns = cfg.copy(leaseHours = hrs.toString()), dhcpMsg = "DHCP & DNS settings applied!") }
                } else {
                    _configState.update { it.copy(dhcpMsg = "Save failed: ${res.optString("message")}") }
                }
            } catch (e: Exception) {
                _configState.update { it.copy(dhcpMsg = "Error: ${e.message}") }
            } finally {
                _configState.update { it.copy(isSaving = false) }
            }
        }
    }

    /* ==================== Band Lock & Reboot ==================== */

    fun toggleBand4gSwitch(enabled: Boolean) = _routerState.update { it.copy(band4gEnabled = enabled) }

    fun toggleBandSelection(band: Int) {
        _routerState.update { cur ->
            val next = cur.selectedBands.toMutableSet()
            if (next.contains(band)) next.remove(band) else next.add(band)
            cur.copy(selectedBands = next)
        }
    }

    fun currentBandHexMask(): String {
        val st = _routerState.value
        return if (!st.band4gEnabled) "AUTO" else bandsToHexMask(st.selectedBands).ifEmpty { "-" }
    }

    fun saveBandLock() {
        val st = _routerState.value
        if (st.band4gEnabled && st.selectedBands.isEmpty()) {
            _routerState.update { it.copy(bandActionMsg = "Select at least 1 LTE band.") }
            return
        }
        val mask = if (st.band4gEnabled) bandsToHexMask(st.selectedBands) else st.latestBand4gMask.ifEmpty { "81" }

        viewModelScope.launch {
            _routerState.update { it.copy(bandActionMsg = "Applying band lock...") }
            try {
                val res = sendAuthedCgi { sid ->
                    JSONObject()
                        .put("method", "POST")
                        .put("cmd", 161)
                        .put("band3gRadio", st.band3gSwitch)
                        .put("band4gRadio", if (st.band4gEnabled) "1" else "0")
                        .put("lock3gBand", st.band3gMask)
                        .put("lock4gBand", mask)
                        .put("language", "EN")
                        .put("sessionId", sid)
                }
                if (res.optBoolean("success", false)) {
                    val msg = if (st.band4gEnabled) {
                        "Locked to B${st.selectedBands.sorted().joinToString(", B")} (Mask: $mask)"
                    } else {
                        "4G Band Lock disabled (Auto)"
                    }
                    _routerState.update { it.copy(bandUiInitialized = false, bandActionMsg = msg) }
                    delay(1200)
                    updateRouterDashboard(forceReLogin = false)
                } else {
                    _routerState.update { it.copy(bandActionMsg = "Failed: ${res.optString("message", "Unknown")}") }
                }
            } catch (e: Exception) {
                _routerState.update { it.copy(bandActionMsg = "Error: ${e.message}") }
            }
        }
    }

    fun rebootRouter() {
        viewModelScope.launch {
            _routerState.update { it.copy(statusText = "Rebooting...", bandActionMsg = "Sending reboot command...") }
            try {
                sendAuthedCgi { sid ->
                    JSONObject().put("cmd", 6).put("rebootType", 1).put("method", "POST").put("language", "EN").put("sessionId", sid)
                }
                _routerState.update { it.copy(bandActionMsg = "Reboot sent! Router will restart in ~60-90s.") }
            } catch (_: Exception) {
                _routerState.update { it.copy(bandActionMsg = "Reboot triggered (router restarting).") }
            }
        }
    }

    /* ==================== Wi-Fi Clients & MAC Blacklist (CMD 278) ==================== */

    fun syncBlacklist() {
        viewModelScope.launch {
            _routerState.update { it.copy(clientActionMsg = "Syncing blacklist...") }
            try {
                val r24 = sendAuthedCgi { sid -> JSONObject().put("cmd", 278).put("method", "GET").put("subcmd", "1").put("language", "EN").put("sessionId", sid) }
                val r5 = sendAuthedCgi { sid -> JSONObject().put("cmd", 278).put("method", "GET").put("subcmd", "0").put("language", "EN").put("sessionId", sid) }
                if (r24.optBoolean("success", false)) macState["1"] = parseMacFilter(r24)
                if (r5.optBoolean("success", false)) macState["0"] = parseMacFilter(r5)
                _routerState.update {
                    it.copy(
                        filter24Mode = macState["1"]?.macfilter ?: "close",
                        filter5Mode = macState["0"]?.macfilter ?: "close",
                        blockedEntries = buildBlockedEntries(),
                        clientActionMsg = "Blacklist synced."
                    )
                }
            } catch (e: Exception) {
                _routerState.update { it.copy(clientActionMsg = "Sync failed: ${e.message}") }
            }
        }
    }

    fun blockDevice(mac: String, remark: String, subcmd: String) {
        val upperMac = normalizeMac(mac)
        val band = if (subcmd == "0") "5G" else "2.4G"
        if (!isValidMac(upperMac)) {
            _routerState.update { it.copy(clientActionMsg = "Invalid MAC format (XX:XX:XX:XX:XX:XX)") }
            return
        }

        viewModelScope.launch {
            _routerState.update { it.copy(clientActionMsg = "Blocking $upperMac on $band...") }
            try {
                val latest = sendAuthedCgi { sid -> JSONObject().put("cmd", 278).put("method", "GET").put("subcmd", subcmd).put("language", "EN").put("sessionId", sid) }
                if (latest.optBoolean("success", false)) macState[subcmd] = parseMacFilter(latest)

                val currentList = macState[subcmd]?.maclist.orEmpty().toMutableList()
                val cleanRemark = if (remark == "*") "" else remark.trim()
                if (currentList.none { it.first == upperMac }) currentList.add(upperMac to cleanRemark)

                val macArr = JSONArray().apply {
                    currentList.forEach { (m, r) -> put(JSONObject().put("mac", m).put("remarks", r)) }
                }
                val res = sendAuthedCgi { sid ->
                    JSONObject()
                        .put("method", "POST").put("cmd", 278).put("subcmd", subcmd).put("success", true)
                        .put("datas", JSONObject().put("macfilter", "deny").put("maclist", macArr))
                        .put("language", "EN").put("sessionId", sid)
                }

                if (res.optBoolean("success", false)) {
                    macState[subcmd] = MacFilterBandState("deny", currentList)
                    _routerState.update {
                        it.copy(
                            filter24Mode = macState["1"]?.macfilter ?: "close",
                            filter5Mode = macState["0"]?.macfilter ?: "close",
                            blockedEntries = buildBlockedEntries(),
                            clientActionMsg = "Blocked $upperMac on $band."
                        )
                    }
                } else {
                    _routerState.update { it.copy(clientActionMsg = "Block failed: ${res.optString("message")}") }
                }
            } catch (e: Exception) {
                _routerState.update { it.copy(clientActionMsg = "Block error: ${e.message}") }
            }
        }
    }

    fun unblockDevice(mac: String, subcmd: String) {
        val upperMac = normalizeMac(mac)
        val band = if (subcmd == "0") "5G" else "2.4G"
        viewModelScope.launch {
            _routerState.update { it.copy(clientActionMsg = "Unblocking $upperMac on $band...") }
            try {
                val latest = sendAuthedCgi { sid -> JSONObject().put("cmd", 278).put("method", "GET").put("subcmd", subcmd).put("language", "EN").put("sessionId", sid) }
                if (latest.optBoolean("success", false)) macState[subcmd] = parseMacFilter(latest)

                val nextList = macState[subcmd]?.maclist.orEmpty().filter { it.first != upperMac }
                val nextMode = if (nextList.isNotEmpty()) "deny" else "close"
                val macArr = JSONArray().apply {
                    nextList.forEach { (m, r) -> put(JSONObject().put("mac", m).put("remarks", r)) }
                }
                val res = sendAuthedCgi { sid ->
                    JSONObject()
                        .put("method", "POST").put("cmd", 278).put("subcmd", subcmd).put("success", true)
                        .put("datas", JSONObject().put("macfilter", nextMode).put("maclist", macArr))
                        .put("language", "EN").put("sessionId", sid)
                }
                if (res.optBoolean("success", false)) {
                    macState[subcmd] = MacFilterBandState(nextMode, nextList)
                    _routerState.update {
                        it.copy(
                            filter24Mode = macState["1"]?.macfilter ?: "close",
                            filter5Mode = macState["0"]?.macfilter ?: "close",
                            blockedEntries = buildBlockedEntries(),
                            clientActionMsg = "Unblocked $upperMac on $band."
                        )
                    }
                } else {
                    _routerState.update { it.copy(clientActionMsg = "Unblock failed: ${res.optString("message")}") }
                }
            } catch (e: Exception) {
                _routerState.update { it.copy(clientActionMsg = "Unblock error: ${e.message}") }
            }
        }
    }

    /* ==================== SMS Center (CMD 12, 13, 14, 16) ==================== */

    fun fetchSmsSettings() {
        viewModelScope.launch {
            runCatching {
                val res = sendAuthedCgi { sid -> JSONObject().put("cmd", 16).put("method", "GET").put("language", "EN").put("sessionId", sid) }
                if (res.optBoolean("success", false)) {
                    smsSettingsLoaded = true
                    _routerState.update {
                        it.copy(
                            smsSmsc = res.optString("dmCsca", "-"),
                            smsMaxSize = res.optString("maxSize").toIntOrNull() ?: 500,
                            smsMaxLen = res.optString("maxLen").toIntOrNull() ?: 640
                        )
                    }
                }
            }
        }
    }

    fun fetchSmsBox(isOutbox: Boolean, pageOverride: Int? = null) {
        viewModelScope.launch {
            val page = pageOverride ?: if (isOutbox) _routerState.value.smsOutboxPage else _routerState.value.smsInboxPage
            try {
                val res = sendAuthedCgi { sid ->
                    JSONObject().put("cmd", 12).put("page_num", page).put("subcmd", if (isOutbox) 1 else 0).put("method", "GET").put("language", "EN").put("sessionId", sid)
                }
                if (res.optBoolean("success", false)) {
                    val items = parseSmsList(res.optString("sms_list"))
                    val total = res.optString("sms_total").toIntOrNull() ?: 0
                    _routerState.update { cur ->
                        if (isOutbox) cur.copy(smsOutboxPage = page, smsOutboxTotal = total, smsOutbox = items)
                        else cur.copy(
                            smsInboxPage = page,
                            smsInboxTotal = total,
                            smsUnread = res.optString("sms_unread").toIntOrNull() ?: cur.smsUnread,
                            smsInbox = items
                        )
                    }
                }
            } catch (e: Exception) {
                _routerState.update { it.copy(smsActionMsg = "SMS load error: ${e.message}") }
            }
        }
    }

    fun markSmsRead(index: String) {
        viewModelScope.launch {
            _routerState.update { it.copy(smsActionMsg = if (index == "READ ALL") "Marking all read..." else "Marking read...") }
            try {
                val res = sendAuthedCgi { sid -> JSONObject().put("cmd", 12).put("method", "POST").put("index", index).put("language", "EN").put("sessionId", sid) }
                if (res.optBoolean("success", false)) {
                    _routerState.update { it.copy(smsActionMsg = if (index == "READ ALL") "All marked as read." else "Marked as read.") }
                    fetchSmsBox(isOutbox = false)
                }
            } catch (e: Exception) {
                _routerState.update { it.copy(smsActionMsg = "Error: ${e.message}") }
            }
        }
    }

    fun deleteSms(index: String, isOutbox: Boolean) {
        viewModelScope.launch {
            _routerState.update { it.copy(smsActionMsg = if (index == "DELETE ALL") "Clearing box..." else "Deleting SMS...") }
            try {
                val res = sendAuthedCgi { sid ->
                    JSONObject().put("cmd", 14).put("method", "POST").put("index", index).put("subcmd", if (isOutbox) 1 else 0).put("language", "EN").put("sessionId", sid)
                }
                if (res.optBoolean("success", false)) {
                    _routerState.update { it.copy(smsActionMsg = if (index == "DELETE ALL") "Cleared." else "SMS deleted.") }
                    fetchSmsBox(isOutbox = isOutbox, pageOverride = if (index == "DELETE ALL") 1 else null)
                }
            } catch (e: Exception) {
                _routerState.update { it.copy(smsActionMsg = "Delete error: ${e.message}") }
            }
        }
    }

    fun sendSms(phoneNo: String, content: String, onSuccess: () -> Unit) {
        val cleanPhone = phoneNo.trim()
        if (cleanPhone.isEmpty() || content.isBlank()) {
            _routerState.update { it.copy(smsActionMsg = "Enter phone number and message.") }
            return
        }
        viewModelScope.launch {
            _routerState.update { it.copy(isSendingSms = true, smsActionMsg = "Sending SMS to $cleanPhone...") }
            try {
                val encoded = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                val res = sendAuthedCgi { sid ->
                    JSONObject().put("cmd", 13).put("method", "POST").put("phoneNo", cleanPhone).put("content", encoded).put("language", "EN").put("sessionId", sid)
                }
                if (res.optBoolean("success", false)) {
                    _routerState.update { it.copy(smsActionMsg = "SMS sent to $cleanPhone!") }
                    onSuccess()
                    fetchSmsBox(isOutbox = true, pageOverride = 1)
                } else {
                    _routerState.update { it.copy(smsActionMsg = "Send failed: ${res.optString("message")}") }
                }
            } catch (e: Exception) {
                _routerState.update { it.copy(smsActionMsg = "Send error: ${e.message}") }
            } finally {
                _routerState.update { it.copy(isSendingSms = false) }
            }
        }
    }

    /* ==================== V2Ray Control (Port 90) ==================== */

    private fun startV2RayPolling() {
        v2rayPollJob?.cancel()
        v2rayPollJob = viewModelScope.launch {
            fetchV2RayProfiles()
            fetchV2RayIp()
            while (isActive) {
                fetchV2RayStatus()
                delay(3000L)
            }
        }
    }

    fun refreshV2RayAll() {
        viewModelScope.launch {
            fetchV2RayStatus()
            fetchV2RayProfiles()
            fetchV2RayIp()
        }
    }

    private fun appendV2Log(message: String, type: String = "info") {
        val entry = V2RayLogEntry(timeFmt.format(Date()), message, type)
        _v2rayState.update { cur -> cur.copy(logs = (cur.logs + entry).takeLast(40)) }
    }

    private suspend fun fetchV2RayStatus() {
        if (isPollingV2Ray) return
        isPollingV2Ray = true
        try {
            val st = api.v2rayGetJson("status")
            val xray = st.optString("xray", "stopped")
            val tun2socks = st.optString("tun2socks", "stopped")
            val tun0 = st.optString("tun0", "down")
            val watchdog = st.optString("watchdog", "stopped")
            val udpOn = st.optString("udp") == "1" || st.optInt("udp", 0) == 1
            val autoOn = st.optString("autostart") == "1" || st.optInt("autostart", 0) == 1
            val runtime = st.optString("runtime", "0")

            val xrayUp = xray == "running"
            val tunUp = tun2socks == "running"
            val (pillText, pillType) = when {
                xrayUp && (tunUp || !udpOn) -> "Connected · ${if (runtime != "0" && runtime.isNotEmpty()) runtime else "Active"}" to "live"
                xrayUp -> "Xray Running · Tunnel Off" to "neutral"
                else -> "Stopped" to "err"
            }

            _v2rayState.update { cur ->
                cur.copy(
                    isOnline = true,
                    statusPillText = pillText,
                    statusPillType = pillType,
                    xray = xray,
                    tun2socks = tun2socks,
                    tun0 = tun0,
                    watchdog = watchdog,
                    runtime = if (runtime == "0" || runtime.isEmpty()) "0s" else runtime,
                    protocol = st.optString("protocol", "-").uppercase(Locale.US),
                    network = st.optString("network", "-").uppercase(Locale.US),
                    server = st.optString("server", "-"),
                    udpEnabled = if (cur.isBusy) cur.udpEnabled else udpOn,
                    autoStartEnabled = if (cur.isBusy) cur.autoStartEnabled else autoOn
                )
            }
        } catch (_: Exception) {
            _v2rayState.update { it.copy(isOnline = false, statusPillText = "Port 90 Offline", statusPillType = "err") }
        } finally {
            isPollingV2Ray = false
        }
    }

    fun fetchV2RayIp() {
        viewModelScope.launch {
            _v2rayState.update { it.copy(publicIp = "Checking...") }
            try {
                val data = api.v2rayGetJson("ip")
                val ip = data.optString("ip", "-")
                val country = data.optString("country", "")
                val code = data.optString("country_code", "")
                val cText = if (country.isNotEmpty()) "$country${if (code.isNotEmpty()) " ($code)" else ""}" else "-"
                _v2rayState.update { it.copy(publicIp = ip, countryText = cText) }
            } catch (_: Exception) {
                _v2rayState.update { it.copy(publicIp = "Failed", countryText = "-") }
            }
        }
    }

    fun runV2RayPing() {
        if (_v2rayState.value.isBusy) return
        viewModelScope.launch {
            _v2rayState.update { it.copy(isBusy = true, busyLabel = "Pinging...") }
            try {
                val data = api.v2rayGetJson("ping")
                val raw = data.optString("ping", "-")
                val ms = Regex("\\d+").find(raw)?.value?.toIntOrNull()
                _v2rayState.update { cur ->
                    cur.copy(
                        pingText = raw,
                        pingMs = ms,
                        pingHistory = if (ms != null) (cur.pingHistory + ms).takeLast(20) else cur.pingHistory
                    )
                }
                appendV2Log("Ping result: $raw", "info")
            } catch (e: Exception) {
                _v2rayState.update { it.copy(pingText = "Timeout", pingMs = null) }
                appendV2Log("Ping failed: ${e.message}", "err")
            } finally {
                _v2rayState.update { it.copy(isBusy = false, busyLabel = "Ready") }
            }
        }
    }

    fun fetchV2RayProfiles() {
        viewModelScope.launch {
            try {
                val data = api.v2rayGetJson("profile_list")
                val arr = data.optJSONArray("profiles") ?: JSONArray()
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            V2RayProfile(
                                id = o.optString("id"),
                                name = o.optString("name").ifEmpty { o.optString("id") },
                                protocol = o.optString("protocol", "-"),
                                server = o.optString("server", "-"),
                                network = o.optString("network", "-"),
                                security = o.optString("security", "none"),
                                current = o.optString("current") == "1" || o.optInt("current", 0) == 1
                            )
                        )
                    }
                }
                _v2rayState.update { it.copy(profiles = list) }
            } catch (e: Exception) {
                appendV2Log("Profile list error: ${e.message}", "err")
            }
        }
    }

    fun runV2RayServiceAction(action: String, label: String) {
        if (_v2rayState.value.isBusy) return
        viewModelScope.launch {
            _v2rayState.update { it.copy(isBusy = true, busyLabel = "$label...") }
            appendV2Log("Sending \"$action\" command...", "info")
            try {
                val msg = api.v2rayGetText(action)
                val isErr = msg.uppercase(Locale.US).startsWith("ERROR")
                appendV2Log(msg.ifEmpty { "$label completed." }, if (isErr) "err" else "ok")
                fetchV2RayStatus()
                if (action == "start" || action == "restart") {
                    delay(2000)
                    fetchV2RayIp()
                }
            } catch (e: Exception) {
                appendV2Log("$label failed: ${e.message}", "err")
            } finally {
                _v2rayState.update { it.copy(isBusy = false, busyLabel = "Ready") }
            }
        }
    }

    fun toggleV2RayUdp(enable: Boolean) {
        if (_v2rayState.value.isBusy) return
        viewModelScope.launch {
            _v2rayState.update { it.copy(isBusy = true, busyLabel = "Updating UDP...", udpEnabled = enable) }
            appendV2Log("${if (enable) "Enabling" else "Disabling"} UDP routes...", "info")
            try {
                val msg = api.v2rayGetText(if (enable) "udp_on" else "udp_off")
                appendV2Log(msg.ifEmpty { "UDP updated." }, if (msg.uppercase(Locale.US).startsWith("ERROR")) "err" else "ok")
                fetchV2RayStatus()
                delay(2200)
                fetchV2RayIp()
            } catch (e: Exception) {
                appendV2Log("UDP toggle failed: ${e.message}", "err")
                _v2rayState.update { it.copy(udpEnabled = !enable) }
            } finally {
                _v2rayState.update { it.copy(isBusy = false, busyLabel = "Ready") }
            }
        }
    }

    fun toggleV2RayAutoStart(enable: Boolean) {
        if (_v2rayState.value.isBusy) return
        viewModelScope.launch {
            _v2rayState.update { it.copy(isBusy = true, busyLabel = "Saving...", autoStartEnabled = enable) }
            try {
                val msg = api.v2rayGetText(if (enable) "autostart_on" else "autostart_off")
                appendV2Log(msg.ifEmpty { "Autostart updated." }, if (msg.uppercase(Locale.US).startsWith("ERROR")) "err" else "ok")
                fetchV2RayStatus()
            } catch (e: Exception) {
                appendV2Log("Autostart error: ${e.message}", "err")
                _v2rayState.update { it.copy(autoStartEnabled = !enable) }
            } finally {
                _v2rayState.update { it.copy(isBusy = false, busyLabel = "Ready") }
            }
        }
    }

    fun activateV2RayProfile(profile: V2RayProfile) {
        if (_v2rayState.value.isBusy) return
        viewModelScope.launch {
            _v2rayState.update { it.copy(isBusy = true, busyLabel = "Switching...") }
            appendV2Log("Activating \"${profile.name}\"...", "info")
            try {
                val msg = api.v2rayGetText("profile_select", mapOf("id" to profile.id))
                appendV2Log(msg.ifEmpty { "Activated ${profile.name}" }, if (msg.uppercase(Locale.US).startsWith("ERROR")) "err" else "ok")
                fetchV2RayStatus()
                fetchV2RayProfiles()
                delay(2200)
                fetchV2RayIp()
            } catch (e: Exception) {
                appendV2Log("Switch failed: ${e.message}", "err")
            } finally {
                _v2rayState.update { it.copy(isBusy = false, busyLabel = "Ready") }
            }
        }
    }

    fun deleteV2RayProfile(profile: V2RayProfile) {
        if (_v2rayState.value.isBusy) return
        viewModelScope.launch {
            _v2rayState.update { it.copy(isBusy = true, busyLabel = "Deleting...") }
            appendV2Log("Deleting \"${profile.name}\"...", "info")
            try {
                val msg = api.v2rayGetText("profile_delete", mapOf("id" to profile.id))
                appendV2Log(msg.ifEmpty { "Deleted ${profile.name}" }, if (msg.uppercase(Locale.US).startsWith("ERROR")) "err" else "ok")
                fetchV2RayProfiles()
            } catch (e: Exception) {
                appendV2Log("Delete failed: ${e.message}", "err")
            } finally {
                _v2rayState.update { it.copy(isBusy = false, busyLabel = "Ready") }
            }
        }
    }

    fun importV2RayLink(name: String, link: String, onSuccess: () -> Unit) {
        if (_v2rayState.value.isBusy) return
        val cleanLink = link.trim()
        val cleanName = name.trim()
        if (!Regex("^(vless|vmess|trojan)://", RegexOption.IGNORE_CASE).containsMatchIn(cleanLink)) {
            appendV2Log("Invalid link: must start with vless://, vmess://, or trojan://", "err")
            return
        }
        if (cleanName.isEmpty()) {
            appendV2Log("Please enter a Profile Name.", "err")
            return
        }
        viewModelScope.launch {
            _v2rayState.update { it.copy(isBusy = true, busyLabel = "Importing...") }
            appendV2Log("Importing profile \"$cleanName\"...", "info")
            try {
                val msg = api.v2rayApplyLink(cleanName, cleanLink)
                val isErr = msg.uppercase(Locale.US).startsWith("ERROR")
                appendV2Log(msg.ifEmpty { "Imported $cleanName" }, if (isErr) "err" else "ok")
                if (!isErr) onSuccess()
                fetchV2RayStatus()
                fetchV2RayProfiles()
                delay(2400)
                fetchV2RayIp()
            } catch (e: Exception) {
                appendV2Log("Import failed: ${e.message}", "err")
            } finally {
                _v2rayState.update { it.copy(isBusy = false, busyLabel = "Ready") }
            }
        }
    }

    /* ==================== Parsing & Validation Helpers ==================== */

    private fun parseKbInt(str: String): Int =
        Regex("[\\d]+").find(str)?.value?.toIntOrNull() ?: 0

    private fun isValidIpv4(ip: String): Boolean =
        Regex("^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$")
            .matches(ip.trim())

    private fun isValidIpv6(ip: String): Boolean {
        val s = ip.trim()
        return s.contains(":") && Regex("^[0-9a-fA-F:]+$").matches(s)
    }

    private fun normalizeMac(raw: String): String {
        val s = raw.trim().uppercase(Locale.US).replace("-", ":")
        if (Regex("^[0-9A-F]{12}$").matches(s)) return s.chunked(2).joinToString(":")
        return s
    }

    private fun isValidMac(mac: String): Boolean =
        Regex("^([0-9A-F]{2}:){5}[0-9A-F]{2}$").matches(mac)

    private fun decodeBase64Utf8(b64: String): String {
        if (b64.isBlank()) return ""
        return runCatching {
            String(Base64.decode(b64.trim(), Base64.DEFAULT), Charsets.UTF_8)
        }.getOrDefault(b64)
    }

    private fun formatMac(raw: String): String {
        val s = normalizeMac(raw)
        return s.ifEmpty { "-" }
    }

    private fun parseWifiBasic(sub: Int, d: JSONObject, is5g: Boolean): WifiBasicConfig = WifiBasicConfig(
        subcmd = sub,
        wifiOpen = d.optString("wifiOpen") == "1",
        broadcast = d.optString("broadcast") == "1",
        ssid = decodeBase64Utf8(d.optString("ssid")),
        authType = d.optString("authenticationType", "2").ifEmpty { "2" },
        cipherSuite = d.optString("cipherSuite", "2").ifEmpty { "2" },
        key = d.optString("key", ""),
        wifiSames = d.optString("wifiSames") == "1",
        activeChannel = (if (is5g) d.optString("wifi5Channel") else d.optString("wifi24Channel")).trim().ifEmpty { "-" },
        wifiMac = formatMac(d.optString("wifimac"))
    )

    private fun parseWifiAdvance(d: JSONObject, is5g: Boolean): WifiAdvanceConfig = WifiAdvanceConfig(
        wifiOpen = d.optString("wifiOpen", "1").ifEmpty { "1" },
        wmm = d.optString("wifiwmm") == "1",
        txPower = d.optString("txPower", "100").ifEmpty { "100" },
        countryCode = d.optString("countryCode", "LK").ifEmpty { "LK" },
        channel = d.optString("channel", "0").ifEmpty { "0" },
        workMode = d.optString("wifiWorkMode", if (is5g) "13" else "6"),
        bandwidth = d.optString("bandWidth", if (is5g) "3" else "0"),
        maxNum = d.optString("maxNum", "32").ifEmpty { "32" },
        connectNum = d.optString("connectNum", "0").ifEmpty { "0" },
        eliminateNum = d.optString("eliminateNum", "0").ifEmpty { "0" },
        dfsSwitch = d.optString("dfsSwitch", "1").ifEmpty { "1" }
    )

    private fun parseApnProfiles(d: JSONObject): List<ApnProfile> {
        val arr = d.optJSONArray("apn_list") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    ApnProfile(
                        defaultFlag = o.optString("default_flag") == "1",
                        editFlag = o.optString("edit_flag") == "1",
                        name = o.optString("name", "-"),
                        apnName = o.optString("apnName", "")
                    )
                )
            }
        }
    }

    private fun parseDhcpPool(subcmd: Int, title: String, d: JSONObject): DhcpPoolInfo? {
        if (!d.optBoolean("success")) return null
        return DhcpPoolInfo(
            subcmd = subcmd,
            title = title,
            iface = d.optString("lan_real_iface", "br$subcmd"),
            enabled = d.optString("lan_dhcp_enable") == "1",
            lanIp = d.optString("lan_ip", "-"),
            netmask = d.optString("lan_netmask", "-"),
            startIp = d.optString("dhcp_start_ip", "-"),
            endIp = d.optString("dhcp_end_ip", "-"),
            mac = formatMac(d.optString("lan_mac"))
        )
    }

    private fun parseDhcpLeases(d: JSONObject): List<DhcpLeaseEntry> {
        val arr = d.optJSONArray("dhcp_list_info") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val expSec = o.optString("expires").toLongOrNull() ?: 0L
                val expStr = if (expSec > 0L) leaseDateFmt.format(Date(expSec * 1000L)) else "-"
                add(
                    DhcpLeaseEntry(
                        hostname = o.optString("hostname", "Unknown").ifEmpty { "Unknown" },
                        ip = o.optString("ip", "-"),
                        mac = formatMac(o.optString("mac")),
                        iface = o.optString("interface", "-"),
                        expires = expStr
                    )
                )
            }
        }
    }

    private fun parseReservations(d: JSONObject): List<IpReservationEntry> {
        val arr = d.optJSONArray("datas") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val mac = formatMac(o.optString("mac").ifEmpty { o.optString("macAddr") })
                val ip = o.optString("ip").ifEmpty { o.optString("ipAddr") }.trim()
                if (ip.isNotEmpty() && mac != "-") {
                    add(
                        IpReservationEntry(
                            mac = mac,
                            ip = ip,
                            note = o.optString("hostname").ifEmpty { o.optString("remarks").ifEmpty { o.optString("name", "") } }
                        )
                    )
                }
            }
        }
    }

    private fun parseSpeedLimits(d: JSONObject): List<SpeedLimitRule> {
        val arr = d.optJSONArray("datas") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val ip = o.optString("ip").trim()
                if (ip.isEmpty()) continue
                val enRaw = o.opt("enableRule")
                val enabled = when (enRaw) {
                    is Boolean -> enRaw
                    is String -> enRaw.equals("true", true) || enRaw == "1"
                    is Number -> enRaw.toInt() != 0
                    else -> true
                }
                add(
                    SpeedLimitRule(
                        ip = ip,
                        maxSpeed = o.optString("maxSpeed", "0").trim(),
                        remark = o.optString("remark", ""),
                        ippro = o.optString("ippro", "IPV4").uppercase(Locale.US),
                        enableRule = enabled
                    )
                )
            }
        }
    }

    private fun bandsToHexMask(bands: Set<Int>): String {
        var mask = BigInteger.ZERO
        bands.forEach { b -> mask = mask.or(BigInteger.ONE.shiftLeft(b - 1)) }
        return if (mask == BigInteger.ZERO) "" else mask.toString(16).uppercase(Locale.US)
    }

    private fun hexMaskToBands(hex: String): Set<Int> {
        if (hex.isBlank()) return emptySet()
        return runCatching {
            val mask = BigInteger(hex.trim(), 16)
            SUPPORTED_4G_BANDS.filter { b -> mask.and(BigInteger.ONE.shiftLeft(b - 1)) != BigInteger.ZERO }.toSet()
        }.getOrDefault(emptySet())
    }

    private fun parseSpeedToMbps(str: String): Float {
        val m = Regex("([\\d.]+)\\s*([GMK]?B?b?/?s?)", RegexOption.IGNORE_CASE).find(str.trim()) ?: return 0f
        val value = m.groupValues[1].toFloatOrNull() ?: return 0f
        val unit = m.groupValues[2].lowercase(Locale.US)
        return when {
            unit.startsWith("g") -> value * 1000f
            unit.startsWith("m") -> value
            unit.startsWith("k") -> value / 1000f
            else -> value / 1_000_000f
        }
    }

    private fun formatBytes(bytesStr: String): String {
        val bytes = bytesStr.toDoubleOrNull() ?: return "0 MB"
        if (bytes <= 0.0) return "0 MB"
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        return if (gb >= 1.0) String.format(Locale.US, "%.2f GB", gb)
        else String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }

    private fun formatUptimeShort(secStr: String): String {
        val s = secStr.toLongOrNull() ?: return "-"
        val d = s / 86400
        val h = (s % 86400) / 3600
        val m = (s % 3600) / 60
        return if (d > 0) "${d}d ${h}h ${m}m" else "${h}h ${m}m"
    }

    private fun formatUptimeClock(secStr: String): String {
        val s = secStr.toLongOrNull() ?: return "-"
        val d = s / 86400
        val h = (s % 86400) / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (d > 0) String.format(Locale.US, "%dd %02d:%02d:%02d", d, h, m, sec)
        else String.format(Locale.US, "%d:%02d:%02d", h, m, sec)
    }

    private fun parseClientsArray(arr: JSONArray?, band: String, out: MutableList<WifiClient>) {
        if (arr == null) return
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                WifiClient(
                    host = o.optString("user", "Unknown").ifEmpty { "Unknown" },
                    band = band,
                    ip = o.optString("ip", "-"),
                    mac = formatMac(o.optString("mac")),
                    ssid = o.optString("ssid", "-"),
                    rssi = o.optString("rssi", ""),
                    txRate = o.optString("txrate", ""),
                    rxRate = o.optString("rxrate", "")
                )
            )
        }
    }

    private fun parseMacFilter(res: JSONObject): MacFilterBandState {
        val datas = when (val raw = res.opt("datas")) {
            is JSONObject -> raw
            is String -> runCatching { JSONObject(raw) }.getOrNull()
            else -> null
        } ?: return MacFilterBandState()

        val mode = datas.optString("macfilter", "close").ifEmpty { "close" }
        val arr = datas.optJSONArray("maclist") ?: JSONArray()
        val list = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val mac = formatMac(o.optString("mac"))
                if (mac != "-") add(mac to o.optString("remarks", ""))
            }
        }
        return MacFilterBandState(mode, list)
    }

    private fun buildBlockedEntries(): List<BlockedEntry> = buildList {
        listOf("1", "0").forEach { subcmd ->
            val band = if (subcmd == "1") "2.4G" else "5G"
            val st = macState[subcmd] ?: MacFilterBandState()
            st.maclist.forEach { (mac, remarks) ->
                add(BlockedEntry(subcmd, band, mac, remarks, st.macfilter))
            }
        }
    }

    private fun parseSmsList(listStr: String): List<SmsMessage> {
        if (listStr.isBlank()) return emptyList()
        val regex = Regex("^(\\S+)\\s+(\\S+)\\s+(\\S+)\\s+(\\S+)\\s+(\\S+)\\s*([\\s\\S]*)$")
        return listStr.split(",").filter { it.isNotBlank() }.map { b64 ->
            val decoded = decodeBase64Utf8(b64)
            val m = regex.find(decoded)
            if (m == null) {
                SmsMessage("", true, "Unknown", "", decoded)
            } else {
                SmsMessage(
                    index = m.groupValues[1],
                    read = m.groupValues[2] == "1",
                    number = m.groupValues[3].replace("$", " "),
                    datetime = "${m.groupValues[4]} ${m.groupValues[5]}",
                    content = m.groupValues[6]
                )
            }
        }.reversed()
    }
}
