package com.kef.lsxii.model.enums

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Bass extension mode.
 */
@Serializable
enum class BassExtension(val apiValue: String) {
    @SerialName("less") LESS("less"),
    @SerialName("standard") STANDARD("standard"),
    @SerialName("extra") EXTRA("extra");

    companion object {
        fun fromApiValue(value: String): BassExtension =
            entries.firstOrNull { it.apiValue == value }
                ?: throw IllegalArgumentException("Unknown bass extension: $value")
    }
}
