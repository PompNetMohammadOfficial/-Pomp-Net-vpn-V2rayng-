package com.example.core

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

data class GitHubReleaseTelemetry(
    val totalReleaseDownloads: Long = 0L,
    val latestTag: String = "",
    val latestTagDownloads: Long = 0L,
    val stars: Int = 0,
    val forks: Int = 0,
    val watchers: Int = 0,
    val openIssues: Int = 0,
    val releasesCount: Int = 0,
    val assetBreakdown: List<Pair<String, Long>> = emptyList(),
    val lastFetchedMs: Long = 0L,
    val errorMessage: String? = null,
    val isLoading: Boolean = false
)

data class RegisteredUserDevice(
    val deviceId: String = "",
    val deviceModel: String = "",
    val manufacturer: String = "",
    val androidVersion: String = "",
    val appVersion: String = BuildConfig.VERSION_NAME,
    val osType: String = "Android",
    val abi: String = "",
    val networkType: String = "",
    val telegramHandle: String = "",
    val isOnline: Boolean = false,
    val isVpnConnected: Boolean = false,
    val pingMs: Long = 0L,
    val activeConfigName: String = "",
    val countryIso: String = "IR",
    val countryNameFa: String = "ایران",
    val countryFlag: String = "🇮🇷",
    val city: String = "تهران",
    val isp: String = "",
    val exitIp: String = "",
    val uploadBytes: Long = 0L,
    val downloadBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val firstInstalledMs: Long = 0L,
    val lastActiveMs: Long = 0L,
    val sessionDurationSecs: Long = 0L
)

data class LocalDeviceTelemetry(
    val installationId: String = "",
    val totalUploadBytes: Long = 0L,
    val totalDownloadBytes: Long = 0L,
    val totalSessionsCount: Long = 0L,
    val totalConnectedSeconds: Long = 0L,
    val userTelegramId: String = "",
    val countryTrafficBytes: Map<String, Long> = emptyMap(),
    val registeredDevices: List<RegisteredUserDevice> = emptyList(),
    val serverOnlineCount: Int = 0,
    val serverTotalDevicesCount: Int = 0,
    val serverLastSyncedMs: Long = 0L,
    val serverSyncError: String? = null
)

data class OwnerTelemetryState(
    val github: GitHubReleaseTelemetry = GitHubReleaseTelemetry(),
    val local: LocalDeviceTelemetry = LocalDeviceTelemetry()
)

/**
 * Tracks 100% genuine owner telemetry for PompNet Mohammad:
 *  - Real live device presence synced to official PompNet Mohammad backend (/api/telemetry/heartbeat & /stats)
 *  - Official GitHub repository & releases download counts via GitHub REST API
 *  - Persisted local cumulative VPN upload/download, sessions, connected time, and per-country bytes
 */
object OwnerTelemetryManager {

    private const val PREFS_NAME = "pompnet_owner_telemetry"
    private const val GITHUB_REPO_API = "https://api.github.com/repos/PompNetMohammadOfficial/-Pomp-Net-vpn-V2rayng-"
    private const val GITHUB_RELEASES_API = "$GITHUB_REPO_API/releases?per_page=30"

    private val TELEMETRY_ENDPOINTS = OfficialDownloadSites.INTERNAL_TELEMETRY_URLS
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private const val ONLINE_WINDOW_MS = 120_000L

