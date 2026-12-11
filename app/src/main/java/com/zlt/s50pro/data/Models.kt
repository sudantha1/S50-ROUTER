package com.zlt.s50pro.data

enum class AppTab(val label: String) {
    HOME("Home"),
    NETWORK("Network"),
    DEVICE("Device"),
    SMS("SMS"),
    V2RAY("V2Ray")
}

data class NavTarget(
    val tab: AppTab,
    val subTab: Int = 0,
    val wifiBandIdx: Int? = null,
    val sectionKey: String? = null,
    val specialAction: String? = null
)

data class ScrollDirective(
    val id: Long,
    val tab: AppTab,
    val sectionKey: String
)

data class WifiClient(
    val host: String,
    val band: String,
    val ip: String,
    val mac: String,
    val ssid: String,
    val rssi: String,
    val txRate: String,
    val rxRate: String
)

data class BlockedEntry(
    val subcmd: String,
    val band: String,
    val mac: String,
    val remarks: String,
    val mode: String
)

data class MacFilterBandState(
    val macfilter: String = "close",
    val maclist: List<Pair<String, String>> = emptyList()
)

data class SmsMessage(
    val index: String,
    val read: Boolean,
    val number: String,
    val datetime: String,
    val content: String
)

data class DhcpPoolInfo(
    val subcmd: Int,
    val title: String,
    val iface: String,
    val enabled: Boolean,
    val lanIp: String,
    val netmask: String,
    val startIp: String,
    val endIp: String,
    val mac: String
)

data class DhcpLeaseEntry(
    val hostname: String,
    val ip: String,
    val mac: String,
    val iface: String,
    val expires: String
)

data class IpReservationEntry(
    val mac: String,
    val ip: String,
    val note: String = ""
)

data class SpeedLimitRule(
    val ip: String,
    val maxSpeed: String,
    val remark: String,
    val ippro: String,
    val enableRule: Boolean
)

data class WifiBasicConfig(
    val subcmd: Int = 0,
    val wifiOpen: Boolean = true,
    val broadcast: Boolean = true,
    val ssid: String = "",
    val authType: String = "2",
    val cipherSuite: String = "2",
    val key: String = "",
    val wifiSames: Boolean = false,
    val activeChannel: String = "-",
    val wifiMac: String = "-"
)

data class WifiAdvanceConfig(
    val wifiOpen: String = "1",
    val wmm: Boolean = true,
    val txPower: String = "100",
    val countryCode: String = "LK",
    val channel: String = "0",
    val workMode: String = "6",
    val bandwidth: String = "0",
    val maxNum: String = "32",
    val connectNum: String = "0",
    val eliminateNum: String = "0",
    val dfsSwitch: String = "1"
)

data class ApnProfile(
    val defaultFlag: Boolean,
    val editFlag: Boolean,
    val name: String,
    val apnName: String
)

data class ApnMainConfig(
    val natEnabled: Boolean = true,
    val mtu: String = "1500",
    val pdpType: String = "IP"
)

