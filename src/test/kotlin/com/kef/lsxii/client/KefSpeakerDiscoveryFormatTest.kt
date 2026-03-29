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
}