    private val lock = Any()
    @Volatile
    private var lastRemotePushMs: Long = 0L
    @Volatile
    private var lastRemotePushOnline: Boolean? = null

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(IranResilientDns)
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val _state = MutableStateFlow(OwnerTelemetryState())
    val state: StateFlow<OwnerTelemetryState> = _state.asStateFlow()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadState(context: Context): OwnerTelemetryState {
        synchronized(lock) {
            val p = prefs(context)
            val countryRaw = p.getString("country_traffic_json", "{}") ?: "{}"
            val countryMap = parseCountryMap(countryRaw)
            val assetsRaw = p.getString("gh_assets_json", "[]") ?: "[]"
            val assets = parseAssetBreakdown(assetsRaw)

            var installId = p.getString("device_installation_id", null)
            if (installId.isNullOrBlank()) {
                installId = "POMP-" + UUID.randomUUID().toString().take(8).uppercase()
                p.edit().putString("device_installation_id", installId).apply()
            }

            var firstInstallTime = p.getLong("device_first_install_ms", 0L)
            if (firstInstallTime <= 0L) {
                firstInstallTime = System.currentTimeMillis()
                p.edit().putLong("device_first_install_ms", firstInstallTime).apply()
            }

            val totalUp = p.getLong("local_total_up", 0L)
            val totalDown = p.getLong("local_total_down", 0L)
            val totalSecs = p.getLong("local_connected_secs", 0L)
            val userTg = p.getString("user_telegram_id", "") ?: ""

            val devicesRaw = p.getString("registered_devices_json", "[]") ?: "[]"
            val loadedDevices = parseRegisteredDevices(devicesRaw)
                .filterNot { ExclusiveSubscriptions.isLegacyRemovedServerName(it.activeConfigName) || it.telegramHandle.contains("moein", true) }
                .toMutableList()

            val mfrName = runCatching {
                Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
            }.getOrDefault("Android")
            val modelName = runCatching {
                "$mfrName ${Build.MODEL}"
            }.getOrDefault("Android Device")
            val androidVer = "Android ${Build.VERSION.RELEASE}"
            val primaryAbi = runCatching {
                Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
            }.getOrDefault("")
            val netType = detectNetworkType(context)

            val savedConfig = p.getString("device_active_config", "پمپ نت محمد") ?: "پمپ نت محمد"
            val cleanConfig = if (ExclusiveSubscriptions.isLegacyRemovedServerName(savedConfig)) "پمپ نت محمد" else savedConfig

            val now = System.currentTimeMillis()
            val currentDevice = RegisteredUserDevice(
                deviceId = installId,
                deviceModel = modelName,
                manufacturer = mfrName,
                androidVersion = androidVer,
                appVersion = BuildConfig.VERSION_NAME,
                osType = "Android",
                abi = primaryAbi,
                networkType = netType,
                telegramHandle = userTg.ifBlank { "" },
                isOnline = p.getBoolean("device_is_online", false),
                isVpnConnected = p.getBoolean("device_is_vpn_connected", false),
                pingMs = p.getLong("device_ping_ms", 0L),
                activeConfigName = cleanConfig,
                countryIso = p.getString("device_country_iso", "IR") ?: "IR",
                countryNameFa = p.getString("device_country_name", "ایران") ?: "ایران",
                countryFlag = NetworkDiagnosticsUtil.countryFlagEmoji(p.getString("device_country_iso", "IR") ?: "IR"),
                city = p.getString("device_city", "") ?: "",
                isp = p.getString("device_isp", "") ?: "",
                exitIp = p.getString("device_exit_ip", "") ?: "",
                uploadBytes = totalUp,
                downloadBytes = totalDown,
                totalBytes = totalUp + totalDown,
                firstInstalledMs = firstInstallTime,
                lastActiveMs = p.getLong("device_last_active_ms", now),
                sessionDurationSecs = totalSecs
            )

            val currentDeviceIdx = loadedDevices.indexOfFirst { it.deviceId == installId }
            if (currentDeviceIdx >= 0) {
                loadedDevices[currentDeviceIdx] = currentDevice
            } else {
                loadedDevices.add(0, currentDevice)
            }

            // Recompute real online count strictly from fresh active devices
            val sortedDevices = loadedDevices.sortedWith(
                compareByDescending<RegisteredUserDevice> { it.isOnline && (now - it.lastActiveMs) <= ONLINE_WINDOW_MS }
                    .thenByDescending { it.lastActiveMs }
            )
            val realOnline = sortedDevices.count { dev ->
                if (dev.deviceId == installId) dev.isOnline
                else dev.isOnline && (now - dev.lastActiveMs) <= ONLINE_WINDOW_MS
            }

            val loaded = OwnerTelemetryState(
                github = GitHubReleaseTelemetry(
                    totalReleaseDownloads = p.getLong("gh_total_downloads", 0L),
                    latestTag = p.getString("gh_latest_tag", "") ?: "",
                    latestTagDownloads = p.getLong("gh_latest_downloads", 0L),
                    stars = p.getInt("gh_stars", 0),
                    forks = p.getInt("gh_forks", 0),
                    watchers = p.getInt("gh_watchers", 0),
                    openIssues = p.getInt("gh_open_issues", 0),
                    releasesCount = p.getInt("gh_releases_count", 0),
                    assetBreakdown = assets,
                    lastFetchedMs = p.getLong("gh_last_fetched_ms", 0L),
                    errorMessage = null,
                    isLoading = false
                ),
                local = LocalDeviceTelemetry(
                    installationId = installId,
                    totalUploadBytes = totalUp,
                    totalDownloadBytes = totalDown,
                    totalSessionsCount = p.getLong("local_sessions_count", 0L),
                    totalConnectedSeconds = totalSecs,
                    userTelegramId = userTg,
                    countryTrafficBytes = countryMap,
                    registeredDevices = sortedDevices,
                    serverOnlineCount = realOnline,
                    serverTotalDevicesCount = sortedDevices.size,
                    serverLastSyncedMs = p.getLong("server_telemetry_last_sync_ms", 0L),
                    serverSyncError = p.getString("server_telemetry_error", null)
                )
            )
            _state.value = loaded
            return loaded
        }
    }

