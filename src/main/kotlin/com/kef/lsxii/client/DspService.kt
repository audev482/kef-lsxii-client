package com.kef.lsxii.client

import com.kef.lsxii.api.KefApiPaths
import com.kef.lsxii.api.KefApiTransport
import com.kef.lsxii.model.dsp.DspSettings
import com.kef.lsxii.model.enums.*
import com.kef.lsxii.model.values.KefValue

/**
 * Service for controlling DSP (Digital Signal Processing) settings.
 *
 * Includes EQ modes, bass extension, balance, phase correction,
 * and subwoofer configuration.
 */
class DspService internal constructor(private val transport: KefApiTransport) {

    companion object {
        /** Minimum balance value (full left). */
        const val BALANCE_MIN = 0

        /** Center balance value. */
        const val BALANCE_CENTER = 30

        /** Maximum balance value (full right). */
        const val BALANCE_MAX = 60
    }

    // ── Audio Polarity ──────────────────────────────────────────────────

    /**
     * Get the current audio polarity setting.
     *
     * @return The current [AudioPolarity].
     */
    fun getAudioPolarity(): AudioPolarity {
        val value = transport.getData(KefApiPaths.DSP_AUDIO_POLARITY)
        require(value is KefValue.KefEnumValue) { "Unexpected value type for audio polarity: $value" }
        return AudioPolarity.fromApiValue(value.enumValue)
    }

    /**
     * Set the audio polarity.
     *
     * @param polarity The desired [AudioPolarity].
     * @return true if the command was accepted.
     */
    fun setAudioPolarity(polarity: AudioPolarity): Boolean {
        val value = KefValue.kefEnum(KefApiPaths.EnumTypes.AUDIO_POLARITY, polarity.apiValue)
        return transport.setData(KefApiPaths.DSP_AUDIO_POLARITY, value)
    }

    // ── Balance ─────────────────────────────────────────────────────────

    /**
     * Get the current left/right balance.
     *
     * @return The balance value (0-60, center = 30).
     */
    fun getBalance(): Int {
        val value = transport.getData(KefApiPaths.DSP_BALANCE)
        require(value is KefValue.Int16Value) { "Unexpected value type for balance: $value" }
        return value.value
    }

    /**
     * Set the left/right balance.
     *
     * @param balance The balance value (0 = full left, 30 = center, 60 = full right).
     * @return true if the command was accepted.
     * @throws IllegalArgumentException if balance is outside 0-60.
     */
    fun setBalance(balance: Int): Boolean {
        require(balance in BALANCE_MIN..BALANCE_MAX) {
            "Balance must be between $BALANCE_MIN and $BALANCE_MAX, got $balance"
        }
        return transport.setData(KefApiPaths.DSP_BALANCE, KefValue.int16(balance))
    }

    /** Center the balance. */
    fun centerBalance(): Boolean = setBalance(BALANCE_CENTER)

    // ── Bass Extension ──────────────────────────────────────────────────

    /**
     * Get the current bass extension mode.
     *
     * @return The current [BassExtension].
     */
    fun getBassExtension(): BassExtension {
        val value = transport.getData(KefApiPaths.DSP_BASS_EXTENSION)
        require(value is KefValue.KefEnumValue) { "Unexpected value type for bass extension: $value" }
        return BassExtension.fromApiValue(value.enumValue)
    }

    /**
     * Set the bass extension mode.
     *
     * @param mode The desired [BassExtension].
     * @return true if the command was accepted.
     */
    fun setBassExtension(mode: BassExtension): Boolean {
        val value = KefValue.kefEnum(KefApiPaths.EnumTypes.BASS_EXTENSION, mode.apiValue)
        return transport.setData(KefApiPaths.DSP_BASS_EXTENSION, value)
    }

    // ── Desk Mode ───────────────────────────────────────────────────────

    /**
     * Check if desk mode EQ compensation is enabled.
     *
     * @return true if desk mode is enabled.
     */
    fun isDeskModeEnabled(): Boolean {
        val value = transport.getData(KefApiPaths.DSP_DESK_MODE)
        require(value is KefValue.BoolValue) { "Unexpected value type for desk mode: $value" }
        return value.value
    }

    /**
     * Enable or disable desk mode EQ compensation.
     * Desk mode reduces bass to compensate for boundary reinforcement
     * when speakers are placed on a desk.
     *
     * @param enabled true to enable, false to disable.
     * @return true if the command was accepted.
     */
    fun setDeskMode(enabled: Boolean): Boolean =
        transport.setData(KefApiPaths.DSP_DESK_MODE, KefValue.bool(enabled))

    // ── Wall Mode ───────────────────────────────────────────────────────

    /**
     * Check if wall mode EQ compensation is enabled.
     *
     * @return true if wall mode is enabled.
     */
    fun isWallModeEnabled(): Boolean {
        val value = transport.getData(KefApiPaths.DSP_WALL_MODE)
        require(value is KefValue.BoolValue) { "Unexpected value type for wall mode: $value" }
        return value.value
    }

    /**
     * Enable or disable wall mode EQ compensation.
     * Wall mode reduces bass to compensate for boundary reinforcement
     * when speakers are placed near a wall.
     *
     * @param enabled true to enable, false to disable.
     * @return true if the command was accepted.
     */
    fun setWallMode(enabled: Boolean): Boolean =
        transport.setData(KefApiPaths.DSP_WALL_MODE, KefValue.bool(enabled))

