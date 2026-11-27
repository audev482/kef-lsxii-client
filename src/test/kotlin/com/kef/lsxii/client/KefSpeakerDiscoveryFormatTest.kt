package com.kef.lsxii.client

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KefSpeakerDiscoveryFormatTest {

    @Test
    fun formatLocalNetworkDescription_empty() {
        assertEquals(
            "no routable IPv4 LAN subnets (Wi‑Fi off, VPN only, or interfaces filtered)",
            KefSpeakerDiscovery.formatLocalNetworkDescription(emptyList())
        )
    }

    @Test
    fun formatLocalNetworkDescription_oneSubnet() {
        val text = KefSpeakerDiscovery.formatLocalNetworkDescription(
            listOf(
                KefSpeakerDiscovery.SubnetInfo(
                    address = "192.168.1.5",
                    prefix = "192.168.1",
                    prefixLength = 24,
                    interfaceName = "wlan0"
                )
            )
        )
        assertTrue(text.startsWith("scan "))
        assertTrue(text.contains("wlan0"))
        assertTrue(text.contains("192.168.1.5/24"))
        assertTrue(text.contains("192.168.1.x"))
    }

    @Test
    fun formatLocalNetworkDescription_slash22Subnet() {
        val text = KefSpeakerDiscovery.formatLocalNetworkDescription(
            listOf(
                KefSpeakerDiscovery.SubnetInfo(
                    address = "192.168.68.120",
                    prefix = "192.168.68",
                    prefixLength = 22,
                    interfaceName = "wlan0"
                )
            )
        )
        assertTrue(text.contains("192.168.68.120/22"))
        assertTrue(text.contains("192.168.68–71.x"))
    }

    @Test
    fun enumerateSubnetHosts_slash24() {
        val hosts = KefSpeakerDiscovery.enumerateSubnetHosts(
            KefSpeakerDiscovery.SubnetInfo("192.168.1.5", "192.168.1", 24, "wlan0")
        )
        assertEquals(254, hosts.size)
        assertEquals("192.168.1.1", hosts.first())
        assertEquals("192.168.1.254", hosts.last())
    }

    @Test
    fun enumerateSubnetHosts_slash22_coversAllFourBlocksAndPrioritizesLocalBlock() {
        val hosts = KefSpeakerDiscovery.enumerateSubnetHosts(
            KefSpeakerDiscovery.SubnetInfo("192.168.69.42", "192.168.68", 22, "wlan0")
        )
        // /22 = 1024 addresses minus network (.68.0) and broadcast (.71.255) = 1022
        assertEquals(1022, hosts.size)
        assertTrue(hosts.contains("192.168.68.59"))
        assertTrue(hosts.contains("192.168.69.10"))
        assertTrue(hosts.contains("192.168.70.1"))
        assertTrue(hosts.contains("192.168.71.254"))
        // Local /24 block (.69.x) should be scanned first
        assertTrue(hosts.first().startsWith("192.168.69."))
    }

    @Test
    fun enumerateSubnetHosts_slash25() {
        val hosts = KefSpeakerDiscovery.enumerateSubnetHosts(
            KefSpeakerDiscovery.SubnetInfo("192.168.1.10", "192.168.1", 25, "wlan0")
        )
        assertEquals(126, hosts.size)
        assertEquals("192.168.1.1", hosts.first())
        assertEquals("192.168.1.126", hosts.last())
    }

    @Test
    fun enumerateSubnetHosts_slash16_boundedToLocal24() {
        val hosts = KefSpeakerDiscovery.enumerateSubnetHosts(
            KefSpeakerDiscovery.SubnetInfo("10.20.30.40", "10.20.0", 16, "eth0")
        )
        assertEquals(254, hosts.size)
        assertEquals("10.20.30.1", hosts.first())
        assertEquals("10.20.30.254", hosts.last())
    }
}
