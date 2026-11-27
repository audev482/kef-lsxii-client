package com.kef.lsxii.client

import com.kef.lsxii.api.KefApiTransport
import com.kef.lsxii.model.DiscoveredSpeaker
import com.kef.lsxii.model.values.KefValue
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit

/**
 * Discovers KEF speakers on the local network.
 *
 * Uses a multi-strategy approach to find KEF speakers:
 *
 * 1. **Network scan** (primary) — Detects local network interfaces, scans for hosts
 *    with an open HTTP port, then probes each with the KEF REST API to identify
 *    speakers and retrieve metadata. This is the most reliable method and works
 *    regardless of whether SSDP/mDNS is available on the network.
 *
 * 2. **SSDP multicast** (supplementary) — Sends UPnP M-SEARCH queries to discover
 *    devices that advertise via SSDP. Some networks block multicast traffic, so this
 *    is used as a supplementary method alongside the network scan.
 *
 * Discovery works both when speakers are **powered on** and in **standby mode**,
 * since KEF speakers maintain their network connection and REST API in standby.
 *
 * ## Usage
 *
 * ```kotlin
 * // Discover all KEF speakers on the network
 * val speakers = KefSpeakerDiscovery.discover()
 * speakers.forEach { println("Found: ${it.deviceName} at ${it.host}") }
 *
 * // Discover and automatically create a KefSpeaker client
 * val speaker = KefSpeakerDiscovery.discoverAndConnect()
 *     ?: error("No KEF speakers found on the network")
 * ```
 */
object KefSpeakerDiscovery {

    /** SSDP multicast address. */
    private const val SSDP_ADDRESS = "239.255.255.250"

    /** SSDP multicast port. */
    private const val SSDP_PORT = 1900

    /** Default KEF API port. */
    private const val DEFAULT_API_PORT = 80

    /** Strings that identify a KEF speaker in SSDP responses. */
    private val KEF_IDENTIFIERS = listOf("kef", "KEF")

    /** Known KEF model prefixes in SSDP responses. */
    private val KEF_MODEL_PATTERNS = listOf("LSX", "LS50", "LS60", "KC62", "KW1")

    /**
     * Short summary of detected IPv4 subnets for logging (e.g. Wear OS / Android logcat).
     * Empty list means no interface was used for scanning — discovery will find nothing.
     */
    fun describeLocalNetworkForLog(): String = formatLocalNetworkDescription(detectLocalSubnets())

    internal fun formatLocalNetworkDescription(subnets: List<SubnetInfo>): String {
        if (subnets.isEmpty()) {
            return "no routable IPv4 LAN subnets (Wi‑Fi off, VPN only, or interfaces filtered)"
        }
        return subnets.joinToString(prefix = "scan ", separator = "; ") { info ->
            val rangeDesc = if (info.prefixLength in 20..23) {
                val baseOctets = info.prefix.split(".")
                val blockCount = 1 shl (24 - info.prefixLength)
                val startThird = baseOctets.getOrNull(2)?.toIntOrNull()
                if (baseOctets.size == 3 && startThird != null) {
                    "${baseOctets[0]}.${baseOctets[1]}.$startThird–${startThird + blockCount - 1}.x"
                } else {
                    "${info.prefix}.x"
                }
            } else {
                "${info.prefix}.x"
            }
            "${info.interfaceName} ${info.address}/${info.prefixLength} → $rangeDesc"
        }
    }

