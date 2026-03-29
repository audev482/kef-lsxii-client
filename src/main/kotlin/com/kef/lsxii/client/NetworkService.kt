package com.kef.lsxii.client

import com.kef.lsxii.api.KefApiPaths
import com.kef.lsxii.api.KefApiTransport
import com.kef.lsxii.model.network.NetworkInfo
import com.kef.lsxii.model.values.KefValue
import kotlinx.serialization.json.*

/**
 * Service for retrieving network information.
 *
 * Network info is retrieved via the getRows endpoint from `settings:/kef/network`,
 * which returns 4 rows:
 * - Row 0: Standby timeout (seconds) — i32
 * - Row 1: Speed test server — string
 * - Row 2: Speed test URL — string
 * - Row 3: WiFi signal strength (dBm) — i32
 */
class NetworkService internal constructor(private val transport: KefApiTransport) {

    /**
     * Get all network information.
     *
     * @return A [NetworkInfo] snapshot.
     */
    fun getNetworkInfo(): NetworkInfo {
        val result = transport.getRows(KefApiPaths.NETWORK, from = 0, to = 10)

        require(result.rows.size >= 4) {
            "Expected at least 4 network rows, got ${result.rows.size}"
        }

        val standbyTimeout = (result.rows[0].firstOrNull() as? KefValue.Int32Value)?.value ?: 0
        val speedTestServer = (result.rows[1].firstOrNull() as? KefValue.StringValue)?.value ?: ""
        val speedTestUrl = (result.rows[2].firstOrNull() as? KefValue.StringValue)?.value ?: ""
        val wifiSignalStrength = (result.rows[3].firstOrNull() as? KefValue.Int32Value)?.value ?: 0

        return NetworkInfo(
            standbyTimeoutSeconds = standbyTimeout,
            speedTestServer = speedTestServer,
            speedTestUrl = speedTestUrl,
            wifiSignalStrengthDbm = wifiSignalStrength
        )
    }

    /**
     * Get the standby timeout in seconds.
     *
     * @return Standby timeout in seconds (e.g., 900 = 15 minutes).
     */
    fun getStandbyTimeout(): Int = getNetworkInfo().standbyTimeoutSeconds

    /**
     * Get the WiFi signal strength.
     *
     * @return Signal strength in dBm (e.g., -52).
     */
    fun getWifiSignalStrength(): Int = getNetworkInfo().wifiSignalStrengthDbm

    /**
     * Get WiFi information from the speaker.
     *
     * Reads from `network:info` which returns a complex JSON object with
     * `networkInfo.wireless.{signalLevel, ssid, frequency, bssid}`.
     * This matches the pykefcontrol `get_wifi_information()` method.
     *
     * @return Map with keys: signalLevel, ssid, frequency, bssid. Empty map if unavailable.
     */
    fun getWifiInformation(): Map<String, Any?> {
        return try {
            val json = Json { ignoreUnknownKeys = true }
            val rawJson = transport.getDataRaw(KefApiPaths.NETWORK_INFO)
            val array = json.parseToJsonElement(rawJson).jsonArray
            if (array.isEmpty() || array[0] is JsonNull) return emptyMap()

            val networkInfo = array[0].jsonObject["networkInfo"]?.jsonObject ?: return emptyMap()
            val wireless = networkInfo["wireless"]?.jsonObject ?: return emptyMap()

            buildMap {
                put("signalLevel", wireless["signalLevel"]?.jsonPrimitive?.intOrNull)
                put("ssid", wireless["ssid"]?.jsonPrimitive?.contentOrNull)
                put("frequency", wireless["frequency"]?.jsonPrimitive?.intOrNull)
                put("bssid", wireless["bssid"]?.jsonPrimitive?.contentOrNull)
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
