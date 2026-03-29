package com.kef.lsxii.model.network

/**
 * Network information retrieved from `settings:/kef/network` via getRows.
 */
data class NetworkInfo(
    /** Standby timeout in seconds (e.g., 900 = 15 minutes). */
    val standbyTimeoutSeconds: Int,
    /** Speed test server hostname. */
    val speedTestServer: String,
    /** Speed test URL. */
    val speedTestUrl: String,
    /** WiFi signal strength in dBm (e.g., -52). */
    val wifiSignalStrengthDbm: Int
)