    /**
     * Discover KEF speakers on the local network.
     *
     * Automatically detects local network interfaces and scans each subnet for
     * KEF speakers. Uses concurrent TCP port scanning followed by KEF API probing
     * to identify speakers and retrieve their metadata.
     *
     * Optionally also sends SSDP multicast queries as a supplementary discovery
     * method (some networks block multicast, so this may not find additional devices).
     *
     * @param timeoutMs Timeout for each individual probe in milliseconds (default 2000ms).
     * @param scanConcurrency Maximum number of concurrent port scan threads (default 100).
     * @param useSsdp Whether to also try SSDP discovery (default true).
     * @param ssdpTimeoutMs How long to listen for SSDP responses (default 3000ms).
     * @param apiPort The HTTP API port to scan for (default 80).
     * @return A list of [DiscoveredSpeaker] instances found on the network.
     */
    fun discover(
        timeoutMs: Long = 2000,
        scanConcurrency: Int = 100,
        useSsdp: Boolean = true,
        ssdpTimeoutMs: Long = 2000,
        apiPort: Int = DEFAULT_API_PORT
    ): List<DiscoveredSpeaker> {
        val found = ConcurrentHashMap<String, DiscoveredSpeaker>() // keyed by IP
        val subnets = detectLocalSubnets()

        // Launch SSDP discovery in background (runs concurrently with port scan)
        val ssdpFuture = if (useSsdp && subnets.isNotEmpty()) {
            val executor = Executors.newSingleThreadExecutor()
            val future = executor.submit(Callable {
                try {
                    ssdpDiscover(ssdpTimeoutMs, subnets.map { it.address })
                } catch (_: Exception) {
                    emptySet<String>()
                }
            })
            executor.shutdown()
            future
        } else null

        // Strategy 1: Network scan (primary, most reliable)
        for (subnet in subnets) {
            val hosts = enumerateSubnetHosts(subnet)
            val speakers = scanHosts(
                hosts = hosts,
                port = apiPort,
                probeTimeoutMs = timeoutMs,
                maxConcurrent = scanConcurrency
            )
            for (speaker in speakers) {
                found.putIfAbsent(speaker.host, speaker)
            }
        }

        // Strategy 2: Collect SSDP results (should be done by now since it ran in parallel)
        if (ssdpFuture != null) {
            try {
                val ssdpCandidates = ssdpFuture.get(ssdpTimeoutMs + 1000, TimeUnit.MILLISECONDS)
                for (candidate in ssdpCandidates) {
                    if (!found.containsKey(candidate)) {
                        val speaker = probeKefApi(candidate, apiPort, timeoutMs)
                        if (speaker != null) {
                            found.putIfAbsent(candidate, speaker)
                        }
                    }
                }
            } catch (_: Exception) {
                // SSDP failed or timed out, continue with scan results
            }
        }

        return found.values.toList().sortedBy { it.host }
    }

    /**
     * Discover KEF speakers and return the first one found, or null if none found.
     *
     * @param timeoutMs Timeout for each probe in milliseconds (default 2000ms).
     * @return The first [DiscoveredSpeaker] found, or null.
     */
    fun discoverOne(
        timeoutMs: Long = 2000
    ): DiscoveredSpeaker? {
        return discover(timeoutMs).firstOrNull()
    }

    /**
     * Discover KEF speakers and automatically create a [KefSpeaker] client
     * for the first one found.
     *
     * @param timeoutMs Timeout for each probe in milliseconds (default 2000ms).
     * @return A connected [KefSpeaker] instance, or null if no speakers found.
     */
    fun discoverAndConnect(
        timeoutMs: Long = 2000
    ): KefSpeaker? {
        val speaker = discoverOne(timeoutMs) ?: return null
        return KefSpeaker(speaker.host, speaker.port)
    }

    /**
     * Scan a specific subnet for KEF speakers.
     *
     * Performs a concurrent TCP port scan to find hosts with an open HTTP port,
     * then probes each with the KEF REST API to identify speakers and retrieve
     * metadata (device name, model, serial number, MAC address).
     *
     * @param subnet The subnet prefix (e.g., "192.168.1").
     * @param prefixLength The CIDR prefix length (default 24 for /24 subnet).
     * @param port The HTTP API port to scan (default 80).
     * @param probeTimeoutMs Timeout for each probe in milliseconds (default 2000ms).
     * @param maxConcurrent Maximum number of concurrent scan threads (default 100).
     * @return A list of [DiscoveredSpeaker] instances found.
     */
    fun scanSubnet(
        subnet: String,
        prefixLength: Int = 24,
        port: Int = DEFAULT_API_PORT,
        probeTimeoutMs: Long = 2000,
        maxConcurrent: Int = 100
    ): List<DiscoveredSpeaker> {
        val hosts = enumerateHosts(subnet, prefixLength)
        return scanHosts(hosts, port, probeTimeoutMs, maxConcurrent)
    }

