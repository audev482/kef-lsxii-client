package com.kef.lsxii.model.enums

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Which physical speaker is the master/primary unit.
 */
@Serializable
enum class MasterChannelMode(val apiValue: String) {
    @SerialName("left") LEFT("left"),
    @SerialName("right") RIGHT("right");

    companion object {
        fun fromApiValue(value: String): MasterChannelMode =
            entries.firstOrNull { it.apiValue == value }
                ?: throw IllegalArgumentException("Unknown master channel mode: $value")
    }
}
