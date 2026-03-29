package com.kef.lsxii.client

import com.kef.lsxii.api.KefApiTransport
import com.kef.lsxii.api.GetRowsResult
import com.kef.lsxii.model.DiscoveredSpeaker
import com.kef.lsxii.model.values.KefValue

/**
 * Main client for controlling a KEF LSX II speaker.
 *
 * This is the primary entry point for the library. It provides access to
 * domain-specific services for controlling different aspects of the speaker.
 *
 * ## Usage
 *
 * ```kotlin
 * val speaker = KefSpeaker("192.168.68.50")
 *
 * // Power
 * speaker.power.powerOn()
 *
 * // Volume
 * speaker.volume.setVolume(30)
 * val currentVolume = speaker.volume.getVolume()
 *
 * // Source
 * speaker.source.switchToWifi()
 *
 * // Player
 * val playerData = speaker.player.getPlayerData()
 * speaker.player.pause()
 *
 * // DSP
 * speaker.dsp.setBassExtension(BassExtension.EXTRA)
 *
 * // Device Info
 * val info = speaker.deviceInfo.getAll()
 *
 * // Network
 * val networkInfo = speaker.network.getNetworkInfo()
 *
 * // Firmware
 * val hasUpdate = speaker.firmware.checkForUpdate()
 *
 * // Clean up when done
 * speaker.close()
 * ```
 *
 * @param host The speaker's IP address or hostname on the local network.
 * @param port The HTTP port (default 80).
 * @param connectTimeoutMs Connection timeout in milliseconds (default 5000).
 * @param readTimeoutMs Read timeout in milliseconds (default 10000).
 */
class KefSpeaker(
    val host: String,
    port: Int = 80,
    connectTimeoutMs: Long = 5000,
    readTimeoutMs: Long = 10000
) : AutoCloseable {

    /** The low-level API transport. Exposed for advanced/raw API access. */
    val transport: KefApiTransport = KefApiTransport(host, port, connectTimeoutMs, readTimeoutMs)

    /** Power on/off/standby control. */
    val power: PowerService = PowerService(transport)

    /** Volume control (get, set, up, down, mute). */
    val volume: VolumeService = VolumeService(transport)

    /** Input source selection (WiFi, Bluetooth, TV, Optical, etc.). */
    val source: SourceService = SourceService(transport)

    /** Playback control and state (play, pause, next, prev, stop, track info). */
    val player: PlayerService = PlayerService(transport)

    /** DSP settings (EQ, bass, balance, phase correction, subwoofer). */
    val dsp: DspService = DspService(transport)

    /** Device information (model, serial, firmware, timezone, etc.). */
    val deviceInfo: DeviceInfoService = DeviceInfoService(transport)

    /** Network information (WiFi signal, standby timeout, etc.). */
    val network: NetworkService = NetworkService(transport)

    /** Firmware information and update checks. */
    val firmware: FirmwareService = FirmwareService(transport)

    /** Streaming media browser (Deezer, TIDAL, Qobuz, Radio, Podcasts, etc.). */
    val media: MediaBrowserService = MediaBrowserService(transport)

    /** Host settings (sleep/wake, LEDs, default volumes, startup tone, etc.). */
    val hostSettings: HostSettingsService = HostSettingsService(transport)

    // ── Convenience Methods ─────────────────────────────────────────────

    /**
     * Read a raw value from any path in the speaker's settings tree.
     * Useful for accessing paths not covered by the domain services.
     *
     * @param path The path to read (e.g., "settings:/kef/host/speakerStatus").
     * @return The parsed [KefValue].
     */
    fun getValue(path: String): KefValue = transport.getData(path)

    /**
     * Write a raw value to any path in the speaker's settings tree.
     * Useful for accessing paths not covered by the domain services.
     *
     * @param path The path to write to.
     * @param value The [KefValue] to set.
     * @return true if the command was accepted.
     */
    fun setValue(path: String, value: KefValue): Boolean = transport.setData(path, value)

    /**
     * List all child values under a tree node.
     * Useful for discovering settings in a category.
     *
     * @param path Parent path to list children of.
     * @param from Start index (0-based, default 0).
     * @param to End index (exclusive, default 100).
     * @return A [GetRowsResult] containing the rows and metadata.
     */
    fun getRows(path: String, from: Int = 0, to: Int = 100): GetRowsResult =
        transport.getRows(path, from, to)

    /**
     * Check if the speaker is reachable on the network.
     *
     * @return true if the speaker responds to an API call.
     */
    fun isReachable(): Boolean {
        return try {
            transport.getData("settings:/version")
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Close the client and release resources.
     */
    override fun close() {
        transport.close()
    }

    override fun toString(): String = "KefSpeaker(host='$host')"

    companion object {
        /**
         * Discover all KEF speakers on the local network and return their details.
         *
         * Automatically detects local network interfaces, scans for hosts with an
         * open HTTP port, and probes each with the KEF REST API. Works both when
         * speakers are powered on and in standby mode.
         *
         * @param timeoutMs Timeout for each probe in milliseconds (default 2000ms).
         * @return A list of [DiscoveredSpeaker] instances found on the network.
         * @see KefSpeakerDiscovery.discover
         */
        fun discover(timeoutMs: Long = 2000): List<DiscoveredSpeaker> =
            KefSpeakerDiscovery.discover(timeoutMs)

        /**
         * Discover KEF speakers on the local network and automatically create a
         * [KefSpeaker] client for the first one found.
         *
         * This is the easiest way to connect to a KEF speaker without knowing its
         * IP address:
         *
         * ```kotlin
         * val speaker = KefSpeaker.discoverAndConnect()
         *     ?: error("No KEF speakers found")
         * speaker.use {
         *     println("Connected to ${it.deviceInfo.getDeviceName()}")
         * }
         * ```
         *
         * @param timeoutMs Timeout for each probe in milliseconds (default 2000ms).
         * @return A connected [KefSpeaker] instance, or null if no speakers found.
         * @see KefSpeakerDiscovery.discoverAndConnect
         */
        fun discoverAndConnect(timeoutMs: Long = 2000): KefSpeaker? =
            KefSpeakerDiscovery.discoverAndConnect(timeoutMs)
    }
}
