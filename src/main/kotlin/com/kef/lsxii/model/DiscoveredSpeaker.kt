package com.kef.lsxii.model

/**
 * Represents a KEF speaker discovered on the local network.
 *
 * Contains the network address and any metadata gathered during discovery
 * (from SSDP/UPnP responses or the speaker's REST API).
 *
 * @param host The IP address of the discovered speaker.
 * @param port The HTTP API port (typically 80).
 * @param deviceName The user-assigned speaker name (e.g., "Living Room"), if available.
 * @param modelName The speaker model identifier (e.g., "SP4041" for KEF LSX II), if available.
 * @param serialNumber The speaker's serial number, if available.
 * @param macAddress The speaker's MAC address, if available.
 * @param ssdpLocation The SSDP LOCATION URL from the discovery response, if available.
 * @param ssdpServer The SSDP SERVER header value, if available.
 * @param ssdpUsn The SSDP USN (Unique Service Name) header value, if available.
 */
data class DiscoveredSpeaker(
    val host: String,
    val port: Int = 80,
    val deviceName: String? = null,
    val modelName: String? = null,
    val serialNumber: String? = null,
    val macAddress: String? = null,
    val ssdpLocation: String? = null,
    val ssdpServer: String? = null,
    val ssdpUsn: String? = null
) {
    override fun toString(): String {
        val name = deviceName ?: "Unknown"
        val model = modelName ?: "Unknown model"
        return "DiscoveredSpeaker(name='$name', model='$model', host='$host:$port')"
    }
}
