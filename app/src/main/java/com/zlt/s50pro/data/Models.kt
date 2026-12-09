package com.zlt.s50pro.data

enum class AppTab(val label: String) {
    DASHBOARD("Router"),
    CLIENTS("Clients"),
    SMS("SMS"),
    V2RAY("V2Ray")
}

data class WifiClient(
    val host: String,
    val band: String, // "2.4G" or "5G"
    val ip: String,
    val mac: String,
    val ssid: String,
    val rssi: String,
    val txRate: String,
    val rxRate: String
)

data class BlockedEntry(
    val subcmd: String, // "1" = 2.4G, "0" = 5G
    val band: String,
    val mac: String,
    val remarks: String,
    val mode: String // "deny" or "close"
)

data class MacFilterBandState(
    val macfilter: String = "close",
    val maclist: List<Pair<String, String>> = emptyList() // mac -> remarks
)

data class SmsMessage(
    val index: String,
    val read: Boolean,
    val number: String,
    val datetime: String,
    val content: String
)

data class V2RayProfile(
    val id: String,
    val name: String,
    val protocol: String,
    val server: String,
    val network: String,
    val security: String,
    val current: Boolean
)

data class V2RayLogEntry(
    val time: String,
    val message: String,
    val type: String // "info", "ok", "err"
)

data class RouterUiState(
    val statusText: String = "Connecting...",
    val isConnected: Boolean = false,
    val isError: Boolean = false,
    val needsLogin: Boolean = false,
    val pollMs: Long = 2000L,

    // Top metadata
    val operatorName: String = "-",
    val wanIp: String = "-",
    val uptimeText: String = "-",
    val signalLevel: Int = 0, // 0..5
    val signalLabel: String = "No Signal",
    val networkMode: String = "-",
    val caActive: Boolean = false,
    val caCombo: String = "-",

    // Primary KPIs
    val sinr: Float? = null,
    val rsrp: Float? = null,
    val rsrq: Float? = null,
    val rssi: String = "-",
    val cqi: String = "-",
    val dlMcs: String = "-",
    val ulMcs: String = "-",
    val band: String = "-",
    val freq: String = "-",
    val bandwidth: String = "-",
    val pci: String = "-",
    val cellId: String = "-",
    val enodebId: String = "-",
    val tac: String = "-",
    val secRsrp: String = "-",
    val secSinr: String = "-",
    val secPci: String = "-",

    // Router hardware
    val cpuUsage: Float? = null,
    val freeRamMb: String = "-",
    val freeFlashMb: String = "-",
    val fwVersion: String = "-",

    // Speed & Data
    val dlMbps: Float = 0f,
    val ulMbps: Float = 0f,
    val dlSpeedRaw: String = "0 Kb/s",
    val ulSpeedRaw: String = "0 Kb/s",
    val peakDlMbps: Float = 0f,
    val peakUlMbps: Float = 0f,
    val totalDlText: String = "-",
    val totalUlText: String = "-",

    // History for charts (max 60)
    val timeLabels: List<String> = emptyList(),
    val sinrHistory: List<Float> = emptyList(),
    val rsrpHistory: List<Float> = emptyList(),
    val rsrqHistory: List<Float> = emptyList(),
    val cpuHistory: List<Float> = emptyList(),
    val dlHistory: List<Float> = emptyList(),
    val ulHistory: List<Float> = emptyList(),

    // Band Lock (CMD 161)
    val bandUiInitialized: Boolean = false,
    val band4gEnabled: Boolean = false,
    val selectedBands: Set<Int> = emptySet(),
    val band3gSwitch: String = "0",
    val band3gMask: String = "91",
    val latestBand4gMask: String = "81",
    val bandActionMsg: String = "Ready.",

    // Clients & Blacklist
    val clients: List<WifiClient> = emptyList(),
    val filter24Mode: String = "close",
    val filter5Mode: String = "close",
    val blockedEntries: List<BlockedEntry> = emptyList(),
    val clientActionMsg: String = "",

    // SMS Center
    val smsUnread: Int = 0,
    val smsInboxTotal: Int = 0,
    val smsOutboxTotal: Int = 0,
    val smsInboxPage: Int = 1,
    val smsOutboxPage: Int = 1,
    val smsInbox: List<SmsMessage> = emptyList(),
    val smsOutbox: List<SmsMessage> = emptyList(),
    val smsSmsc: String = "-",
    val smsMaxSize: Int = 500,
    val smsMaxLen: Int = 640,
    val smsActionMsg: String = "",
    val isSendingSms: Boolean = false
)

data class V2RayUiState(
    val isOnline: Boolean = false,
    val statusPillText: String = "Connecting...",
    val statusPillType: String = "neutral", // "live", "err", "neutral"
    val isBusy: Boolean = false,
    val busyLabel: String = "Ready",

    val xray: String = "-",
    val tun2socks: String = "-",
    val tun0: String = "-",
    val watchdog: String = "-",
    val runtime: String = "0s",
    val protocol: String = "-",
    val network: String = "-",
    val server: String = "-",
    val udpEnabled: Boolean = false,
    val autoStartEnabled: Boolean = false,

    val publicIp: String = "-",
    val countryText: String = "-",

    val pingText: String = "-",
    val pingMs: Int? = null,
    val pingHistory: List<Int> = emptyList(),

    val profiles: List<V2RayProfile> = emptyList(),
    val logs: List<V2RayLogEntry> = listOf(
        V2RayLogEntry("Init", "V2Ray Control Panel ready (192.168.8.1:90).", "info")
    )
)