data class DhcpDnsConfig(
    val lanIp: String = "192.168.8.1",
    val netMask: String = "255.255.255.0",
    val dhcpServer: Boolean = true,
    val mainDns: String = "",
    val viceDns: String = "",
    val ipBegin: String = "192.168.8.100",
    val ipEnd: String = "192.168.8.200",
    val leaseHours: String = "24"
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
    val type: String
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
    val runningTimeClock: String = "-",
    val routerSysTime: String = "-",
    val signalLevel: Int = 0,
    val signalLabel: String = "No Signal",
    val networkMode: String = "-",
    val caActive: Boolean = false,
    val caCombo: String = "-",

    // Primary LTE KPIs & WAN Details (CMD 205 / 133 / 113)
    val sinr: Float? = null,
    val rsrp: Float? = null,
    val rsrq: Float? = null,
    val rssi: String = "-",
    val cqi: String = "-",
    val dlMcs: String = "-",
    val ulMcs: String = "-",
    val maxDlQam: String = "-",
    val maxUlQam: String = "-",
    val plmn: String = "-",
    val fplmn: String = "-",
    val ecgi: String = "-",
    val band: String = "-",
    val freq: String = "-",
    val bandwidth: String = "-",
    val pci: String = "-",
    val cellId: String = "-",
    val enodebId: String = "-",
    val tac: String = "-",
    val rank4g: String = "-",
    val bler4g: String = "-",
    val gprsAttached: Boolean = false,
    val roaming: Boolean = false,

    // Secondary CA Carrier (CMD 205)
    val secRsrp: String = "",
    val secRsrq: String = "",
    val secRssi: String = "",
    val secSinr: String = "",
    val secPci: String = "",
    val secFreq: String = "",

    // Business Traffic (CMD 205)
    val startupFlowDlMb: Float = 0f,
    val startupFlowUlMb: Float = 0f,
    val historicalFlowMb: Float = 0f,

    // Device & Hardware Info (CMD 207)
    val cpuUsage: Float? = null,
    val cpuLoadAvg: String = "-",
    val memTotalKb: Int = 0,
    val memFreeKb: Int = 0,
    val memCacheKb: Int = 0,
    val memAvailKb: Int = 0,
    val memUsedPercent: Int = 0,
    val memStatus: String = "-",
    val tmpfsKb: Int = 0,
    val flashTotalKb: Int = 0,
    val flashAvailKb: Int = 0,
    val flashUsedKb: Int = 0,
    val flashUsedPercent: Int = 0,
    val flashStatus: String = "-",
    val freeRamMb: String = "-",
    val freeFlashMb: String = "-",

    val boardModel: String = "-",
    val fwVersion: String = "-",
    val hwVersion: String = "-",
    val deviceSn: String = "-",
    val configVersion: String = "-",
    val buildDate: String = "-",
    val systemKernel: String = "-",
    val eth0FwVersion: String = "-",

    // Modem & SIM Info (CMD 207)
    val simSlot: String = "SIM0",
    val imei: String = "-",
    val imsi: String = "-",
    val iccid: String = "-",
    val msisdn: String = "-",
    val moduleType: String = "-",
    val moduleSn: String = "-",
    val moduleSoftVer: String = "-",
    val cpBaseVersion: String = "-",

    // Speed & Session Data
    val dlMbps: Float = 0f,
    val ulMbps: Float = 0f,
    val dlSpeedRaw: String = "0 Kb/s",
    val ulSpeedRaw: String = "0 Kb/s",
    val peakDlMbps: Float = 0f,
    val peakUlMbps: Float = 0f,
    val totalDlText: String = "-",
    val totalUlText: String = "-",

    // Charts History (max 60)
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

data class NetworkConfigUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,

    // Wi-Fi 2.4G & 5G
    val sub24: Int = 0,
    val sub5: Int = 0,
    val wifi24Basic: WifiBasicConfig = WifiBasicConfig(),
    val wifi5Basic: WifiBasicConfig = WifiBasicConfig(),
    val wifi24Adv: WifiAdvanceConfig = WifiAdvanceConfig(workMode = "6", bandwidth = "0"),
    val wifi5Adv: WifiAdvanceConfig = WifiAdvanceConfig(workMode = "13", bandwidth = "3"),
    val wifiMsg: String = "",

    // Speed Limit Rules (CMD 25 / CMD 20)
    val speedLimitRules: List<SpeedLimitRule> = emptyList(),
    val speedLimitMsg: String = "",

    // APN & Profiles
    val apnMain: ApnMainConfig = ApnMainConfig(),
    val apnProfiles: List<ApnProfile> = emptyList(),
    val apnMsg: String = "",

    // DHCP & DNS + Pools + Leases + Reservations (CMD 115)
    val dhcpDns: DhcpDnsConfig = DhcpDnsConfig(),
    val dhcpMsg: String = "",
    val dhcpPools: List<DhcpPoolInfo> = emptyList(),
    val dhcpLeases: List<DhcpLeaseEntry> = emptyList(),
    val ipReservations: List<IpReservationEntry> = emptyList(),
    val resMsg: String = ""
)

data class V2RayUiState(
    val isOnline: Boolean = false,
    val statusPillText: String = "Connecting...",
    val statusPillType: String = "neutral",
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
