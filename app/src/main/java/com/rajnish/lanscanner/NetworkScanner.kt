package com.rajnish.lanscanner

import android.content.Context
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStreamReader
import java.net.ConnectException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class NetworkInfo(
    val localIp: String,
    val subnetPrefix: String,
    val subnetCidr: String,
    val gatewayIp: String,
    val dnsServers: List<String>,
    val interfaceName: String
)

data class LanDevice(
    val ip: String,
    val hostname: String,
    val mdnsName: String,
    val mac: String,
    val autoNote: String,
    val customNote: String = "",
    val latencyMs: Long? = null,
    val isGateway: Boolean = false,
    val isSelf: Boolean = false,
    val openPorts: List<Int> = emptyList(),
    val sources: List<String> = emptyList()
)

data class ScanProgress(
    val completed: Int,
    val total: Int,
    val phase: String
)

class NetworkScanner(private val context: Context) {

    fun getNetworkInfo(): NetworkInfo? {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = cm.activeNetwork
        val linkProps = activeNetwork?.let { cm.getLinkProperties(it) }

        var localIp: String? = null
        var prefixLen = 24
        var gatewayIp: String? = null
        val dnsList = mutableListOf<String>()
        var ifaceName = linkProps?.interfaceName ?: "wlan0"

        if (linkProps != null) {
            for (la in linkProps.linkAddresses) {
                val addr = la.address
                if (addr is Inet4Address && !addr.isLoopbackAddress) {
                    localIp = addr.hostAddress
                    prefixLen = la.prefixLength
                    break
                }
            }
            for (route in linkProps.routes) {
                val gw = route.gateway
                if (route.isDefaultRoute && gw is Inet4Address) {
                    gatewayIp = gw.hostAddress
                    break
                }
            }
            for (dns in linkProps.dnsServers) {
                if (dns is Inet4Address) {
                    dns.hostAddress?.let { dnsList.add(it) }
                }
            }
        }

        // Fallback to NetworkInterface enumeration
        if (localIp == null) {
            runCatching {
                val ifaces = NetworkInterface.getNetworkInterfaces()
                while (ifaces.hasMoreElements()) {
                    val nif = ifaces.nextElement()
                    if (!nif.isUp || nif.isLoopback) continue
                    val addrs = nif.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            localIp = addr.hostAddress
                            ifaceName = nif.name
                            break
                        }
                    }
                    if (localIp != null) break
                }
            }
        }

        val ip = localIp ?: return null
        val parts = ip.split(".")
        if (parts.size != 4) return null
        val subnetPrefix = "${parts[0]}.${parts[1]}.${parts[2]}"
        val gw = gatewayIp ?: "$subnetPrefix.1"
        if (dnsList.isEmpty()) dnsList.add(gw)

        return NetworkInfo(
            localIp = ip,
            subnetPrefix = subnetPrefix,
            subnetCidr = "$subnetPrefix.0/$prefixLen",
            gatewayIp = gw,
            dnsServers = dnsList,
            interfaceName = ifaceName
        )
    }

    suspend fun scanNetwork(
        notesStore: NotesStore,
        onProgress: (ScanProgress) -> Unit
    ): Pair<NetworkInfo?, List<LanDevice>> = withContext(Dispatchers.IO) {
        val info = getNetworkInfo() ?: return@withContext Pair(null, emptyList())

        val aliveMap = ConcurrentHashMap<String, MutableList<String>>()
        val latencyMap = ConcurrentHashMap<String, Long>()
        val openPortsMap = ConcurrentHashMap<String, List<Int>>()
        val mdnsHostMap = ConcurrentHashMap<String, String>()
        val mdnsServicesMap = ConcurrentHashMap<String, MutableSet<String>>()

        // Always include self and gateway
        aliveMap.computeIfAbsent(info.localIp) { mutableListOf() }.add("Self")
        aliveMap.computeIfAbsent(info.gatewayIp) { mutableListOf() }.add("Gateway")

        // Phase 1: Parallel active sweep (ICMP + quick TCP probes) + mDNS passive/active listener
        onProgress(ScanProgress(0, 254, "Sweeping ${info.subnetCidr}…"))

        val doneCount = AtomicInteger(0)
        val semaphore = Semaphore(64)

        coroutineScope {
            // Run mDNS discovery in parallel with subnet sweep
            val mdnsJob = async(Dispatchers.IO) {
                discoverMdnsDevices(info.subnetPrefix, mdnsHostMap, mdnsServicesMap)
            }

            val sweepJobs = (1..254).map { host ->
                async(Dispatchers.IO) {
                    val targetIp = "${info.subnetPrefix}.$host"
                    semaphore.withPermit {
                        if (targetIp != info.localIp) {
                            val icmpStart = System.currentTimeMillis()
                            val reachable = runCatching {
                                InetAddress.getByName(targetIp).isReachable(320)
                            }.getOrDefault(false)
                            val icmpMs = (System.currentTimeMillis() - icmpStart).coerceAtLeast(1L)

                            val (tcpAlive, openPorts, tcpMs) = probeTcpPorts(targetIp)

                            if (reachable || tcpAlive) {
                                val sources = aliveMap.computeIfAbsent(targetIp) { mutableListOf() }
                                if (reachable) sources.add("ICMP")
                                if (tcpAlive) sources.add("TCP")
                                val bestLatency = when {
                                    reachable && tcpMs != null -> minOf(icmpMs, tcpMs)
                                    reachable -> icmpMs
                                    else -> tcpMs ?: 1L
                                }
                                latencyMap.putIfAbsent(targetIp, bestLatency.coerceAtLeast(1L))
                                if (openPorts.isNotEmpty()) {
                                    openPortsMap[targetIp] = openPorts
                                }
                            }
                        }
                        val c = doneCount.incrementAndGet()
                        if (c % 8 == 0 || c == 254) {
                            onProgress(ScanProgress(c, 254, "Sweeping ${info.subnetCidr} ($c/254)…"))
                        }
                    }
                }
            }
            sweepJobs.awaitAll()
            mdnsJob.await()
        }

        // Add any sleeping devices discovered via mDNS (restricted to local subnet only!)
        for ((ip, _) in mdnsHostMap) {
            if (ip.startsWith("${info.subnetPrefix}.")) {
                aliveMap.computeIfAbsent(ip) { mutableListOf() }.add("mDNS")
            }
        }

        // Phase 2: Read ARP/neighbor table (works on Android <= 10 or privileged/OEM builds)
        onProgress(ScanProgress(254, 254, "Resolving hostnames & MACs…"))
        val arpMap = readArpTable()
        for (ip in arpMap.keys) {
            if (ip.startsWith("${info.subnetPrefix}.")) {
                aliveMap.computeIfAbsent(ip) { mutableListOf() }.add("ARP")
            }
        }
        val localMac = getLocalMacAddress(info.interfaceName)

        // Phase 3: Parallel hostname resolution (Router PTR DNS + mDNS PTR + NetBIOS + Java rDNS)
        val discoveredIps = aliveMap.keys.sortedBy { it.substringAfterLast(".").toIntOrNull() ?: 0 }
        val resolveSem = Semaphore(24)

        val devices = coroutineScope {
            discoveredIps.map { ip ->
                async(Dispatchers.IO) {
                    resolveSem.withPermit {
                        val isSelf = ip == info.localIp
                        val isGateway = ip == info.gatewayIp

                        val rdns = resolveReverseDnsUdp(ip, info.gatewayIp)
                            ?: info.dnsServers.firstNotNullOfOrNull { dns ->
                                if (dns != info.gatewayIp) resolveReverseDnsUdp(ip, dns) else null
                            }
                            ?: runCatching {
                                val h = InetAddress.getByName(ip).canonicalHostName
                                if (h != ip) h.removeSuffix(".") else null
                            }.getOrNull()

                        val mdns = mdnsHostMap[ip] ?: resolveMdnsReversePtr(ip)
                        val nbResult = if (!isSelf && !isGateway) {
                            resolveNetbiosInfo(ip)
                        } else null
                        val netbios = nbResult?.first
                        val netbiosMac = nbResult?.second

                        val displayHost = when {
                            isSelf -> rdns ?: "${Build.MANUFACTURER} ${Build.MODEL}".trim()
                            !rdns.isNullOrBlank() -> rdns.removeSuffix(".")
                            !mdns.isNullOrBlank() -> mdns.removeSuffix(".")
                            !netbios.isNullOrBlank() -> netbios
                            isGateway -> "gateway"
                            else -> "Unknown"
                        }

                        val rawMac = when {
                            isSelf -> localMac ?: arpMap[ip]
                            else -> arpMap[ip] ?: netbiosMac
                        }
                        val macDisplay = when {
                            !rawMac.isNullOrBlank() && rawMac != "02:00:00:00:00:00" -> rawMac.lowercase()
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> "Restricted (Android 11+)"
                            else -> "Unavailable"
                        }

                        val ports = openPortsMap[ip] ?: emptyList()
                        val mdnsServices = mdnsServicesMap[ip]?.toList() ?: emptyList()
                        val autoNote = inferAutoNote(
                            isSelf = isSelf,
                            isGateway = isGateway,
                            hostname = displayHost,
                            mdnsName = mdns ?: "",
                            mac = rawMac ?: "",
                            openPorts = ports,
                            mdnsServices = mdnsServices
                        )

                        val customNote = notesStore.getNote(ip, displayHost, macDisplay)
                        LanDevice(
                            ip = ip,
                            hostname = displayHost,
                            mdnsName = mdns?.removeSuffix(".") ?: "",
                            mac = macDisplay,
                            autoNote = autoNote,
                            customNote = customNote,
                            latencyMs = if (isSelf) 0L else latencyMap[ip],
                            isGateway = isGateway,
                            isSelf = isSelf,
                            openPorts = ports,
                            sources = aliveMap[ip]?.distinct() ?: emptyList()
                        )
                    }
                }
            }.awaitAll()
        }

        Pair(info, devices)
    }

    /**
     * Quick on-demand RTT ping for a single device (used in the device detail sheet).
     */
    suspend fun pingDevice(ip: String): Long? = withContext(Dispatchers.IO) {
        val t0 = System.currentTimeMillis()
        val ok = runCatching { InetAddress.getByName(ip).isReachable(800) }.getOrDefault(false)
        if (ok) return@withContext (System.currentTimeMillis() - t0).coerceAtLeast(1L)
        val (tcpAlive, _, tcpMs) = probeTcpPorts(ip)
        if (tcpAlive) tcpMs ?: 1L else null
    }

    /**
     * Probes common LAN TCP ports. Both a successful connect AND an immediate
     * ECONNREFUSED ("Connection refused") prove the host IP is alive on the LAN.
     */
    private fun probeTcpPorts(ip: String): Triple<Boolean, List<Int>, Long?> {
        val ports = intArrayOf(80, 443, 53, 22, 445, 8080, 5555, 62078)
        var alive = false
        var bestMs: Long? = null
        val open = mutableListOf<Int>()
        for (port in ports) {
            val socket = Socket()
            val t0 = System.currentTimeMillis()
            try {
                socket.connect(InetSocketAddress(ip, port), 160)
                val dt = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
                alive = true
                if (bestMs == null || dt < bestMs) bestMs = dt
                open.add(port)
            } catch (e: ConnectException) {
                val dt = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
                alive = true
                if (bestMs == null || dt < bestMs) bestMs = dt
            } catch (_: Exception) {
                // Timeout or unreachable
            } finally {
                runCatching { socket.close() }
            }
            if (alive && open.size >= 2) break
        }
        return Triple(alive, open, bestMs)
    }

    /**
     * Sends a raw DNS PTR query (e.g. 45.1.168.192.in-addr.arpa) directly to the router DNS (UDP 53).
     * Mirrors `dig -x <ip> @192.168.1.1`.
     */
    private fun resolveReverseDnsUdp(ip: String, dnsServer: String): String? {
        val parts = ip.split(".")
        if (parts.size != 4) return null
        val ptrName = "${parts[3]}.${parts[2]}.${parts[1]}.${parts[0]}.in-addr.arpa"
        return queryDnsPtr(ptrName, dnsServer, 53, 500)
    }

    private fun resolveMdnsReversePtr(ip: String): String? {
        val parts = ip.split(".")
        if (parts.size != 4) return null
        val ptrName = "${parts[3]}.${parts[2]}.${parts[1]}.${parts[0]}.in-addr.arpa"
        return queryDnsPtr(ptrName, "224.0.0.251", 5353, 450)
    }

    private fun queryDnsPtr(qname: String, server: String, port: Int, timeoutMs: Int): String? {
        return runCatching {
            val query = buildDnsQuery(qname, 12) // Type PTR = 12
            DatagramSocket().use { socket ->
                socket.soTimeout = timeoutMs
                val addr = InetAddress.getByName(server)
                socket.send(DatagramPacket(query, query.size, addr, port))
                val buf = ByteArray(512)
                val resp = DatagramPacket(buf, buf.size)
                socket.receive(resp)
                parseDnsPtrResponse(buf, resp.length)
            }
        }.getOrNull()
    }

    private fun buildDnsQuery(domain: String, qtype: Int): ByteArray {
        val out = ByteArrayOutputStream()
        // Transaction ID
        out.write(0x13); out.write(0x37)
        // Flags: standard query, recursion desired
        out.write(0x01); out.write(0x00)
        // QDCOUNT = 1, ANCOUNT = 0, NSCOUNT = 0, ARCOUNT = 0
        out.write(0x00); out.write(0x01)
        out.write(0x00); out.write(0x00)
        out.write(0x00); out.write(0x00)
        out.write(0x00); out.write(0x00)
        for (label in domain.split(".")) {
            val bytes = label.toByteArray(Charsets.UTF_8)
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0x00) // Root label
        out.write((qtype shr 8) and 0xFF); out.write(qtype and 0xFF)
        out.write(0x00); out.write(0x01) // Class IN
        return out.toByteArray()
    }

    private fun parseDnsPtrResponse(buf: ByteArray, len: Int): String? {
        if (len < 12) return null
        val qdCount = ((buf[4].toInt() and 0xFF) shl 8) or (buf[5].toInt() and 0xFF)
        val anCount = ((buf[6].toInt() and 0xFF) shl 8) or (buf[7].toInt() and 0xFF)
        if (anCount == 0) return null

        var pos = 12
        repeat(qdCount) {
            pos = skipDnsName(buf, pos, len)
            pos += 4
        }
        repeat(anCount) {
            if (pos >= len) return null
            pos = skipDnsName(buf, pos, len)
            if (pos + 10 > len) return null
            val type = ((buf[pos].toInt() and 0xFF) shl 8) or (buf[pos + 1].toInt() and 0xFF)
            val rdLen = ((buf[pos + 8].toInt() and 0xFF) shl 8) or (buf[pos + 9].toInt() and 0xFF)
            pos += 10
            if (type == 12 && pos + rdLen <= len) {
                return readDnsName(buf, pos, len).first.ifBlank { null }
            }
            pos += rdLen
        }
        return null
    }

    private fun skipDnsName(buf: ByteArray, start: Int, len: Int): Int {
        var pos = start
        while (pos < len) {
            val b = buf[pos].toInt() and 0xFF
            if (b == 0) return pos + 1
            if ((b and 0xC0) == 0xC0) return pos + 2
            pos += b + 1
        }
        return pos
    }

    private fun readDnsName(buf: ByteArray, start: Int, len: Int): Pair<String, Int> {
        val sb = StringBuilder()
        var pos = start
        var jumped = false
        var endPos = start
        var guard = 0
        while (pos < len && guard++ < 64) {
            val b = buf[pos].toInt() and 0xFF
            if (b == 0) {
                if (!jumped) endPos = pos + 1
                break
            }
            if ((b and 0xC0) == 0xC0) {
                if (pos + 1 >= len) break
                val ptr = ((b and 0x3F) shl 8) or (buf[pos + 1].toInt() and 0xFF)
                if (!jumped) endPos = pos + 2
                pos = ptr
                jumped = true
            } else {
                if (sb.isNotEmpty()) sb.append('.')
                val end = (pos + 1 + b).coerceAtMost(len)
                sb.append(String(buf, pos + 1, end - (pos + 1), Charsets.UTF_8))
                pos = end
            }
        }
        return Pair(sb.toString(), endPos)
    }

    /**
     * Sends mDNS service queries on 224.0.0.251:5353 and listens for 1.8s to catch
     * devices advertising Bonjour/Avahi/Android Nearby/ADB/Cast/AirPlay records.
     */
    private fun discoverMdnsDevices(
        subnetPrefix: String,
        hostMap: ConcurrentHashMap<String, String>,
        servicesMap: ConcurrentHashMap<String, MutableSet<String>>
    ) {
        val wifiMgr = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val lock = wifiMgr?.createMulticastLock("lan_scanner_mdns")?.apply {
            setReferenceCounted(false)
            runCatching { acquire() }
        }
        try {
            val group = InetAddress.getByName("224.0.0.251")
            MulticastSocket(5353).use { socket ->
                socket.reuseAddress = true
                socket.soTimeout = 350
                runCatching { socket.joinGroup(group) }

                val queries = listOf(
                    "_services._dns-sd._udp.local",
                    "_adb-tls-connect._tcp.local",
                    "_googlecast._tcp.local",
                    "_airplay._tcp.local",
                    "_http._tcp.local",
                    "_smb._tcp.local",
                    "_workstation._tcp.local"
                )
                for (q in queries) {
                    val pkt = buildDnsQuery(q, 12)
                    runCatching { socket.send(DatagramPacket(pkt, pkt.size, group, 5353)) }
                }

                val deadline = System.currentTimeMillis() + 1800L
                val buf = ByteArray(1500)
                while (System.currentTimeMillis() < deadline) {
                    val pkt = DatagramPacket(buf, buf.size)
                    try {
                        socket.receive(pkt)
                        val senderIp = pkt.address?.hostAddress ?: continue
                        if (!senderIp.startsWith("$subnetPrefix.")) continue
                        parseMdnsPacket(buf, pkt.length, senderIp, hostMap, servicesMap)
                    } catch (_: Exception) {
                        // Timeout slice, loop until deadline
                    }
                }
                runCatching { socket.leaveGroup(group) }
            }
        } catch (_: Exception) {
        } finally {
            runCatching { lock?.release() }
        }
    }

    private fun parseMdnsPacket(
        buf: ByteArray,
        len: Int,
        senderIp: String,
        hostMap: ConcurrentHashMap<String, String>,
        servicesMap: ConcurrentHashMap<String, MutableSet<String>>
    ) {
        if (len < 12) return
        val qd = ((buf[4].toInt() and 0xFF) shl 8) or (buf[5].toInt() and 0xFF)
        val totalRr = (((buf[6].toInt() and 0xFF) shl 8) or (buf[7].toInt() and 0xFF)) +
            (((buf[8].toInt() and 0xFF) shl 8) or (buf[9].toInt() and 0xFF)) +
            (((buf[10].toInt() and 0xFF) shl 8) or (buf[11].toInt() and 0xFF))

        var pos = 12
        repeat(qd) {
            pos = skipDnsName(buf, pos, len)
            pos += 4
        }
        repeat(totalRr) {
            if (pos >= len) return
            val (name, nextPos) = readDnsName(buf, pos, len)
            pos = nextPos
            if (pos + 10 > len) return
            val type = ((buf[pos].toInt() and 0xFF) shl 8) or (buf[pos + 1].toInt() and 0xFF)
            val rdLen = ((buf[pos + 8].toInt() and 0xFF) shl 8) or (buf[pos + 9].toInt() and 0xFF)
            pos += 10
            if (pos + rdLen > len) return

            if (type == 1 && rdLen == 4) {
                // A record -> IPv4 address + .local hostname
                val ip = "${buf[pos].toInt() and 0xFF}.${buf[pos + 1].toInt() and 0xFF}." +
                    "${buf[pos + 2].toInt() and 0xFF}.${buf[pos + 3].toInt() and 0xFF}"
                if (name.endsWith(".local", ignoreCase = true)) {
                    hostMap.putIfAbsent(ip, name)
                }
            } else if (type == 12) {
                // PTR record -> service label
                val svc = readDnsName(buf, pos, len).first
                if (svc.isNotBlank()) {
                    servicesMap.computeIfAbsent(senderIp) { mutableSetOf() }.add(svc)
                }
            }
            pos += rdLen
        }
    }

    /**
     * NetBIOS NBSTAT (UDP 137) query for Windows/Samba hostnames + embedded 6-byte MAC address.
     */
    private fun resolveNetbiosInfo(ip: String): Pair<String?, String?>? {
        val nbstat = byteArrayOf(
            0x80.toByte(), 0x94.toByte(), 0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0x20, 0x43, 0x4b, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41,
            0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41,
            0x41, 0x41, 0x41, 0x00, 0x00, 0x21, 0x00, 0x01
        )
        return runCatching {
            DatagramSocket().use { socket ->
                socket.soTimeout = 280
                val addr = InetAddress.getByName(ip)
                socket.send(DatagramPacket(nbstat, nbstat.size, addr, 137))
                val buf = ByteArray(512)
                val resp = DatagramPacket(buf, buf.size)
                socket.receive(resp)
                if (resp.length < 57) return null
                val numNames = buf[56].toInt() and 0xFF
                var offset = 57
                var foundName: String? = null
                repeat(numNames) {
                    if (offset + 18 > resp.length) return@repeat
                    val name = String(buf, offset, 15, Charsets.US_ASCII).trim()
                    val suffix = buf[offset + 15].toInt() and 0xFF
                    val flags = ((buf[offset + 16].toInt() and 0xFF) shl 8) or (buf[offset + 17].toInt() and 0xFF)
                    val isGroup = (flags and 0x8000) != 0
                    if (foundName == null && suffix == 0x00 && !isGroup && name.isNotBlank()) {
                        foundName = name
                    }
                    offset += 18
                }
                // Parse 6-byte MAC address (unitId) immediately after the name table
                val mac = if (offset + 6 <= resp.length) {
                    val m = (0 until 6).joinToString(":") { "%02x".format(buf[offset + it].toInt() and 0xFF) }
                    if (m != "00:00:00:00:00:00") m else null
                } else null
                if (foundName != null || mac != null) Pair(foundName, mac) else null
            }
        }.getOrNull()
    }

    /**
     * Attempts to read kernel ARP / neighbor table via `ip neigh` and `/proc/net/arp`.
     * Gracefully returns empty map on Android 11+ where SELinux restricts ARP table reads.
     */
    private fun readArpTable(): Map<String, String> {
        val result = mutableMapOf<String, String>()
        // 1. Try `ip -4 neigh show`
        runCatching {
            val proc = ProcessBuilder("ip", "-4", "neigh", "show").redirectErrorStream(true).start()
            BufferedReader(InputStreamReader(proc.inputStream)).useLines { lines ->
                val regex = Regex("""^(\d+\.\d+\.\d+\.\d+)\s+.*lladdr\s+([0-9a-fA-F:]{17})""")
                lines.forEach { line ->
                    if (!line.contains("FAILED") && !line.contains("INCOMPLETE")) {
                        val m = regex.find(line)
                        if (m != null) {
                            result[m.groupValues[1]] = m.groupValues[2].lowercase()
                        }
                    }
                }
            }
            proc.waitFor()
        }
        // 2. Fallback to `/proc/net/arp`
        if (result.isEmpty()) {
            runCatching {
                val arpFile = File("/proc/net/arp")
                if (arpFile.canRead()) {
                    arpFile.readLines().drop(1).forEach { line ->
                        val cols = line.trim().split(Regex("\\s+"))
                        if (cols.size >= 4 && cols[3] != "00:00:00:00:00:00") {
                            result[cols[0]] = cols[3].lowercase()
                        }
                    }
                }
            }
        }
        return result
    }

    private fun getLocalMacAddress(ifaceName: String): String? {
        return runCatching {
            val nif = NetworkInterface.getByName(ifaceName) ?: return null
            val bytes = nif.hardwareAddress ?: return null
            bytes.joinToString(":") { "%02x".format(it) }
        }.getOrNull()
    }

    private fun inferAutoNote(
        isSelf: Boolean,
        isGateway: Boolean,
        hostname: String,
        mdnsName: String,
        mac: String,
        openPorts: List<Int>,
        mdnsServices: List<String>
    ): String {
        val parts = mutableListOf<String>()
        val lower = "$hostname $mdnsName ${mdnsServices.joinToString(" ")}".lowercase()

        val samsungSeriesRegex = Regex("""(^|[-_\s])(a|s|m|f|z)\d{2}(s|u|e|fe|5g)?($|[-_\s])""")
        when {
            isGateway -> parts.add("Router / Default gateway")
            isSelf -> parts.add("This device (${Build.MODEL})")
            lower.contains("samsung") || lower.contains("galaxy") || samsungSeriesRegex.containsMatchIn(lower) ->
                parts.add("Samsung / Android phone")
            lower.contains("android") || lower.contains("oneplus") || lower.contains("pixel") ||
                lower.contains("redmi") || lower.contains("xiaomi") || lower.contains("poco") ||
                lower.contains("realme") || lower.contains("vivo") || lower.contains("oppo") ||
                lower.contains("nothing") || lower.contains("honor") || lower.contains("adb-tls") ->
                parts.add("Android phone")
            lower.contains("iphone") || lower.contains("ipad") || lower.contains("macbook") ||
                lower.contains("airplay") || 62078 in openPorts -> parts.add("Apple device")
            lower.contains("fedora") || lower.contains("ubuntu") || lower.contains("linux") ->
                parts.add("Linux computer")
            lower.contains("windows") || lower.contains("desktop-") || 445 in openPorts ->
                parts.add("PC / SMB host")
            lower.contains("googlecast") || lower.contains("chromecast") || lower.contains("bravia") ||
                lower.contains("webos") || lower.contains("tizen") || lower.contains("tv") ->
                parts.add("Smart TV / Cast")
            22 in openPorts -> parts.add("SSH host")
            80 in openPorts || 443 in openPorts -> parts.add("Web / IoT device")
        }

        if (mac.length >= 8 && !mac.startsWith("Restricted")) {
            val oui = mac.substring(0, 8).uppercase()
            val secondChar = oui.getOrNull(1)
            if (secondChar in listOf('2', '6', 'A', 'E')) {
                parts.add("Randomized MAC")
            }
        }

        return if (parts.isEmpty()) "Network device" else parts.joinToString(" • ")
    }
}