    fun recordSessionStart(context: Context) {
        val deviceSnapshot: RegisteredUserDevice
        synchronized(lock) {
            val p = prefs(context)
            val nextSessions = p.getLong("local_sessions_count", 0L) + 1L
            p.edit()
                .putLong("local_sessions_count", nextSessions)
                .putBoolean("device_is_online", true)
                .putLong("device_last_active_ms", System.currentTimeMillis())
                .apply()
            val s = loadState(context)
            deviceSnapshot = s.local.registeredDevices.firstOrNull { it.deviceId == s.local.installationId } ?: return
        }
        pushHeartbeatAsync(deviceSnapshot, force = true)
    }

    fun recordTrafficDelta(
        context: Context,
        countryIso: String,
        upDelta: Long,
        downDelta: Long,
        durationSecsDelta: Long
    ) {
        if (upDelta <= 0L && downDelta <= 0L && durationSecsDelta <= 0L) return
        val deviceSnapshot: RegisteredUserDevice?
        synchronized(lock) {
            val p = prefs(context)
            val newUp = p.getLong("local_total_up", 0L) + upDelta.coerceAtLeast(0L)
            val newDown = p.getLong("local_total_down", 0L) + downDelta.coerceAtLeast(0L)
            val newSecs = p.getLong("local_connected_secs", 0L) + durationSecsDelta.coerceAtLeast(0L)

            val map = parseCountryMap(p.getString("country_traffic_json", "{}") ?: "{}").toMutableMap()
            val totalDelta = upDelta.coerceAtLeast(0L) + downDelta.coerceAtLeast(0L)
            if (totalDelta > 0L) {
                val cleanIso = countryIso.trim().uppercase().ifBlank { "INT" }
                map[cleanIso] = (map[cleanIso] ?: 0L) + totalDelta
            }
            val mapJson = JSONObject().apply {
                map.forEach { (k, v) -> put(k, v) }
            }.toString()

            p.edit()
                .putLong("local_total_up", newUp)
                .putLong("local_total_down", newDown)
                .putLong("local_connected_secs", newSecs)
                .putString("country_traffic_json", mapJson)
                .putLong("device_last_active_ms", System.currentTimeMillis())
                .putBoolean("device_is_online", true)
                .apply()

            val s = loadState(context)
            deviceSnapshot = s.local.registeredDevices.firstOrNull { it.deviceId == s.local.installationId }
        }
        if (deviceSnapshot != null) {
            pushHeartbeatAsync(deviceSnapshot, force = false)
        }
    }

    fun recordHeartbeat(
        context: Context,
        isOnline: Boolean,
        activeConfig: String?,
        exitIp: String?,
        countryIso: String?,
        countryName: String?,
        city: String?,
        isp: String?,
        isVpnConnected: Boolean = isOnline,
        pingMs: Long = 0L
    ) {
        val deviceSnapshot: RegisteredUserDevice?
        val onlineChanged: Boolean
        synchronized(lock) {
            val p = prefs(context)
            val prevOnline = p.getBoolean("device_is_online", false)
            val prevVpn = p.getBoolean("device_is_vpn_connected", false)
            onlineChanged = prevOnline != isOnline || prevVpn != isVpnConnected
            val editor = p.edit()
                .putBoolean("device_is_online", isOnline)
                .putBoolean("device_is_vpn_connected", isVpnConnected)
                .putLong("device_last_active_ms", System.currentTimeMillis())

            if (pingMs > 0L) editor.putLong("device_ping_ms", pingMs)
            if (!activeConfig.isNullOrBlank()) editor.putString("device_active_config", activeConfig)
            if (!exitIp.isNullOrBlank()) editor.putString("device_exit_ip", exitIp)
            if (!countryIso.isNullOrBlank()) editor.putString("device_country_iso", countryIso)
            if (!countryName.isNullOrBlank()) editor.putString("device_country_name", countryName)
            if (!city.isNullOrBlank()) editor.putString("device_city", city)
            if (!isp.isNullOrBlank()) editor.putString("device_isp", isp)

            editor.apply()
            val s = loadState(context)
            deviceSnapshot = s.local.registeredDevices.firstOrNull { it.deviceId == s.local.installationId }
        }
        if (deviceSnapshot != null) {
            pushHeartbeatAsync(deviceSnapshot, force = onlineChanged)
        }
    }

