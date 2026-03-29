package com.kef.lsxii.model.enums

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Regional configuration of the speaker.
 */
@Serializable
enum class SpeakerContinent(val apiValue: String) {
    @SerialName("eu") EU("eu"),
    @SerialName("non_eu") NON_EU("non_eu");

    companion object {
        fun fromApiValue(value: String): SpeakerContinent =
            entries.firstOrNull { it.apiValue == value }
                ?: throw IllegalArgumentException("Unknown speaker continent: $value")
    }
}
