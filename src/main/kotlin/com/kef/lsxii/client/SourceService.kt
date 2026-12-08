package com.kef.lsxii.client

import com.kef.lsxii.api.KefApiPaths
import com.kef.lsxii.api.KefApiTransport
import com.kef.lsxii.model.enums.PhysicalSource
import com.kef.lsxii.model.values.KefValue

/**
 * Service for controlling the speaker's input source.
 */
class SourceService internal constructor(private val transport: KefApiTransport) {

    /**
     * Get the currently active physical input source.
     *
     * @return The current [PhysicalSource].
     */
    fun getSource(): PhysicalSource {
        val value = transport.getData(KefApiPaths.PHYSICAL_SOURCE)
        require(value is KefValue.KefEnumValue) { "Unexpected value type for source: $value" }
        return PhysicalSource.fromApiValue(value.enumValue)
    }

    /**
     * Switch to a specific input source.
     *
     * @param source The desired [PhysicalSource].
     * @return true if the command was accepted.
     */
    fun setSource(source: PhysicalSource): Boolean {
        val value = KefValue.kefEnum(KefApiPaths.EnumTypes.PHYSICAL_SOURCE, source.apiValue)
        return transport.setData(KefApiPaths.PHYSICAL_SOURCE, value)
    }

    /** Switch to WiFi streaming (Chromecast, AirPlay, Spotify Connect, etc.). */
    fun switchToWifi(): Boolean = setSource(PhysicalSource.WIFI)

    /** Switch to Bluetooth. */
    fun switchToBluetooth(): Boolean = setSource(PhysicalSource.BLUETOOTH)

    /** Switch to TV / HDMI ARC. */
    fun switchToTv(): Boolean = setSource(PhysicalSource.TV)

    /** Switch to Optical TOSLINK. */
    fun switchToOptical(): Boolean = setSource(PhysicalSource.OPTICAL)

    /** Switch to Coaxial digital. */
    fun switchToCoaxial(): Boolean = setSource(PhysicalSource.COAXIAL)

    /** Switch to 3.5mm Aux input. */
    fun switchToAnalog(): Boolean = setSource(PhysicalSource.ANALOG)

    /** Switch to USB-C input. */
    fun switchToUsb(): Boolean = setSource(PhysicalSource.USB)
}
