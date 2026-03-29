package com.kef.lsxii.model.enums

/**
 * Play mode for the media player.
 *
 * Controls how the playlist queue is traversed:
 * - [NORMAL] — Play tracks in order, stop at end
 * - [REPEAT_ALL] — Play tracks in order, loop back to start
 * - [REPEAT_ONE] — Repeat the current track
 * - [SHUFFLE] — Play tracks in random order
 */
enum class PlayMode(val apiValue: String) {
    NORMAL("normal"),
    REPEAT_ALL("repeatAll"),
    REPEAT_ONE("repeatOne"),
    SHUFFLE("shuffle");

    companion object {
        fun fromApiValue(value: String): PlayMode =
            entries.find { it.apiValue == value } ?: NORMAL
    }
}