    // ── High-Pass Mode ──────────────────────────────────────────────────

    /**
     * Check if the high-pass filter is enabled.
     *
     * @return true if high-pass filter is enabled.
     */
    fun isHighPassModeEnabled(): Boolean {
        val value = transport.getData(KefApiPaths.DSP_HIGH_PASS_MODE)
        require(value is KefValue.BoolValue) { "Unexpected value type for high-pass mode: $value" }
        return value.value
    }

    /**
     * Enable or disable the high-pass filter.
     * Used when a subwoofer handles the low frequencies.
     *
     * @param enabled true to enable, false to disable.
     * @return true if the command was accepted.
     */
    fun setHighPassMode(enabled: Boolean): Boolean =
        transport.setData(KefApiPaths.DSP_HIGH_PASS_MODE, KefValue.bool(enabled))

    // ── Phase Correction ────────────────────────────────────────────────

    /**
     * Check if phase correction DSP is enabled.
     *
     * @return true if phase correction is enabled.
     */
    fun isPhaseCorrectionEnabled(): Boolean {
        val value = transport.getData(KefApiPaths.DSP_PHASE_CORRECTION)
        require(value is KefValue.BoolValue) { "Unexpected value type for phase correction: $value" }
        return value.value
    }

    /**
     * Enable or disable phase correction DSP.
     *
     * @param enabled true to enable, false to disable.
     * @return true if the command was accepted.
     */
    fun setPhaseCorrection(enabled: Boolean): Boolean =
        transport.setData(KefApiPaths.DSP_PHASE_CORRECTION, KefValue.bool(enabled))

    // ── Subwoofer Gain ──────────────────────────────────────────────────

    /**
     * Get the subwoofer output gain level.
     *
     * @return The subwoofer gain value.
     */
    fun getSubwooferGain(): Int {
        val value = transport.getData(KefApiPaths.DSP_SUBWOOFER_GAIN)
        require(value is KefValue.Int16Value) { "Unexpected value type for subwoofer gain: $value" }
        return value.value
    }

    /**
     * Set the subwoofer output gain level.
     *
     * @param gain The desired gain level.
     * @return true if the command was accepted.
     */
    fun setSubwooferGain(gain: Int): Boolean =
        transport.setData(KefApiPaths.DSP_SUBWOOFER_GAIN, KefValue.int16(gain))

    // ── Subwoofer Polarity ──────────────────────────────────────────────

    /**
     * Get the subwoofer polarity setting.
     *
     * @return The current [SubwooferPolarity].
     */
    fun getSubwooferPolarity(): SubwooferPolarity {
        val value = transport.getData(KefApiPaths.DSP_SUBWOOFER_POLARITY)
        require(value is KefValue.KefEnumValue) { "Unexpected value type for subwoofer polarity: $value" }
        return SubwooferPolarity.fromApiValue(value.enumValue)
    }

    /**
     * Set the subwoofer polarity.
     *
     * @param polarity The desired [SubwooferPolarity].
     * @return true if the command was accepted.
     */
    fun setSubwooferPolarity(polarity: SubwooferPolarity): Boolean {
        val value = KefValue.kefEnum(KefApiPaths.EnumTypes.SUBWOOFER_POLARITY, polarity.apiValue)
        return transport.setData(KefApiPaths.DSP_SUBWOOFER_POLARITY, value)
    }

    // ── Subwoofer Preset ────────────────────────────────────────────────

    /**
     * Get the subwoofer configuration preset.
     *
     * @return The current [SubwooferPreset].
     */
    fun getSubwooferPreset(): SubwooferPreset {
        val value = transport.getData(KefApiPaths.DSP_SUBWOOFER_PRESET)
        require(value is KefValue.KefEnumValue) { "Unexpected value type for subwoofer preset: $value" }
        return SubwooferPreset.fromApiValue(value.enumValue)
    }

    /**
     * Set the subwoofer configuration preset.
     *
     * @param preset The desired [SubwooferPreset].
     * @return true if the command was accepted.
     */
    fun setSubwooferPreset(preset: SubwooferPreset): Boolean {
        val value = KefValue.kefEnum(KefApiPaths.EnumTypes.SUBWOOFER_PRESET, preset.apiValue)
        return transport.setData(KefApiPaths.DSP_SUBWOOFER_PRESET, value)
    }

    // ── Snapshot ────────────────────────────────────────────────────────

    /**
     * Get a complete snapshot of all DSP settings.
     * Makes multiple API calls to retrieve all values.
     *
     * @return A [DspSettings] snapshot.
     */
    fun getAllSettings(): DspSettings = DspSettings(
        audioPolarity = getAudioPolarity(),
        balance = getBalance(),
        bassExtension = getBassExtension(),
        deskMode = isDeskModeEnabled(),
        wallMode = isWallModeEnabled(),
        highPassMode = isHighPassModeEnabled(),
        phaseCorrection = isPhaseCorrectionEnabled(),
        subwooferGain = getSubwooferGain(),
        subwooferPolarity = getSubwooferPolarity(),
        subwooferPreset = getSubwooferPreset()
    )
}
