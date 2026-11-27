package com.kef.lsxii.client

import com.kef.lsxii.api.KefApiException
import com.kef.lsxii.api.KefApiPaths
import com.kef.lsxii.api.KefApiTransport
import com.kef.lsxii.model.enums.StandbyMode
import com.kef.lsxii.model.enums.WakeUpSource
import com.kef.lsxii.model.values.KefValue

/**
 * Service for managing speaker host settings: sleep/wake behavior,
 * LED control, default volumes, startup tone, and more.
 *
 * These settings correspond to the `settings:/kef/host/` tree discovered
 * on the live speaker. All 49 host settings are accessible here.
 *
 * ## Usage
 * ```kotlin
 * val speaker = KefSpeaker("192.168.68.50")
 *
 * // Disable auto-standby
 * speaker.hostSettings.setStandbyMode(StandbyMode.STANDBY_NONE)
 *
 * // Set wake-up source to WiFi
 * speaker.hostSettings.setWakeUpSource(WakeUpSource.WIFI)
 *
 * // Turn off front LED
 * speaker.hostSettings.setFrontLedDisabled(true)
 *
 * // Set default volume for WiFi source
 * speaker.hostSettings.setDefaultVolumeWifi(25)
 * ```
 */
class HostSettingsService internal constructor(private val transport: KefApiTransport) {

    // ── Standby / Wake ──────────────────────────────────────────────────

    /**
     * Get the auto-standby timeout mode.
     * Values: 20 minutes, 60 minutes, or never.
     */
    fun getStandbyMode(): StandbyMode {
        val value = transport.getData(KefApiPaths.STANDBY_MODE)
        require(value is KefValue.KefEnumValue) { "Unexpected type: $value" }
        return StandbyMode.fromApiValue(value.enumValue)
    }

    /** Set the auto-standby timeout mode. */
    fun setStandbyMode(mode: StandbyMode): Boolean {
        val value = KefValue.kefEnum("kefStandbyMode", mode.apiValue)
        return transport.setData(KefApiPaths.STANDBY_MODE, value)
    }

    /**
     * Get the source that wakes the speaker from standby.
     */
    fun getWakeUpSource(): WakeUpSource {
        val value = transport.getData(KefApiPaths.WAKE_UP_SOURCE)
        require(value is KefValue.KefEnumValue) { "Unexpected type: $value" }
        return WakeUpSource.fromApiValue(value.enumValue)
    }

    /** Set the source that wakes the speaker from standby. */
    fun setWakeUpSource(source: WakeUpSource): Boolean {
        val value = KefValue.kefEnum("kefWakeUpSource", source.apiValue)
        return transport.setData(KefApiPaths.WAKE_UP_SOURCE, value)
    }

    /**
     * Whether volume resets to default when entering standby.
     */
    fun isStandbyDefaultVolumeEnabled(): Boolean = getBool(KefApiPaths.STANDBY_DEFAULT_VOL)

    /** Enable/disable volume reset on standby. */
    fun setStandbyDefaultVolumeEnabled(enabled: Boolean): Boolean =
        setBool(KefApiPaths.STANDBY_DEFAULT_VOL, enabled)

    // ── Startup ─────────────────────────────────────────────────────────

    /** Whether the startup tone plays when powering on. */
    fun isStartupToneEnabled(): Boolean = getBool(KefApiPaths.STARTUP_TONE)

    /** Enable/disable the startup tone. */
    fun setStartupToneEnabled(enabled: Boolean): Boolean =
        setBool(KefApiPaths.STARTUP_TONE, enabled)

    // ── LED Control ─────────────────────────────────────────────────────

    /** Whether the front LED is disabled (true = LED off). */
    fun isFrontLedDisabled(): Boolean = getBool(KefApiPaths.DISABLE_FRONT_LED)

    /** Disable/enable the front LED. */
    fun setFrontLedDisabled(disabled: Boolean): Boolean =
        setBool(KefApiPaths.DISABLE_FRONT_LED, disabled)

    /** Whether the front standby LED is disabled. */
    fun isFrontStandbyLedDisabled(): Boolean = getBool(KefApiPaths.DISABLE_FRONT_STANDBY_LED)

