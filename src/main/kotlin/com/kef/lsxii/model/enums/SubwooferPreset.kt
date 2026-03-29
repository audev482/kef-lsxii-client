package com.kef.lsxii.model.enums

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Subwoofer configuration preset.
 */
@Serializable
enum class SubwooferPreset(val apiValue: String) {
    @SerialName("custom") CUSTOM("custom"),
    @SerialName("kc62") KC62("kc62"),
    @SerialName("kf92") KF92("kf92");

    companion object {
        fun fromApiValue(value: String): SubwooferPreset =
            entries.firstOrNull { it.apiValue == value }
                ?: throw IllegalArgumentException("Unknown subwoofer preset: $value")
    }
}