    fun saveUserTelegramId(context: Context, rawHandle: String): OwnerTelemetryState {
        val cleaned = rawHandle.trim().let {
            if (it.isBlank()) "" else if (it.startsWith("@")) it else "@$it"
        }
        val stateAfter: OwnerTelemetryState
        synchronized(lock) {
            prefs(context).edit().putString("user_telegram_id", cleaned).apply()
            stateAfter = loadState(context)
        }
        stateAfter.local.registeredDevices.firstOrNull { it.deviceId == stateAfter.local.installationId }?.let {
            pushHeartbeatAsync(it, force = true)
        }
        return stateAfter
    }

    private fun pushHeartbeatAsync(device: RegisteredUserDevice, force: Boolean) {
        val now = System.currentTimeMillis()
        if (!force && lastRemotePushOnline == device.isOnline && (now - lastRemotePushMs) < 25_000L) {
            return
        }
        lastRemotePushMs = now
        lastRemotePushOnline = device.isOnline

        Thread {
            runCatching {
                pushHeartbeatBlocking(device)
            }
        }.apply {
            isDaemon = true
            name = "pompnet-telemetry-hb"
            start()
        }
    }

    private fun pushHeartbeatBlocking(device: RegisteredUserDevice): Boolean {
        val payload = JSONObject().apply {
            put("deviceId", device.deviceId)
            put("deviceModel", device.deviceModel)
            put("manufacturer", device.manufacturer)
            put("androidVersion", device.androidVersion)
            put("appVersion", device.appVersion)
            put("osType", device.osType)
            put("abi", device.abi)
            put("networkType", device.networkType)
            put("telegramHandle", device.telegramHandle)
            put("isOnline", device.isOnline)
            put("isVpnConnected", device.isVpnConnected)
            put("pingMs", device.pingMs)
            put("activeConfigName", device.activeConfigName)
            put("countryIso", device.countryIso)
            put("countryNameFa", device.countryNameFa)
            put("countryFlag", device.countryFlag)
            put("city", device.city)
            put("isp", device.isp)
            put("exitIp", device.exitIp)
            put("uploadBytes", device.uploadBytes)
            put("downloadBytes", device.downloadBytes)
            put("sessionDurationSecs", device.sessionDurationSecs)
            put("firstInstalledMs", device.firstInstalledMs)
        }.toString()

        for (baseUrl in TELEMETRY_ENDPOINTS) {
            val ok = runCatching {
                val req = Request.Builder()
                    .url("${baseUrl.trimEnd('/')}/api/telemetry/heartbeat")
                    .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                    .header("User-Agent", "PompNet-Mohammad-Android/${BuildConfig.VERSION_NAME}")
                    .build()
                httpClient.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }

    suspend fun fetchLiveConnectedUsers(context: Context, ownerPin: String): OwnerTelemetryState =
        withContext(Dispatchers.IO) {
            val cleanPin = ownerPin.trim()
            val localState = loadState(context)
            // Ensure current device is synced to live server before reading back directory
            localState.local.registeredDevices.firstOrNull { it.deviceId == localState.local.installationId }?.let {
                runCatching { pushHeartbeatBlocking(it) }
            }

            var fetchedDevices: List<RegisteredUserDevice>? = null
            var lastErr: String? = null

            for (baseUrl in TELEMETRY_ENDPOINTS) {
                try {
                    val req = Request.Builder()
                        .url("${baseUrl.trimEnd('/')}/api/telemetry/stats")
                        .get()
                        .header("x-owner-pin", cleanPin)
                        .header("Accept", "application/json")
                        .header("User-Agent", "PompNet-Mohammad-Android/${BuildConfig.VERSION_NAME}")
                        .build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.code == 401 || resp.code == 403) {
                            lastErr = "رمز عبور مالک در سرور تایید نشد"
                            return@use
                        }
                        if (!resp.isSuccessful) {
                            lastErr = "سرور آمار HTTP ${resp.code}"
                            return@use
                        }
                        val body = resp.body?.string().orEmpty()
                        val obj = JSONObject(body)
                        val arr = obj.optJSONArray("devices") ?: JSONArray()
                        fetchedDevices = parseRegisteredDevices(arr.toString())
                        lastErr = null
                    }
                    if (fetchedDevices != null) break
                } catch (e: Exception) {
                    lastErr = e.localizedMessage ?: "عدم دسترسی به سرور آمار زنده"
                }
            }

            synchronized(lock) {
                val p = prefs(context)
                val editor = p.edit()
                if (fetchedDevices != null) {
                    val jsonArr = JSONArray().apply {
                        fetchedDevices!!.forEach { dev ->
                            put(JSONObject().apply {
                                put("deviceId", dev.deviceId)
                                put("deviceModel", dev.deviceModel)
                                put("manufacturer", dev.manufacturer)
                                put("androidVersion", dev.androidVersion)
                                put("appVersion", dev.appVersion)
                                put("osType", dev.osType)
                                put("abi", dev.abi)
                                put("networkType", dev.networkType)
                                put("telegramHandle", dev.telegramHandle)
                                put("isOnline", dev.isOnline)
                                put("isVpnConnected", dev.isVpnConnected)
                                put("pingMs", dev.pingMs)
                                put("activeConfigName", dev.activeConfigName)
                                put("countryIso", dev.countryIso)
                                put("countryNameFa", dev.countryNameFa)
                                put("countryFlag", dev.countryFlag)
                                put("city", dev.city)
                                put("isp", dev.isp)
                                put("exitIp", dev.exitIp)
                                put("uploadBytes", dev.uploadBytes)
                                put("downloadBytes", dev.downloadBytes)
                                put("totalBytes", dev.totalBytes)
                                put("firstInstalledMs", dev.firstInstalledMs)
                                put("lastActiveMs", dev.lastActiveMs)
                                put("sessionDurationSecs", dev.sessionDurationSecs)
                            })
                        }
                    }.toString()
                    editor.putString("registered_devices_json", jsonArr)
                    editor.putLong("server_telemetry_last_sync_ms", System.currentTimeMillis())
                    editor.remove("server_telemetry_error")
                } else if (!lastErr.isNullOrBlank()) {
                    editor.putString("server_telemetry_error", lastErr)
                }
                editor.apply()
                loadState(context)
            }
        }