    /** Disable/enable the front standby LED. */
    fun setFrontStandbyLedDisabled(disabled: Boolean): Boolean =
        setBool(KefApiPaths.DISABLE_FRONT_STANDBY_LED, disabled)

    /** Whether the top panel is disabled. */
    fun isTopPanelDisabled(): Boolean = getBool(KefApiPaths.DISABLE_TOP_PANEL)

    /** Disable/enable the top panel touch controls. */
    fun setTopPanelDisabled(disabled: Boolean): Boolean =
        setBool(KefApiPaths.DISABLE_TOP_PANEL, disabled)

    /** Whether the top panel LED is disabled. */
    fun isTopPanelLedDisabled(): Boolean = getBool(KefApiPaths.DISABLE_TOP_PANEL_LED)

    /** Disable/enable the top panel LED. */
    fun setTopPanelLedDisabled(disabled: Boolean): Boolean =
        setBool(KefApiPaths.DISABLE_TOP_PANEL_LED, disabled)

    /** Whether the top panel standby LED is disabled. */
    fun isTopPanelStandbyLedDisabled(): Boolean = getBool(KefApiPaths.DISABLE_TOP_PANEL_STANDBY_LED)

    /** Disable/enable the top panel standby LED. */
    fun setTopPanelStandbyLedDisabled(disabled: Boolean): Boolean =
        setBool(KefApiPaths.DISABLE_TOP_PANEL_STANDBY_LED, disabled)

    // ── Default Volumes ─────────────────────────────────────────────────

    /** Get the default volume for all sources (0-100). */
    fun getDefaultVolumeAll(): Int = getIntWithFallback(
        KefApiPaths.DEFAULT_VOLUME_GLOBAL,
        KefApiPaths.DEFAULT_VOLUME_ALL
    )

    /** Set the default volume for all sources (0-100). */
    fun setDefaultVolumeAll(volume: Int): Boolean = setIntWithFallback(
        KefApiPaths.DEFAULT_VOLUME_GLOBAL,
        KefApiPaths.DEFAULT_VOLUME_ALL,
        volume
    )

    /** Get the default volume for WiFi source. */
    fun getDefaultVolumeWifi(): Int = getInt(KefApiPaths.DEFAULT_VOLUME_WIFI)

    /** Set the default volume for WiFi source. */
    fun setDefaultVolumeWifi(volume: Int): Boolean = setInt(KefApiPaths.DEFAULT_VOLUME_WIFI, volume)

    /** Get the default volume for Bluetooth source. */
    fun getDefaultVolumeBluetooth(): Int = getInt(KefApiPaths.DEFAULT_VOLUME_BLUETOOTH)

    /** Set the default volume for Bluetooth source. */
    fun setDefaultVolumeBluetooth(volume: Int): Boolean = setInt(KefApiPaths.DEFAULT_VOLUME_BLUETOOTH, volume)

    /** Get the default volume for TV source. */
    fun getDefaultVolumeTv(): Int = getInt(KefApiPaths.DEFAULT_VOLUME_TV)

    /** Set the default volume for TV source. */
    fun setDefaultVolumeTv(volume: Int): Boolean = setInt(KefApiPaths.DEFAULT_VOLUME_TV, volume)

    /** Get the default volume for Optical source. */
    fun getDefaultVolumeOptical(): Int = getInt(KefApiPaths.DEFAULT_VOLUME_OPTICAL)

    /** Set the default volume for Optical source. */
    fun setDefaultVolumeOptical(volume: Int): Boolean = setInt(KefApiPaths.DEFAULT_VOLUME_OPTICAL, volume)

    /** Get the default volume for Coaxial source. */
    fun getDefaultVolumeCoaxial(): Int = getInt(KefApiPaths.DEFAULT_VOLUME_COAXIAL)

    /** Set the default volume for Coaxial source. */
    fun setDefaultVolumeCoaxial(volume: Int): Boolean = setInt(KefApiPaths.DEFAULT_VOLUME_COAXIAL, volume)

    /** Get the default volume for Analogue source. */
    fun getDefaultVolumeAnalogue(): Int = getInt(KefApiPaths.DEFAULT_VOLUME_ANALOGUE)