    /**
     * Scan a specific list of host IP addresses for KEF speakers.
     */
    private fun scanHosts(
        hosts: List<String>,
        port: Int,
        probeTimeoutMs: Long,
        maxConcurrent: Int
    ): List<DiscoveredSpeaker> {
        if (hosts.isEmpty()) return emptyList()

        // Cap per-host TCP connect timeout so wider subnets (e.g. /22) finish promptly.
        val connectTimeoutMs = (probeTimeoutMs / 2).coerceIn(250L, 750L)

        // Phase 1: Fast TCP port scan to find hosts with open HTTP port
        val openHosts = portScanHosts(hosts, port, connectTimeoutMs, maxConcurrent)

        if (openHosts.isEmpty()) return emptyList()

        // Phase 2: Probe each open host with KEF API
        val executor = Executors.newFixedThreadPool(openHosts.size.coerceAtMost(maxConcurrent))
        val futures = openHosts.map { host ->
            executor.submit(Callable { probeKefApi(host, port, probeTimeoutMs) })
        }

        val speakers = futures.mapNotNull { future ->
            try {
                future.get(probeTimeoutMs + 2000, TimeUnit.MILLISECONDS)
            } catch (_: Exception) {
                null
            }
        }

        executor.shutdownNow()
        return speakers
    }

    /**
     * Scan a specific subnet by providing the full prefix string.
     *
     * Convenience overload that accepts a simple subnet prefix like "192.168.1"
     * and scans the full /24 range (1-254).
     *
     * @param subnet The subnet prefix (e.g., "192.168.1").
     * @param startHost The starting host number (default 1).
     * @param endHost The ending host number (default 254).
     * @param port The HTTP API port to scan (default 80).
     * @param probeTimeoutMs Timeout for each probe in milliseconds (default 2000ms).
     * @param maxConcurrent Maximum number of concurrent scan threads (default 100).
     * @return A list of [DiscoveredSpeaker] instances found.
     */
    fun scanSubnetRange(
        subnet: String,
        startHost: Int = 1,
        endHost: Int = 254,
        port: Int = DEFAULT_API_PORT,
        probeTimeoutMs: Long = 2000,
        maxConcurrent: Int = 100
    ): List<DiscoveredSpeaker> {
        val hosts = (startHost..endHost).map { "$subnet.$it" }
        return scanHosts(hosts, port, probeTimeoutMs, maxConcurrent)
    }

    // ── Network Interface Detection ─────────────────────────────────────

    /**
     * Detect local network interfaces and their subnets.
     *
     * Filters out loopback, link-local, and non-IPv4 addresses.
     * Returns subnet information for each active network interface.
     */
    internal fun detectLocalSubnets(): List<SubnetInfo> {
        val subnets = mutableListOf<SubnetInfo>()

        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return subnets

            for (iface in interfaces.asSequence()) {
                if (iface.isLoopback || !iface.isUp) continue

                // Skip point-to-point interfaces (VPNs, tunnels) — KEF speakers
                // are only reachable on local network interfaces
                if (iface.isPointToPoint) continue

                for (addr in iface.interfaceAddresses) {
                    val address = addr.address ?: continue

                    // Only IPv4
                    if (address !is Inet4Address) continue

                    // Skip loopback and link-local
                    if (address.isLoopbackAddress || address.isLinkLocalAddress) continue

                    val ip = address.hostAddress ?: continue
                    val prefixLength = addr.networkPrefixLength.toInt()

                    // Calculate subnet prefix
                    val ipBytes = address.address
                    val mask = (-1 shl (32 - prefixLength))
                    val ipInt = ((ipBytes[0].toInt() and 0xFF) shl 24) or
                            ((ipBytes[1].toInt() and 0xFF) shl 16) or
                            ((ipBytes[2].toInt() and 0xFF) shl 8) or
                            (ipBytes[3].toInt() and 0xFF)
                    val networkInt = ipInt and mask
                    val prefix = "${(networkInt shr 24) and 0xFF}.${(networkInt shr 16) and 0xFF}.${(networkInt shr 8) and 0xFF}"

                    subnets.add(SubnetInfo(
                        address = ip,
                        prefix = prefix,
                        prefixLength = prefixLength,
                        interfaceName = iface.displayName
                    ))
                }
            }
        } catch (_: Exception) {
            // If we can't detect interfaces, return empty
        }

