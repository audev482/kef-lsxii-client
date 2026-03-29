package com.kef.lsxii.model.enums

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Subwoofer output polarity.
 */
@Serializable
enum class SubwooferPolarity(val apiValue: String) {
    @SerialName("normal") NORMAL("normal"),
    @SerialName("inverted") INVERTED("inverted");

    companion object {
        fun fromApiValue(value: String): SubwooferPolarity =
            entries.firstOrNull { it.apiValue == value }
                ?: throw IllegalArgumentException("Unknown subwoofer polarity: $value")
    }
}