    /** Set the default volume for Analogue source. */
    fun setDefaultVolumeAnalogue(volume: Int): Boolean = setInt(KefApiPaths.DEFAULT_VOLUME_ANALOGUE, volume)

    /** Get the default volume for USB source. */
    fun getDefaultVolumeUsb(): Int = getInt(KefApiPaths.DEFAULT_VOLUME_USB)

    /** Set the default volume for USB source. */
    fun setDefaultVolumeUsb(volume: Int): Boolean = setInt(KefApiPaths.DEFAULT_VOLUME_USB, volume)

    // ── HDMI / USB ──────────────────────────────────────────────────────

    /** Whether auto-switch to HDMI (TV) is enabled when TV powers on. */
    fun isAutoSwitchHdmiEnabled(): Boolean = getBoolWithFallback(
        KefApiPaths.AUTO_SWITCH_TO_HDMI,
        KefApiPaths.AUTO_SWITCH_HDMI
    )

    /** Enable/disable auto-switch to HDMI when TV powers on. */
    fun setAutoSwitchHdmiEnabled(enabled: Boolean): Boolean = setBoolWithFallback(
        KefApiPaths.AUTO_SWITCH_TO_HDMI,
        KefApiPaths.AUTO_SWITCH_HDMI,
        enabled
    )

    /** Whether USB charging is enabled. */
    fun isUsbChargingEnabled(): Boolean = getBool(KefApiPaths.USB_CHARGING)

    /** Enable/disable USB charging. */
    fun setUsbChargingEnabled(enabled: Boolean): Boolean =
        setBool(KefApiPaths.USB_CHARGING, enabled)

    // ── Volume Limits ───────────────────────────────────────────────────

    /** Get the maximum volume value (0-100). */
    fun getMaximumVolume(): Int = getInt(KefApiPaths.MAXIMUM_VOLUME)

    /** Set the maximum volume value (0-100). */
    fun setMaximumVolume(volume: Int): Boolean = setInt(KefApiPaths.MAXIMUM_VOLUME, volume)

    /** Get the volume step size (1-10). */
    fun getVolumeStep(): Int {
        val value = transport.getData(KefApiPaths.VOLUME_STEP)
        return when (value) {
            is KefValue.Int32Value -> value.value
            is KefValue.Int16Value -> value.value
            else -> throw IllegalStateException("Unexpected type for volume step: $value")
        }
    }

    /** Set the volume step size (1-10). */
    fun setVolumeStep(step: Int): Boolean {
        require(step in 1..10) { "Volume step must be 1-10, got $step" }
        return transport.setData(KefApiPaths.VOLUME_STEP, KefValue.Int16Value(step))
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private fun getBool(path: String): Boolean {
        val value = transport.getData(path)
        require(value is KefValue.BoolValue) { "Unexpected type for $path: $value" }
        return value.value
    }

    private fun setBool(path: String, value: Boolean): Boolean =
        transport.setData(path, KefValue.BoolValue(value))

    private fun getInt(path: String): Int {
        val value = transport.getData(path)
        require(value is KefValue.Int32Value) { "Unexpected type for $path: $value" }
        return value.value
    }

    private fun setInt(path: String, value: Int): Boolean =
        transport.setData(path, KefValue.Int32Value(value))

    private fun getBoolWithFallback(primaryPath: String, legacyPath: String): Boolean {
        return try {
            getBool(primaryPath)
        } catch (_: KefApiException) {
            getBool(legacyPath)
        }
    }

    private fun setBoolWithFallback(primaryPath: String, legacyPath: String, value: Boolean): Boolean {
        return try {
            setBool(primaryPath, value)
        } catch (_: KefApiException) {
            setBool(legacyPath, value)
        }
    }

    private fun getIntWithFallback(primaryPath: String, legacyPath: String): Int {
        return try {
            getInt(primaryPath)
        } catch (_: KefApiException) {
            getInt(legacyPath)
        }
    }

    private fun setIntWithFallback(primaryPath: String, legacyPath: String, value: Int): Boolean {
        return try {
            setInt(primaryPath, value)
        } catch (_: KefApiException) {
            setInt(legacyPath, value)
        }
    }
}
