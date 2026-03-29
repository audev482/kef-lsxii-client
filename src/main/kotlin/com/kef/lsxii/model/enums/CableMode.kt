package com.kef.lsxii.model.enums

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Inter-speaker connection mode (wired cable vs wireless).
 */
@Serializable
enum class CableMode(val apiValue: String) {
    @SerialName("wired") WIRED("wired"),
    @SerialName("wireless") WIRELESS("wireless");

    companion object {
        fun fromApiValue(value: String): CableMode =
            entries.firstOrNull { it.apiValue == value }
                ?: throw IllegalArgumentException("Unknown cable mode: $value")
    }
}
