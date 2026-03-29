package com.kef.lsxii.client

import com.kef.lsxii.api.KefApiPaths
import com.kef.lsxii.api.KefApiTransport
import com.kef.lsxii.model.enums.PhysicalSource
import com.kef.lsxii.model.enums.SpeakerStatus
import com.kef.lsxii.model.values.KefValue

/**
 * Service for controlling the speaker's power state.
 *
 * The KEF API controls power state through the physical source path
 * (`settings:/kef/play/physicalSource`), using the special values
 * `"powerOn"` and `"standby"` as `kefPhysicalSource` enum values.
 * The speaker status path (`settings:/kef/host/speakerStatus`) is
 * read-only and used only to query the current power state.
 */
class PowerService internal constructor(private val transport: KefApiTransport) {

    /**
     * Get the current power state of the speaker.
     *
     * Reads from `settings:/kef/host/speakerStatus` which is the
     * read-only status indicator.
     *
     * @return The current [SpeakerStatus] (POWER_ON or STANDBY).
     */
    fun getStatus(): SpeakerStatus {
        val value = transport.getData(KefApiPaths.SPEAKER_STATUS)
        require(value is KefValue.KefEnumValue) { "Unexpected value type for speaker status: $value" }
        return SpeakerStatus.fromApiValue(value.enumValue)
    }

    /**
     * Turn the speaker on.
     *
     * Powers on the speaker by setting the physical source to "powerOn".
     * This is the mechanism used by the KEF API — power control goes
     * through the `settings:/kef/play/physicalSource` path, not the
     * speaker status path.
     *
     * @return true if the command was accepted.
     */
    fun powerOn(): Boolean {
        val value = KefValue.kefEnum(KefApiPaths.EnumTypes.PHYSICAL_SOURCE, PhysicalSource.POWER_ON.apiValue)
        return transport.setData(KefApiPaths.PHYSICAL_SOURCE, value)
    }

    /**
     * Put the speaker in standby mode.
     *
     * Shuts down the speaker by setting the physical source to "standby".
     * This is the mechanism used by the KEF API — power control goes
     * through the `settings:/kef/play/physicalSource` path, not the
     * speaker status path.
     *
     * @return true if the command was accepted.
     */
    fun standby(): Boolean {
        val value = KefValue.kefEnum(KefApiPaths.EnumTypes.PHYSICAL_SOURCE, PhysicalSource.STANDBY.apiValue)
        return transport.setData(KefApiPaths.PHYSICAL_SOURCE, value)
    }

    /**
     * Check if the speaker is currently powered on.
     *
     * @return true if the speaker is on.
     */
    fun isPoweredOn(): Boolean = getStatus() == SpeakerStatus.POWER_ON

    /**
     * Check if the speaker is in standby mode.
     *
     * @return true if the speaker is in standby.
     */
    fun isInStandby(): Boolean = getStatus() == SpeakerStatus.STANDBY

    /**
     * Wake the speaker from standby and wait until it reports powerOn.
     *
     * After sending the powerOn command, this method polls the speaker status
     * until it confirms powerOn or the timeout is reached.
     *
     * **Note:** Even after the speaker reports powerOn, streaming services
     * (Deezer, TIDAL, etc.) may take additional time to become available.
     * The airable middleware needs to re-establish connections to external
     * services after wake. Use [waitForStreamingReady] if you need to
     * ensure streaming services are available.
     *
     * @param timeoutMs Maximum time to wait in milliseconds (default 30000).
     * @param pollIntervalMs Time between status checks in milliseconds (default 2000).
     * @return true if the speaker reached powerOn within the timeout.
     */
    fun wakeAndWaitForReady(timeoutMs: Long = 30000, pollIntervalMs: Long = 2000): Boolean {
        // Send powerOn command
        powerOn()

        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < timeoutMs) {
            try {
                if (isPoweredOn()) return true
            } catch (_: Exception) {
                // Speaker may not respond immediately after wake
            }
            Thread.sleep(pollIntervalMs)
        }
        return false
    }

    /**
     * Wake the speaker, set source to WiFi, and wait for streaming services
     * to become available by polling the airable root.
     *
     * This is the recommended method when you want to programmatically start
     * streaming content (e.g., play Deezer Flow or a favourite track).
     *
     * The full wake sequence is:
     * 1. Send powerOn command
     * 2. Wait for speaker to report powerOn status
     * 3. Set source to WiFi
     * 4. Poll airable root until it responds successfully
     *
     * @param timeoutMs Maximum total time to wait in milliseconds (default 60000).
     * @param pollIntervalMs Time between checks in milliseconds (default 3000).
     * @return true if the speaker is ready for streaming within the timeout.
     */
    fun wakeForStreaming(timeoutMs: Long = 60000, pollIntervalMs: Long = 3000): Boolean {
        // Step 1: Power on
        powerOn()

        val startTime = System.currentTimeMillis()

        // Step 2: Wait for powerOn status
        while (System.currentTimeMillis() - startTime < timeoutMs) {
            try {
                if (isPoweredOn()) break
            } catch (_: Exception) { }
            Thread.sleep(pollIntervalMs)
        }

        // Step 3: Set source to WiFi
        try {
            transport.setData(
                "settings:/kef/play/physicalSource",
                KefValue.kefEnum("kefPhysicalSource", "wifi")
            )
        } catch (_: Exception) { }

        Thread.sleep(2000)

        // Step 4: Poll airable root until it responds
        while (System.currentTimeMillis() - startTime < timeoutMs) {
            try {
                val result = transport.getRows("airable:", 0, 1, "title")
                if (result.rowsCount > 0) return true
            } catch (_: Exception) { }
            Thread.sleep(pollIntervalMs)
        }

        return false
    }
}
