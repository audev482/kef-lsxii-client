package com.kef.lsxii.model.enums

/**
 * Playback control commands.
 */
enum class PlayerControl(val apiValue: String) {
    PLAY("play"),
    PAUSE("pause"),
    NEXT("next"),
    PREVIOUS("previous"),
    STOP("stop");
}