    suspend fun fetchRealGitHubTelemetry(context: Context): OwnerTelemetryState = withContext(Dispatchers.IO) {
        val current = loadState(context)
        _state.value = current.copy(github = current.github.copy(isLoading = true, errorMessage = null))

        try {
            val repoReq = Request.Builder()
                .url(GITHUB_REPO_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "PompNet-Mohammad-Android/${BuildConfig.VERSION_NAME}")
                .build()

            var stars = current.github.stars
            var forks = current.github.forks
            var watchers = current.github.watchers
            var openIssues = current.github.openIssues

            httpClient.newCall(repoReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("GitHub Repo API HTTP ${resp.code}")
                }
                val body = resp.body?.string().orEmpty()
                val obj = JSONObject(body)
                stars = obj.optInt("stargazers_count", 0)
                forks = obj.optInt("forks_count", 0)
                watchers = obj.optInt("subscribers_count", obj.optInt("watchers_count", 0))
                openIssues = obj.optInt("open_issues_count", 0)
            }

            val relReq = Request.Builder()
                .url(GITHUB_RELEASES_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "PompNet-Mohammad-Android/${BuildConfig.VERSION_NAME}")
                .build()

            var totalDownloads = 0L
            var latestTag = ""
            var latestTagDownloads = 0L
            var releasesCount = 0
            val latestAssets = mutableListOf<Pair<String, Long>>()

            httpClient.newCall(relReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("GitHub Releases API HTTP ${resp.code}")
                }
                val arr = JSONArray(resp.body?.string().orEmpty())
                releasesCount = arr.length()
                for (i in 0 until arr.length()) {
                    val relObj = arr.optJSONObject(i) ?: continue
                    val tag = relObj.optString("tag_name", "")
                    val assetsArr = relObj.optJSONArray("assets")
                    var relDownloads = 0L
                    if (assetsArr != null) {
                        for (j in 0 until assetsArr.length()) {
                            val assetObj = assetsArr.optJSONObject(j) ?: continue
                            val assetName = assetObj.optString("name", "release-asset")
                            val dlCount = assetObj.optLong("download_count", 0L)
                            relDownloads += dlCount
                            totalDownloads += dlCount
                            if (i == 0) {
                                latestAssets.add(assetName to dlCount)
                            }
                        }
                    }
                    if (i == 0) {
                        latestTag = tag
                        latestTagDownloads = relDownloads
                    }
                }
            }

