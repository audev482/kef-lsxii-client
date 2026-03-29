package com.kef.lsxii.client

import com.kef.lsxii.api.KefApiPaths
import com.kef.lsxii.api.KefApiTransport
import com.kef.lsxii.model.values.KefValue

/**
 * Service for controlling the speaker's volume.
 */
class VolumeService internal constructor(private val transport: KefApiTransport) {

    companion object {
        /** Minimum volume level. */
        const val MIN_VOLUME = 0

        /** Maximum volume level. */
        const val MAX_VOLUME = 100
    }

    /**
     * Get the current volume level.
     *
     * @return The current volume (0-100).
     */
    fun getVolume(): Int {
        val value = transport.getData(KefApiPaths.PLAYER_VOLUME)
        require(value is KefValue.Int32Value) { "Unexpected value type for volume: $value" }
        return value.value
    }

    /**
     * Set the volume to a specific level.
     *
     * @param level The desired volume level (0-100).
     * @return true if the command was accepted.
     * @throws IllegalArgumentException if level is outside 0-100.
     */
    fun setVolume(level: Int): Boolean {
        require(level in MIN_VOLUME..MAX_VOLUME) {
            "Volume must be between $MIN_VOLUME and $MAX_VOLUME, got $level"
        }
        return transport.setData(KefApiPaths.PLAYER_VOLUME, KefValue.int32(level))
    }

    /**
     * Increase the volume by a given amount.
     *
     * @param amount The amount to increase (default 1).
     * @return The new volume level.
     */
    fun volumeUp(amount: Int = 1): Int {
        val current = getVolume()
        val newLevel = (current + amount).coerceAtMost(MAX_VOLUME)
        setVolume(newLevel)
        return newLevel
    }

    /**
     * Decrease the volume by a given amount.
     *
     * @param amount The amount to decrease (default 1).
     * @return The new volume level.
     */
    fun volumeDown(amount: Int = 1): Int {
        val current = getVolume()
        val newLevel = (current - amount).coerceAtLeast(MIN_VOLUME)
        setVolume(newLevel)
        return newLevel
    }

    /**
     * Mute the speaker by setting volume to 0.
     *
     * @return true if the command was accepted.
     */
    fun mute(): Boolean = setVolume(MIN_VOLUME)

    /**
     * Check if the volume limit feature is enabled.
     *
     * @return true if volume limit is enabled.
     */
    fun isVolumeLimitEnabled(): Boolean {
        val value = transport.getData(KefApiPaths.VOLUME_LIMIT)
        require(value is KefValue.BoolValue) { "Unexpected value type for volume limit: $value" }
        return value.value
    }
}
