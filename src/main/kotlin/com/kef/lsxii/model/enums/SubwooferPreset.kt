package com.kef.lsxii.model.enums

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Subwoofer configuration preset.
 */
@Serializable
enum class SubwooferPreset(val apiValue: String) {
    @SerialName("custom") CUSTOM("custom"),
    @SerialName("other") OTHER("other"),
    @SerialName("kc62") KC62("kc62"),
    @SerialName("kf92") KF92("kf92"),
    @SerialName("kube8b") KUBE8B("kube8b"),
    @SerialName("kube10b") KUBE10B("kube10b"),
    @SerialName("kube12b") KUBE12B("kube12b"),
    @SerialName("t2") T2("t2"),
    @SerialName("kube15mie") KUBE15MIE("kube15mie");

    companion object {
        fun fromApiValue(value: String): SubwooferPreset =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) }
                ?: throw IllegalArgumentException("Unknown subwoofer preset: $value")
    }
}