            val assetsJson = JSONArray().apply {
                latestAssets.forEach { (name, count) ->
                    put(JSONObject().put("name", name).put("count", count))
                }
            }.toString()
            val nowMs = System.currentTimeMillis()

            synchronized(lock) {
                prefs(context).edit()
                    .putLong("gh_total_downloads", totalDownloads)
                    .putString("gh_latest_tag", latestTag)
                    .putLong("gh_latest_downloads", latestTagDownloads)
                    .putInt("gh_stars", stars)
                    .putInt("gh_forks", forks)
                    .putInt("gh_watchers", watchers)
                    .putInt("gh_open_issues", openIssues)
                    .putInt("gh_releases_count", releasesCount)
                    .putString("gh_assets_json", assetsJson)
                    .putLong("gh_last_fetched_ms", nowMs)
                    .apply()
                loadState(context)
            }
        } catch (e: Exception) {
            val latestLocal = loadState(context)
            val errState = latestLocal.copy(
                github = latestLocal.github.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "خطا در اتصال به GitHub API"
                )
            )
            _state.value = errState
            errState
        }
    }

    private fun parseCountryMap(rawJson: String): Map<String, Long> = runCatching {
        val obj = JSONObject(rawJson)
        val out = LinkedHashMap<String, Long>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            out[k] = obj.optLong(k, 0L)
        }
        out
    }.getOrDefault(emptyMap())

    private fun parseAssetBreakdown(rawJson: String): List<Pair<String, Long>> = runCatching {
        val arr = JSONArray(rawJson)
        (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            val name = obj.optString("name", "").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            name to obj.optLong("count", 0L)
        }
    }.getOrDefault(emptyList())

    private fun parseRegisteredDevices(rawJson: String): List<RegisteredUserDevice> = runCatching {
        val arr = JSONArray(rawJson)
        (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            RegisteredUserDevice(
                deviceId = obj.optString("deviceId", ""),
                deviceModel = obj.optString("deviceModel", ""),
                manufacturer = obj.optString("manufacturer", ""),
                androidVersion = obj.optString("androidVersion", ""),
                appVersion = obj.optString("appVersion", ""),
                osType = obj.optString("osType", "Android"),
                abi = obj.optString("abi", ""),
                networkType = obj.optString("networkType", ""),
                telegramHandle = obj.optString("telegramHandle", ""),
                isOnline = obj.optBoolean("isOnline", false),
                isVpnConnected = obj.optBoolean("isVpnConnected", false),
                pingMs = obj.optLong("pingMs", 0L),
                activeConfigName = obj.optString("activeConfigName", ""),
                countryIso = obj.optString("countryIso", "IR"),
                countryNameFa = obj.optString("countryNameFa", "ایران"),
                countryFlag = obj.optString("countryFlag", "🇮🇷"),
                city = obj.optString("city", ""),
                isp = obj.optString("isp", ""),
                exitIp = obj.optString("exitIp", ""),
                uploadBytes = obj.optLong("uploadBytes", 0L),
                downloadBytes = obj.optLong("downloadBytes", 0L),
                totalBytes = obj.optLong("totalBytes", obj.optLong("uploadBytes", 0L) + obj.optLong("downloadBytes", 0L)),
                firstInstalledMs = obj.optLong("firstInstalledMs", 0L),
                lastActiveMs = obj.optLong("lastActiveMs", 0L),
                sessionDurationSecs = obj.optLong("sessionDurationSecs", 0L)
            )
        }
    }.getOrDefault(emptyList())

    private fun detectNetworkType(context: Context): String = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return@runCatching "Unknown"
        val net = cm.activeNetwork ?: return@runCatching "Offline"
        val caps = cm.getNetworkCapabilities(net) ?: return@runCatching "Unknown"
        when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Other"
        }
    }.getOrDefault("Unknown")
}
