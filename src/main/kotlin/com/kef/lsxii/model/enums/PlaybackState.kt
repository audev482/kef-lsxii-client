package com.kef.lsxii.model.enums

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Current playback state.
 */
@Serializable
enum class PlaybackState(val apiValue: String) {
    @SerialName("playing") PLAYING("playing"),
    @SerialName("paused") PAUSED("paused"),
    @SerialName("stopped") STOPPED("stopped");

    companion object {
        fun fromApiValue(value: String): PlaybackState =
            entries.firstOrNull { it.apiValue == value }
                ?: throw IllegalArgumentException("Unknown playback state: $value")
    }
}
