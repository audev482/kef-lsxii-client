package com.kef.lsxii.model.enums

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Physical input source for the speaker.
 */
@Serializable
enum class PhysicalSource(val apiValue: String) {
    @SerialName("wifi") WIFI("wifi"),
    @SerialName("bluetooth") BLUETOOTH("bluetooth"),
    @SerialName("tv") TV("tv"),
    @SerialName("optical") OPTICAL("optical"),
    @SerialName("coaxial") COAXIAL("coaxial"),
    @SerialName("analog") ANALOG("analog"),
    @SerialName("usb") USB("usb"),

    /**
     * Used to power on the speaker by setting the physical source to "powerOn".
     * This is the mechanism the KEF API uses to wake the speaker from standby.
     */
    @SerialName("powerOn") POWER_ON("powerOn"),

    /**
     * Used to put the speaker into standby by setting the physical source to "standby".
     * This is the mechanism the KEF API uses to shut down the speaker.
     */
    @SerialName("standby") STANDBY("standby");

    companion object {
        fun fromApiValue(value: String): PhysicalSource =
            entries.firstOrNull { it.apiValue == value }
                ?: throw IllegalArgumentException("Unknown physical source: $value")
    }
}
