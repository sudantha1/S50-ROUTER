package com.zlt.s50pro.viewmodel

import android.app.Application
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zlt.s50pro.data.AppTab
import com.zlt.s50pro.data.BlockedEntry
import com.zlt.s50pro.data.MacFilterBandState
import com.zlt.s50pro.data.PrefsStore
import com.zlt.s50pro.data.RouterApi
import com.zlt.s50pro.data.RouterUiState
import com.zlt.s50pro.data.SmsMessage
import com.zlt.s50pro.data.V2RayLogEntry
import com.zlt.s50pro.data.V2RayProfile
import com.zlt.s50pro.data.V2RayUiState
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

    private val _selectedTab = MutableStateFlow(AppTab.DASHBOARD)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _routerState = MutableStateFlow(RouterUiState(pollMs = prefs.pollMs))
    val routerState: StateFlow<RouterUiState> = _routerState.asStateFlow()

    private val _v2rayState = MutableStateFlow(V2RayUiState())
    val v2rayState: StateFlow<V2RayUiState> = _v2rayState.asStateFlow()

    private var routerPollJob: Job? = null
    private var v2rayPollJob: Job? = null
    private var isUpdatingRouter = false
    private var isPollingV2Ray = false
    private var smsSettingsLoaded = false

    private val macState = mutableMapOf(
        "1" to MacFilterBandState(), // 2.4G
        "0" to MacFilterBandState()  // 5G
    )

    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    init {
        if (prefs.username.isBlank() || prefs.password.isBlank()) {
            _routerState.update { it.copy(needsLogin = true, statusText = "Login Needed") }
        }
        startRouterPolling()
        startV2RayPolling()
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
        if (tab == AppTab.V2RAY) {
            refreshV2RayAll()
        } else if (tab == AppTab.SMS) {
            fetchSmsBox(isOutbox = false)
            fetchSmsBox(isOutbox = true)
            if (!smsSettingsLoaded) fetchSmsSettings()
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
        }
    }

    fun dismissLoginDialog() {
        _routerState.update { it.copy(needsLogin = false) }
    }

    fun openLoginDialog() {
        _routerState.update { it.copy(needsLogin = true) }
    }

    fun setPollInterval(ms: Long) {
        prefs.pollMs = ms
        _routerState.update { it.copy(pollMs = ms) }
        startRouterPolling()
    }

    fun manualRefreshRouter() {
        _routerState.update { it.copy(bandUiInitialized = false) }
        viewModelScope.launch { updateRouterDashboard(forceReLogin = false) }
    }

    /* ==================== Router Polling & Auth ==================== */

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
                    it.copy(
                        isConnected = false,
                        isError = true,
                        statusText = "Auth Needed",
                        needsLogin = true
                    )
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
                it.copy(
                    isConnected = false,
                    isError = true,
                    statusText = "Offline",
                    bandActionMsg = e.message ?: "Router unreachable"
                )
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

        val caActive = d205.optString("CA_ACTIVE_STATUS") == "1"
        val sigLvlRaw = d113.optString("signal_lvl").toIntOrNull()
        val sigLvl = (sigLvlRaw ?: when {
            rsrp == null -> 0
            rsrp >= -85 -> 5
            rsrp >= -95 -> 4
            rsrp >= -105 -> 3
            rsrp >= -115 -> 2
            else -> 1
        }).coerceIn(0, 5)
        val qLabels = listOf("No Signal", "Poor", "Fair", "Good", "Strong", "Excellent")

        val freeRam = d207.optString("memoryFree").toIntOrNull()?.let { "${it / 1024} MB" } ?: "-"
        val freeFlash = d207.optString("flash_availeble").toIntOrNull()?.let { "${it / 1024} MB" } ?: "-"

        // Clients
        val clients = buildList {
            parseClientsArray(d224.optJSONArray("wlan24g_wifi_info"), "2.4G", this)
            parseClientsArray(d225.optJSONArray("wlan5g_wifi_info"), "5G", this)
        }

        // Blacklist
        if (d278_24.optBoolean("success", false)) macState["1"] = parseMacFilter(d278_24)
        if (d278_5.optBoolean("success", false)) macState["0"] = parseMacFilter(d278_5)
        val blockedList = buildBlockedEntries()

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
                wanIp = d133.optString("wan_ip", "-"),
                uptimeText = formatUptime(d133.optString("uptime")),
                signalLevel = sigLvl,
                signalLabel = qLabels[sigLvl],
                networkMode = if (caActive) "LTE+" else d113.optString("network_type_str").ifEmpty { d133.optString("network_type_str", "LTE") },
                caActive = caActive,
                caCombo = d205.optString("CA_COMBINATION", "-").ifEmpty { "-" },

                sinr = sinr,
                rsrp = rsrp,
                rsrq = rsrq,
                rssi = d205.optString("RSSI").ifEmpty { d133.optString("RSSI", "-") },
                cqi = d205.optString("CQI").ifEmpty { d133.optString("CQI", "-") },
                dlMcs = d205.optString("dl_mcs").ifEmpty { d133.optString("dl_mcs", "-") },
                ulMcs = d205.optString("ul_mcs").ifEmpty { d133.optString("ul_mcs", "-") },
                band = d205.optString("currentband").ifEmpty { d133.optString("currentband", "-") },
                freq = d205.optString("FREQ").ifEmpty { d133.optString("FREQ", "-") },
                bandwidth = d205.optString("bandwidth", "-"),
                pci = d133.optString("PCI", "-"),
                cellId = d133.optString("CELL_ID", "-"),
                enodebId = d205.optString("ENODEBID", "-"),
                tac = d205.optString("tac_4g", "-"),
                secRsrp = d205.optString("S_RSRP", ""),
                secSinr = d205.optString("S_SINR", ""),
                secPci = d205.optString("S_PCI", ""),

                cpuUsage = cpu,
                freeRamMb = freeRam,
                freeFlashMb = freeFlash,
                fwVersion = d207.optString("real_fwversion", "-"),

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

    /* ==================== Band Lock & Reboot ==================== */

    fun toggleBand4gSwitch(enabled: Boolean) {
        _routerState.update { it.copy(band4gEnabled = enabled) }
    }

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
                    JSONObject()
                        .put("cmd", 6)
                        .put("rebootType", 1)
                        .put("method", "POST")
                        .put("language", "EN")
                        .put("sessionId", sid)
                }
                _routerState.update { it.copy(bandActionMsg = "Reboot sent! Router will restart in ~60–90s.") }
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
        val upperMac = mac.trim().uppercase(Locale.US)
        val band = if (subcmd == "0") "5G" else "2.4G"
        if (!Regex("^([0-9A-F]{2}:){5}[0-9A-F]{2}$").matches(upperMac)) {
            _routerState.update { it.copy(clientActionMsg = "Invalid MAC format (XX:XX:XX:XX:XX:XX)") }
            return
        }

        viewModelScope.launch {
            _routerState.update { it.copy(clientActionMsg = "Blocking $upperMac on $band...") }
            try {
                val latest = sendAuthedCgi { sid ->
                    JSONObject().put("cmd", 278).put("method", "GET").put("subcmd", subcmd).put("language", "EN").put("sessionId", sid)
                }
                if (latest.optBoolean("success", false)) macState[subcmd] = parseMacFilter(latest)

                val currentList = macState[subcmd]?.maclist.orEmpty().toMutableList()
                val cleanRemark = if (remark == "*") "" else remark.trim()
                if (currentList.none { it.first == upperMac }) {
                    currentList.add(upperMac to cleanRemark)
                }

                val macArr = JSONArray().apply {
                    currentList.forEach { (m, r) -> put(JSONObject().put("mac", m).put("remarks", r)) }
                }
                val res = sendAuthedCgi { sid ->
                    JSONObject()
                        .put("method", "POST")
                        .put("cmd", 278)
                        .put("subcmd", subcmd)
                        .put("success", true)
                        .put("datas", JSONObject().put("macfilter", "deny").put("maclist", macArr))
                        .put("language", "EN")
                        .put("sessionId", sid)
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
        val upperMac = mac.trim().uppercase(Locale.US)
        val band = if (subcmd == "0") "5G" else "2.4G"

        viewModelScope.launch {
            _routerState.update { it.copy(clientActionMsg = "Unblocking $upperMac on $band...") }
            try {
                val latest = sendAuthedCgi { sid ->
                    JSONObject().put("cmd", 278).put("method", "GET").put("subcmd", subcmd).put("language", "EN").put("sessionId", sid)
                }
                if (latest.optBoolean("success", false)) macState[subcmd] = parseMacFilter(latest)

                val nextList = macState[subcmd]?.maclist.orEmpty().filter { it.first != upperMac }
                val nextMode = if (nextList.isNotEmpty()) "deny" else "close"
                val macArr = JSONArray().apply {
                    nextList.forEach { (m, r) -> put(JSONObject().put("mac", m).put("remarks", r)) }
                }

                val res = sendAuthedCgi { sid ->
                    JSONObject()
                        .put("method", "POST")
                        .put("cmd", 278)
                        .put("subcmd", subcmd)
                        .put("success", true)
                        .put("datas", JSONObject().put("macfilter", nextMode).put("maclist", macArr))
                        .put("language", "EN")
                        .put("sessionId", sid)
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
                val res = sendAuthedCgi { sid ->
                    JSONObject().put("cmd", 16).put("method", "GET").put("language", "EN").put("sessionId", sid)
                }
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
                    JSONObject()
                        .put("cmd", 12)
                        .put("page_num", page)
                        .put("subcmd", if (isOutbox) 1 else 0)
                        .put("method", "GET")
                        .put("language", "EN")
                        .put("sessionId", sid)
                }
                if (res.optBoolean("success", false)) {
                    val items = parseSmsList(res.optString("sms_list"))
                    val total = res.optString("sms_total").toIntOrNull() ?: 0
                    _routerState.update { cur ->
                        if (isOutbox) {
                            cur.copy(smsOutboxPage = page, smsOutboxTotal = total, smsOutbox = items)
                        } else {
                            cur.copy(
                                smsInboxPage = page,
                                smsInboxTotal = total,
                                smsUnread = res.optString("sms_unread").toIntOrNull() ?: cur.smsUnread,
                                smsInbox = items
                            )
                        }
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
                val res = sendAuthedCgi { sid ->
                    JSONObject().put("cmd", 12).put("method", "POST").put("index", index).put("language", "EN").put("sessionId", sid)
                }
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
                    JSONObject()
                        .put("cmd", 14)
                        .put("method", "POST")
                        .put("index", index)
                        .put("subcmd", if (isOutbox) 1 else 0)
                        .put("language", "EN")
                        .put("sessionId", sid)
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
                    JSONObject()
                        .put("cmd", 13)
                        .put("method", "POST")
                        .put("phoneNo", cleanPhone)
                        .put("content", encoded)
                        .put("language", "EN")
                        .put("sessionId", sid)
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
                xrayUp && (tunUp || !udpOn) ->
                    "Connected · ${if (runtime != "0" && runtime.isNotEmpty()) runtime else "Active"}" to "live"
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
            _v2rayState.update {
                it.copy(isOnline = false, statusPillText = "Port 90 Offline", statusPillType = "err")
            }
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

    /* ==================== Parsing Helpers ==================== */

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

    private fun formatUptime(secStr: String): String {
        val s = secStr.toLongOrNull() ?: return "-"
        val d = s / 86400
        val h = (s % 86400) / 3600
        val m = (s % 3600) / 60
        return if (d > 0) "${d}d ${h}h ${m}m" else "${h}h ${m}m"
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
                    mac = o.optString("mac", "-").uppercase(Locale.US),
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
                val mac = o.optString("mac", "").trim().uppercase(Locale.US)
                if (mac.isNotEmpty()) add(mac to o.optString("remarks", ""))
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
            val decoded = runCatching {
                String(Base64.decode(b64.trim(), Base64.DEFAULT), Charsets.UTF_8)
            }.getOrDefault(b64)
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
