package com.kef.lsxii.model.player

/**
 * Indicates which playback controls are currently available.
 *
 * For example, when playing TV audio, pause/next/previous may not be available.
 * When streaming from a service like Deezer or Spotify, all controls may be available.
 */
data class PlaybackControls(
    /** Whether pause is available. */
    val pause: Boolean,
    /** Whether previous track is available. */
    val previous: Boolean,
    /** Whether next track is available. */
    val next: Boolean
)