        return subnets
    }

    // ── Port Scanning ───────────────────────────────────────────────────

    /**
     * Perform a concurrent TCP port scan on a list of host IP addresses.
     *
     * @return List of IP addresses with the specified port open.
     */
    private fun portScanHosts(
        hosts: List<String>,
        port: Int,
        timeoutMs: Long,
        maxConcurrent: Int
    ): List<String> {
        val executor = Executors.newFixedThreadPool(maxConcurrent.coerceAtMost(hosts.size).coerceAtLeast(1))
        val futures = hosts.map { host ->
            executor.submit(Callable {
                if (isPortOpen(host, port, timeoutMs)) host else null
            })
        }

        val openHosts = futures.mapNotNull { future ->
            try {
                // Each socket enforces timeoutMs internally; no premature queue-wait timeout.
                future.get()
            } catch (_: Exception) {
                null
            }
        }

        executor.shutdownNow()
        return openHosts
    }

    /**
     * Check if a TCP port is open on a host.
     */
    private fun isPortOpen(host: String, port: Int, timeoutMs: Long): Boolean {
        return try {
            val socket = java.net.Socket()
            socket.connect(InetSocketAddress(host, port), timeoutMs.toInt())
            socket.close()
            true
        } catch (_: Exception) {
            false
        }
    }

    // ── KEF API Probing ─────────────────────────────────────────────────

    /**
     * Probe a host's KEF REST API to check if it's a KEF speaker and retrieve metadata.
     *
     * Attempts to read the device name from the KEF API endpoint. If successful,
     * also retrieves model name, serial number, and MAC address.
     *
     * This works both when the speaker is powered on and in standby mode.
     *
     * @return A [DiscoveredSpeaker] with metadata if the host is a KEF speaker, null otherwise.
     */
    private fun probeKefApi(host: String, port: Int, timeoutMs: Long): DiscoveredSpeaker? {
        return try {
            val transport = KefApiTransport(host, port, timeoutMs, timeoutMs)
            try {
                // Primary check: read device name (lightweight, works in standby)
                val nameValue = transport.getData("settings:/deviceName")
                val deviceName = if (nameValue is KefValue.StringValue) nameValue.value else null

                // If we got a response, it's a KEF speaker — get more metadata
                val modelValue = try {
                    transport.getData("settings:/kef/host/modelName")
                } catch (_: Exception) { null }
                val modelName = if (modelValue is KefValue.StringValue) modelValue.value else null

                val serialValue = try {
                    transport.getData("settings:/kef/host/serialNumber")
                } catch (_: Exception) { null }
                val serialNumber = if (serialValue is KefValue.StringValue) serialValue.value else null

                val macValue = try {
                    transport.getData("settings:/system/primaryMacAddress")
                } catch (_: Exception) { null }
                val macAddress = if (macValue is KefValue.StringValue) macValue.value else null

                DiscoveredSpeaker(
                    host = host,
                    port = port,
                    deviceName = deviceName,
                    modelName = modelName,
                    serialNumber = serialNumber,
                    macAddress = macAddress
                )
            } finally {
                transport.close()
            }
        } catch (_: Exception) {
            null
        }
    }

    // ── SSDP Discovery (Supplementary) ──────────────────────────────────

    /**
     * Send SSDP M-SEARCH multicast queries and collect candidate IP addresses.
     *
     * This is a supplementary discovery method. Some networks block multicast
     * traffic, so this may not find any devices. The primary discovery method
     * (network scan) is more reliable.
     *
     * @param timeoutMs How long to listen for responses.
     * @param localAddresses Local IP addresses to bind to for sending.
     * @return Set of candidate IP addresses that may be KEF speakers.
     */
    private fun ssdpDiscover(timeoutMs: Long, localAddresses: List<String>): Set<String> {
        val candidates = mutableSetOf<String>()
        val searchTargets = listOf("ssdp:all", "upnp:rootdevice", "urn:schemas-upnp-org:device:MediaRenderer:1")

        for (localAddr in localAddresses) {
            try {
                val responses = sendSsdpSearches(searchTargets, timeoutMs, localAddr)
                for (response in responses) {
                    if (isKefSsdpResponse(response.second)) {
                        candidates.add(response.first)
                    }
                }
            } catch (_: Exception) {
                // Continue with other interfaces
            }
        }

        return candidates
    }

    /**
     * Send SSDP M-SEARCH queries for all search targets on a single socket bound
     * to [localAddress] and listen within a shared [timeoutMs] budget.
     */
    private fun sendSsdpSearches(
        searchTargets: List<String>,
        timeoutMs: Long,
        localAddress: String
    ): List<Pair<String, String>> {
        val responses = mutableListOf<Pair<String, String>>()

        // Bind to the specific local address so the queries go out the right interface
        val localAddr = InetAddress.getByName(localAddress)
        val socket = DatagramSocket(0, localAddr).apply {
            soTimeout = timeoutMs.toInt()
            reuseAddress = true
        }

        try {
            val group = InetAddress.getByName(SSDP_ADDRESS)
            val mx = (timeoutMs / 1000).coerceAtLeast(1)

            for (searchTarget in searchTargets) {
                val message = buildString {
                    append("M-SEARCH * HTTP/1.1\r\n")
                    append("HOST: $SSDP_ADDRESS:$SSDP_PORT\r\n")
                    append("MAN: \"ssdp:discover\"\r\n")
                    append("MX: $mx\r\n")
                    append("ST: $searchTarget\r\n")
                    append("USER-AGENT: KefLsxiiClient/1.0\r\n")
                    append("\r\n")
                }
                val sendData = message.toByteArray(Charsets.UTF_8)
                val sendPacket = DatagramPacket(sendData, sendData.size, group, SSDP_PORT)
                socket.send(sendPacket)
            }

            // Listen for unicast responses until the shared deadline expires
            val buffer = ByteArray(4096)
            val deadline = System.currentTimeMillis() + timeoutMs

            while (System.currentTimeMillis() < deadline) {
                try {
                    val receivePacket = DatagramPacket(buffer, buffer.size)
                    socket.soTimeout = (deadline - System.currentTimeMillis()).toInt().coerceAtLeast(100)
                    socket.receive(receivePacket)

                    val responseText = String(receivePacket.data, 0, receivePacket.length, Charsets.UTF_8)
                    val senderHost = receivePacket.address.hostAddress ?: continue
                    responses.add(senderHost to responseText)
                } catch (_: SocketTimeoutException) {
                    break
                }
            }
        } finally {
            socket.close()
        }

        return responses
    }

    /**
     * Check if an SSDP response text contains KEF identifiers.
     */
    private fun isKefSsdpResponse(responseText: String): Boolean {
        val lower = responseText.lowercase()
        return KEF_IDENTIFIERS.any { lower.contains(it.lowercase()) } ||
                KEF_MODEL_PATTERNS.any { lower.contains(it.lowercase()) }
    }

    // ── Utility ─────────────────────────────────────────────────────────

    /**
     * Enumerate all scannable host IPv4 addresses for a detected local [SubnetInfo].
     *
     * Supports standard `/24`, smaller subnets (`/25`..`/30`), and wider home/mesh
     * subnets such as `/22` (e.g., TP-Link Deco `192.168.68.0/22` covering `.68`–`.71`)
     * and `/23` (up to `/20`), prioritizing the device's own `/24` block first.
     * For very wide networks (`< /20`, e.g., `/16`), falls back to the local `/24`
     * containing [SubnetInfo.address] to keep scan time bounded.
     */
    internal fun enumerateSubnetHosts(subnet: SubnetInfo): List<String> {
        val ipInt = parseIpv4ToInt(subnet.address) ?: return enumerateHosts(subnet.prefix, subnet.prefixLength)
        val prefixLength = subnet.prefixLength
        if (prefixLength >= 31) return emptyList()

        // For huge subnets (< /20, e.g. /16), scan only the local /24 block around our own IP
        if (prefixLength < 20) {
            val localPrefix = intToIpv4(ipInt and 0xFFFFFF00.toInt()).substringBeforeLast('.')
            return (1..254).map { "$localPrefix.$it" }
        }

        val allHosts = enumerateHostsFromInt(ipInt, prefixLength)
        if (prefixLength >= 24) return allHosts

        // Prioritize hosts in the device's own /24 block first
        val localThirdPrefix = intToIpv4(ipInt and 0xFFFFFF00.toInt()).substringBeforeLast('.') + "."
        val (sameBlock, otherBlocks) = allHosts.partition { it.startsWith(localThirdPrefix) }
        return sameBlock + otherBlocks
    }

    /**
     * Enumerate all scannable host IPv4 addresses for a 3-octet [subnet] prefix
     * (e.g., `"192.168.68"`) and CIDR [prefixLength] (e.g., `24` or `22`).
     */
    internal fun enumerateHosts(subnet: String, prefixLength: Int): List<String> {
        if (prefixLength >= 31) return emptyList()
        val baseIpInt = parseIpv4ToInt("$subnet.0") ?: return emptyList()
        if (prefixLength < 20) {
            return (1..254).map { "$subnet.$it" }
        }
        return enumerateHostsFromInt(baseIpInt, prefixLength)
    }

    private fun enumerateHostsFromInt(ipInt: Int, prefixLength: Int): List<String> {
        val mask = if (prefixLength <= 0) 0 else (-1 shl (32 - prefixLength))
        val networkInt = ipInt and mask
        val broadcastInt = networkInt or mask.inv()
        val start = networkInt.toLong() and 0xFFFFFFFFL
        val end = broadcastInt.toLong() and 0xFFFFFFFFL
        if (end - start <= 1L) return emptyList()

        val result = ArrayList<String>((end - start - 1L).toInt())
        var cur = start + 1L
        while (cur < end) {
            result.add(intToIpv4(cur.toInt()))
            cur++
        }
        return result
    }

    private fun parseIpv4ToInt(ip: String): Int? {
        val parts = ip.split(".")
        if (parts.size != 4) return null
        var result = 0
        for (part in parts) {
            val octet = part.toIntOrNull() ?: return null
            if (octet !in 0..255) return null
            result = (result shl 8) or octet
        }
        return result
    }

    private fun intToIpv4(value: Int): String =
        "${(value ushr 24) and 0xFF}.${(value ushr 16) and 0xFF}.${(value ushr 8) and 0xFF}.${value and 0xFF}"

    // ── Internal Data Classes ───────────────────────────────────────────

    /**
     * Information about a local network subnet.
     */
    internal data class SubnetInfo(
        /** The local IP address on this interface. */
        val address: String,
        /** The subnet prefix (first 3 octets, e.g., "192.168.1"). */
        val prefix: String,
        /** The CIDR prefix length (e.g., 24 for /24). */
        val prefixLength: Int,
        /** The network interface name. */
        val interfaceName: String
    )
}
