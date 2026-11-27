package com.rajnish.lanscanner

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class CachedScanResult(
    val timestampMs: Long,
    val networkInfo: NetworkInfo?,
    val devices: List<LanDevice>
)

/**
 * Persists the latest LAN scan into Android's private app data directory (`context.filesDir`)
 * so RScanner launches instantaneously with cached results without auto-scanning.
 */
class ScanCacheStore(context: Context) {
    private val cacheFile = File(context.filesDir, "rscanner_last_scan.json")

    fun save(info: NetworkInfo?, devices: List<LanDevice>, timestampMs: Long = System.currentTimeMillis()) {
        runCatching {
            val root = JSONObject().apply {
                put("timestampMs", timestampMs)
                if (info != null) {
                    put("networkInfo", JSONObject().apply {
                        put("localIp", info.localIp)
                        put("subnetPrefix", info.subnetPrefix)
                        put("subnetCidr", info.subnetCidr)
                        put("gatewayIp", info.gatewayIp)
                        put("interfaceName", info.interfaceName)
                        put("dnsServers", JSONArray(info.dnsServers))
                    })
                }
                val devArr = JSONArray()
                for (d in devices) {
                    devArr.put(JSONObject().apply {
                        put("ip", d.ip)
                        put("hostname", d.hostname)
                        put("mdnsName", d.mdnsName)
                        put("mac", d.mac)
                        put("autoNote", d.autoNote)
                        put("customNote", d.customNote)
                        if (d.latencyMs != null) put("latencyMs", d.latencyMs)
                        put("isGateway", d.isGateway)
                        put("isSelf", d.isSelf)
                        put("openPorts", JSONArray(d.openPorts))
                        put("sources", JSONArray(d.sources))
                    })
                }
                put("devices", devArr)
            }
            cacheFile.writeText(root.toString())
        }
    }

    fun load(notesStore: NotesStore): CachedScanResult? {
        if (!cacheFile.exists()) return null
        return runCatching {
            val root = JSONObject(cacheFile.readText())
            val ts = root.optLong("timestampMs", 0L)
            val infoObj = root.optJSONObject("networkInfo")
            val info = infoObj?.let {
                val dnsArr = it.optJSONArray("dnsServers")
                val dnsList = mutableListOf<String>()
                if (dnsArr != null) {
                    for (i in 0 until dnsArr.length()) dnsList.add(dnsArr.optString(i))
                }
                NetworkInfo(
                    localIp = it.optString("localIp"),
                    subnetPrefix = it.optString("subnetPrefix"),
                    subnetCidr = it.optString("subnetCidr"),
                    gatewayIp = it.optString("gatewayIp"),
                    dnsServers = dnsList,
                    interfaceName = it.optString("interfaceName", "wlan0")
                )
            }
            val devArr = root.optJSONArray("devices") ?: JSONArray()
            val devices = mutableListOf<LanDevice>()
            for (i in 0 until devArr.length()) {
                val o = devArr.getJSONObject(i)
                val ip = o.optString("ip")
                val hostname = o.optString("hostname", "Unknown")
                val mac = o.optString("mac", "")
                val portsArr = o.optJSONArray("openPorts")
                val ports = mutableListOf<Int>()
                if (portsArr != null) {
                    for (j in 0 until portsArr.length()) ports.add(portsArr.optInt(j))
                }
                val srcArr = o.optJSONArray("sources")
                val sources = mutableListOf<String>()
                if (srcArr != null) {
                    for (j in 0 until srcArr.length()) sources.add(srcArr.optString(j))
                }
                val savedNote = notesStore.getNote(ip, hostname, mac)
                devices.add(
                    LanDevice(
                        ip = ip,
                        hostname = hostname,
                        mdnsName = o.optString("mdnsName", ""),
                        mac = mac,
                        autoNote = o.optString("autoNote", "Network device"),
                        customNote = savedNote.ifBlank { o.optString("customNote", "") },
                        latencyMs = if (o.has("latencyMs")) o.optLong("latencyMs") else null,
                        isGateway = o.optBoolean("isGateway", false),
                        isSelf = o.optBoolean("isSelf", false),
                        openPorts = ports,
                        sources = sources
                    )
                )
            }
            CachedScanResult(timestampMs = ts, networkInfo = info, devices = devices)
        }.getOrNull()
    }

    fun clear() {
        runCatching { if (cacheFile.exists()) cacheFile.delete() }
    }
}
