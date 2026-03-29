package com.kef.lsxii.model.enums

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Audio signal polarity.
 */
@Serializable
enum class AudioPolarity(val apiValue: String) {
    @SerialName("normal") NORMAL("normal"),
    @SerialName("inverted") INVERTED("inverted");

    companion object {
        fun fromApiValue(value: String): AudioPolarity =
            entries.firstOrNull { it.apiValue == value }
                ?: throw IllegalArgumentException("Unknown audio polarity: $value")
    }
}
