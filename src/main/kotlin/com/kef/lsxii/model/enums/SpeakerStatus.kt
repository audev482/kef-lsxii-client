package com.kef.lsxii.model.enums

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Speaker power state.
 */
@Serializable
enum class SpeakerStatus(val apiValue: String) {
    @SerialName("powerOn") POWER_ON("powerOn"),
    @SerialName("standby") STANDBY("standby");

    companion object {
        fun fromApiValue(value: String): SpeakerStatus =
            entries.firstOrNull { it.apiValue == value }
                ?: throw IllegalArgumentException("Unknown speaker status: $value")
    }
}
