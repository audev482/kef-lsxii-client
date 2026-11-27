package com.kef.lsxii.client

import com.kef.lsxii.api.KefApiException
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
 *
 * Automatically supports both **DSP v2** (`settings:/kef/dsp/v2/...`, KEF firmware 3.x)
 * and legacy **DSP v1** (`settings:/kef/dsp/...`, KEF firmware 2.x).
 */
class DspService internal constructor(private val transport: KefApiTransport) {

    @Volatile
    private var useV2Dsp: Boolean? = null

    companion object {
        /** Legacy (firmware 2.x) minimum balance value (full left). */
        const val BALANCE_MIN = 0

        /** Legacy (firmware 2.x) center balance value. */
        const val BALANCE_CENTER = 30

        /** Legacy (firmware 2.x) maximum balance value (full right). */
        const val BALANCE_MAX = 60

        /** Firmware 3.x (DSP v2) minimum balance value (full left). */
        const val BALANCE_V2_MIN = -30

        /** Firmware 3.x (DSP v2) center balance value. */
        const val BALANCE_V2_CENTER = 0

        /** Firmware 3.x (DSP v2) maximum balance value (full right). */
        const val BALANCE_V2_MAX = 30
    }

    /**
     * Returns whether this speaker uses the firmware 3.x DSP v2 API (`settings:/kef/dsp/v2/...`).
     * Probes the speaker once and caches the result.
     */
    fun isV2Dsp(): Boolean {
        useV2Dsp?.let { return it }
        val v2 = try {
            transport.getData(KefApiPaths.DSP_V2_BALANCE)
            true
        } catch (_: KefApiException) {
            false
        }
        useV2Dsp = v2
        return v2
    }

    private fun <T> withDspVersion(v2Call: () -> T, v1Call: () -> T): T {
        val cached = useV2Dsp
        if (cached == true) return v2Call()
        if (cached == false) return v1Call()
        return try {
            v2Call().also { useV2Dsp = true }
        } catch (_: KefApiException) {
            v1Call().also { useV2Dsp = false }
        }
    }

    private fun extractStringOrEnum(value: KefValue, label: String): String = when (value) {
        is KefValue.StringValue -> value.value
        is KefValue.KefEnumValue -> value.enumValue
        else -> throw IllegalArgumentException("Unexpected value type for $label: $value")
    }

    private fun extractInt(value: KefValue, label: String): Int = when (value) {
        is KefValue.Int32Value -> value.value
        is KefValue.Int16Value -> value.value
        else -> throw IllegalArgumentException("Unexpected value type for $label: $value")
    }

    private fun extractDouble(value: KefValue, label: String): Double = when (value) {
        is KefValue.DoubleValue -> value.value
        is KefValue.Int32Value -> value.value.toDouble()
        is KefValue.Int16Value -> value.value.toDouble()
        else -> throw IllegalArgumentException("Unexpected value type for $label: $value")
    }

    // ── Audio Polarity ──────────────────────────────────────────────────

    /**
     * Get the current audio polarity setting.
     *
     * @return The current [AudioPolarity].
     */
    fun getAudioPolarity(): AudioPolarity = withDspVersion(
        v2Call = {
            val value = transport.getData(KefApiPaths.DSP_V2_AUDIO_POLARITY)
            AudioPolarity.fromApiValue(extractStringOrEnum(value, "audio polarity"))
        },
        v1Call = {
            val value = transport.getData(KefApiPaths.DSP_AUDIO_POLARITY)
            AudioPolarity.fromApiValue(extractStringOrEnum(value, "audio polarity"))
        }
    )

    /**
     * Set the audio polarity.
     *
     * @param polarity The desired [AudioPolarity].
     * @return true if the command was accepted.
     */
    fun setAudioPolarity(polarity: AudioPolarity): Boolean = withDspVersion(
        v2Call = {
            transport.setData(KefApiPaths.DSP_V2_AUDIO_POLARITY, KefValue.string(polarity.apiValue))
        },
        v1Call = {
            val value = KefValue.kefEnum(KefApiPaths.EnumTypes.AUDIO_POLARITY, polarity.apiValue)
            transport.setData(KefApiPaths.DSP_AUDIO_POLARITY, value)
        }
    )

    // ── Balance ─────────────────────────────────────────────────────────

    /**
     * Get the current left/right balance.
     *
     * - Firmware 3.x (DSP v2): `-30` (full left) to `30` (full right), center = `0`.
     * - Firmware 2.x (DSP v1): `0` (full left) to `60` (full right), center = `30`.
     *
     * @return The balance value.
     */
    fun getBalance(): Int = withDspVersion(
        v2Call = {
            extractInt(transport.getData(KefApiPaths.DSP_V2_BALANCE), "balance")
        },
        v1Call = {
            extractInt(transport.getData(KefApiPaths.DSP_BALANCE), "balance")
        }
    )

    /**
     * Set the left/right balance.
     *
     * - Firmware 3.x (DSP v2): `-30` (full left) to `30` (full right), center = `0`.
     * - Firmware 2.x (DSP v1): `0` (full left) to `60` (full right), center = `30`.
     *
     * @param balance The desired balance value.
     * @return true if the command was accepted.
     * @throws IllegalArgumentException if balance is outside the speaker's valid range.
     */
    fun setBalance(balance: Int): Boolean {
        return if (isV2Dsp()) {
            require(balance in BALANCE_V2_MIN..BALANCE_V2_MAX) {
                "Balance must be between $BALANCE_V2_MIN and $BALANCE_V2_MAX on DSP v2, got $balance"
            }
            transport.setData(KefApiPaths.DSP_V2_BALANCE, KefValue.int32(balance))
        } else {
            require(balance in BALANCE_MIN..BALANCE_MAX) {
                "Balance must be between $BALANCE_MIN and $BALANCE_MAX, got $balance"
            }
            transport.setData(KefApiPaths.DSP_BALANCE, KefValue.int16(balance))
        }
    }

    /** Center the balance (`0` on firmware 3.x DSP v2, `30` on firmware 2.x DSP v1). */
    fun centerBalance(): Boolean = setBalance(if (isV2Dsp()) BALANCE_V2_CENTER else BALANCE_CENTER)

    // ── Bass Extension ──────────────────────────────────────────────────

    /**
     * Get the current bass extension mode.
     *
     * @return The current [BassExtension].
     */
    fun getBassExtension(): BassExtension = withDspVersion(
        v2Call = {
            val value = transport.getData(KefApiPaths.DSP_V2_BASS_EXTENSION)
            BassExtension.fromApiValue(extractStringOrEnum(value, "bass extension"))
        },
        v1Call = {
            val value = transport.getData(KefApiPaths.DSP_BASS_EXTENSION)
            BassExtension.fromApiValue(extractStringOrEnum(value, "bass extension"))
        }
    )

    /**
     * Set the bass extension mode.
     *
     * @param mode The desired [BassExtension].
     * @return true if the command was accepted.
     */
    fun setBassExtension(mode: BassExtension): Boolean = withDspVersion(
        v2Call = {
            transport.setData(KefApiPaths.DSP_V2_BASS_EXTENSION, KefValue.string(mode.apiValue))
        },
        v1Call = {
            val value = KefValue.kefEnum(KefApiPaths.EnumTypes.BASS_EXTENSION, mode.apiValue)
            transport.setData(KefApiPaths.DSP_BASS_EXTENSION, value)
        }
    )

    // ── Desk Mode ───────────────────────────────────────────────────────

    /**
     * Check if desk mode EQ compensation is enabled.
     *
     * @return true if desk mode is enabled.
     */
    fun isDeskModeEnabled(): Boolean = withDspVersion(
        v2Call = {
            val value = transport.getData(KefApiPaths.DSP_V2_DESK_MODE)
            require(value is KefValue.BoolValue) { "Unexpected value type for desk mode: $value" }
            value.value
        },
        v1Call = {
            val value = transport.getData(KefApiPaths.DSP_DESK_MODE)
            require(value is KefValue.BoolValue) { "Unexpected value type for desk mode: $value" }
            value.value
        }
    )

    /**
     * Enable or disable desk mode EQ compensation.
     * Desk mode reduces bass to compensate for boundary reinforcement
     * when speakers are placed on a desk.
     *
     * @param enabled true to enable, false to disable.
     * @return true if the command was accepted.
     */
    fun setDeskMode(enabled: Boolean): Boolean = withDspVersion(
        v2Call = { transport.setData(KefApiPaths.DSP_V2_DESK_MODE, KefValue.bool(enabled)) },
        v1Call = { transport.setData(KefApiPaths.DSP_DESK_MODE, KefValue.bool(enabled)) }
    )

    /** Get the desk mode attenuation setting in dB (`-10.0` to `0.0`, firmware 3.x DSP v2). */
    fun getDeskModeSetting(): Double =
        extractDouble(transport.getData(KefApiPaths.DSP_V2_DESK_MODE_SETTING), "desk mode setting")

    /** Set the desk mode attenuation setting in dB (`-10.0` to `0.0`, 0.5 step, firmware 3.x DSP v2). */
    fun setDeskModeSetting(db: Double): Boolean {
        require(db in -10.0..0.0) { "Desk mode setting must be between -10.0 and 0.0 dB, got $db" }
        return transport.setData(KefApiPaths.DSP_V2_DESK_MODE_SETTING, KefValue.double(db))
    }

    // ── Wall Mode ───────────────────────────────────────────────────────

    /**
     * Check if wall mode EQ compensation is enabled.
     *
     * @return true if wall mode is enabled.
     */
    fun isWallModeEnabled(): Boolean = withDspVersion(
        v2Call = {
            val value = transport.getData(KefApiPaths.DSP_V2_WALL_MODE)
            require(value is KefValue.BoolValue) { "Unexpected value type for wall mode: $value" }
            value.value
        },
        v1Call = {
            val value = transport.getData(KefApiPaths.DSP_WALL_MODE)
            require(value is KefValue.BoolValue) { "Unexpected value type for wall mode: $value" }
            value.value
        }
    )

    /**
     * Enable or disable wall mode EQ compensation.
     * Wall mode reduces bass to compensate for boundary reinforcement
     * when speakers are placed near a wall.
     *
     * @param enabled true to enable, false to disable.
     * @return true if the command was accepted.
     */
    fun setWallMode(enabled: Boolean): Boolean = withDspVersion(
        v2Call = { transport.setData(KefApiPaths.DSP_V2_WALL_MODE, KefValue.bool(enabled)) },
        v1Call = { transport.setData(KefApiPaths.DSP_WALL_MODE, KefValue.bool(enabled)) }
    )

    /** Get the wall mode attenuation setting in dB (`-10.0` to `0.0`, firmware 3.x DSP v2). */
    fun getWallModeSetting(): Double =
        extractDouble(transport.getData(KefApiPaths.DSP_V2_WALL_MODE_SETTING), "wall mode setting")

    /** Set the wall mode attenuation setting in dB (`-10.0` to `0.0`, 0.5 step, firmware 3.x DSP v2). */
    fun setWallModeSetting(db: Double): Boolean {
        require(db in -10.0..0.0) { "Wall mode setting must be between -10.0 and 0.0 dB, got $db" }
        return transport.setData(KefApiPaths.DSP_V2_WALL_MODE_SETTING, KefValue.double(db))
    }

    // ── Treble / Dialogue (DSP v2) ──────────────────────────────────────

    /** Get the treble trim in dB (`-3.0` to `3.0`, firmware 3.x DSP v2). */
    fun getTrebleAmount(): Double =
        extractDouble(transport.getData(KefApiPaths.DSP_V2_TREBLE_AMOUNT), "treble amount")

    /** Set the treble trim in dB (`-3.0` to `3.0`, 0.25 step, firmware 3.x DSP v2). */
    fun setTrebleAmount(db: Double): Boolean {
        require(db in -3.0..3.0) { "Treble amount must be between -3.0 and 3.0 dB, got $db" }
        return transport.setData(KefApiPaths.DSP_V2_TREBLE_AMOUNT, KefValue.double(db))
    }

    /** Check if dialogue mode is enabled (firmware 3.x DSP v2). */
    fun isDialogueModeEnabled(): Boolean {
        val value = transport.getData(KefApiPaths.DSP_V2_DIALOGUE_MODE)
        require(value is KefValue.BoolValue) { "Unexpected value type for dialogue mode: $value" }
        return value.value
    }

    /** Enable or disable dialogue mode (firmware 3.x DSP v2). */
    fun setDialogueMode(enabled: Boolean): Boolean =
        transport.setData(KefApiPaths.DSP_V2_DIALOGUE_MODE, KefValue.bool(enabled))

    // ── High-Pass Mode ──────────────────────────────────────────────────

    /**
     * Check if the high-pass filter is enabled.
     *
     * @return true if high-pass filter is enabled.
     */
    fun isHighPassModeEnabled(): Boolean = withDspVersion(
        v2Call = {
            val value = transport.getData(KefApiPaths.DSP_V2_HIGH_PASS_MODE)
            require(value is KefValue.BoolValue) { "Unexpected value type for high-pass mode: $value" }
            value.value
        },
        v1Call = {
            val value = transport.getData(KefApiPaths.DSP_HIGH_PASS_MODE)
            require(value is KefValue.BoolValue) { "Unexpected value type for high-pass mode: $value" }
            value.value
        }
    )

    /**
     * Enable or disable the high-pass filter.
     * Used when a subwoofer handles the low frequencies.
     *
     * @param enabled true to enable, false to disable.
     * @return true if the command was accepted.
     */
    fun setHighPassMode(enabled: Boolean): Boolean = withDspVersion(
        v2Call = { transport.setData(KefApiPaths.DSP_V2_HIGH_PASS_MODE, KefValue.bool(enabled)) },
        v1Call = { transport.setData(KefApiPaths.DSP_HIGH_PASS_MODE, KefValue.bool(enabled)) }
    )

    // ── Phase Correction ────────────────────────────────────────────────

    /**
     * Check if phase correction DSP is enabled.
     *
     * @return true if phase correction is enabled.
     */
    fun isPhaseCorrectionEnabled(): Boolean = withDspVersion(
        v2Call = {
            val value = transport.getData(KefApiPaths.DSP_V2_PHASE_CORRECTION)
            require(value is KefValue.BoolValue) { "Unexpected value type for phase correction: $value" }
            value.value
        },
        v1Call = {
            val value = transport.getData(KefApiPaths.DSP_PHASE_CORRECTION)
            require(value is KefValue.BoolValue) { "Unexpected value type for phase correction: $value" }
            value.value
        }
    )

    /**
     * Enable or disable phase correction DSP.
     *
     * @param enabled true to enable, false to disable.
     * @return true if the command was accepted.
     */
    fun setPhaseCorrection(enabled: Boolean): Boolean = withDspVersion(
        v2Call = { transport.setData(KefApiPaths.DSP_V2_PHASE_CORRECTION, KefValue.bool(enabled)) },
        v1Call = { transport.setData(KefApiPaths.DSP_PHASE_CORRECTION, KefValue.bool(enabled)) }
    )

    // ── Subwoofer Gain ──────────────────────────────────────────────────

    /**
     * Get the subwoofer output gain level.
     *
     * @return The subwoofer gain value (`-10` to `10` dB on firmware 3.x DSP v2).
     */
    fun getSubwooferGain(): Int = withDspVersion(
        v2Call = { extractInt(transport.getData(KefApiPaths.DSP_V2_SUBWOOFER_GAIN), "subwoofer gain") },
        v1Call = { extractInt(transport.getData(KefApiPaths.DSP_SUBWOOFER_GAIN), "subwoofer gain") }
    )

    /**
     * Set the subwoofer output gain level.
     *
     * @param gain The desired gain level.
     * @return true if the command was accepted.
     */
    fun setSubwooferGain(gain: Int): Boolean = withDspVersion(
        v2Call = { transport.setData(KefApiPaths.DSP_V2_SUBWOOFER_GAIN, KefValue.int32(gain)) },
        v1Call = { transport.setData(KefApiPaths.DSP_SUBWOOFER_GAIN, KefValue.int16(gain)) }
    )

    // ── Subwoofer Polarity ──────────────────────────────────────────────

    /**
     * Get the subwoofer polarity setting.
     *
     * @return The current [SubwooferPolarity].
     */
    fun getSubwooferPolarity(): SubwooferPolarity = withDspVersion(
        v2Call = {
            val value = transport.getData(KefApiPaths.DSP_V2_SUBWOOFER_POLARITY)
            SubwooferPolarity.fromApiValue(extractStringOrEnum(value, "subwoofer polarity"))
        },
        v1Call = {
            val value = transport.getData(KefApiPaths.DSP_SUBWOOFER_POLARITY)
            SubwooferPolarity.fromApiValue(extractStringOrEnum(value, "subwoofer polarity"))
        }
    )

    /**
     * Set the subwoofer polarity.
     *
     * @param polarity The desired [SubwooferPolarity].
     * @return true if the command was accepted.
     */
    fun setSubwooferPolarity(polarity: SubwooferPolarity): Boolean = withDspVersion(
        v2Call = {
            transport.setData(KefApiPaths.DSP_V2_SUBWOOFER_POLARITY, KefValue.string(polarity.apiValue))
        },
        v1Call = {
            val value = KefValue.kefEnum(KefApiPaths.EnumTypes.SUBWOOFER_POLARITY, polarity.apiValue)
            transport.setData(KefApiPaths.DSP_SUBWOOFER_POLARITY, value)
        }
    )

    // ── Subwoofer Preset ────────────────────────────────────────────────

    /**
     * Get the subwoofer configuration preset.
     *
     * @return The current [SubwooferPreset].
     */
    fun getSubwooferPreset(): SubwooferPreset = withDspVersion(
        v2Call = {
            val value = transport.getData(KefApiPaths.DSP_V2_SUBWOOFER_PRESET)
            SubwooferPreset.fromApiValue(extractStringOrEnum(value, "subwoofer preset"))
        },
        v1Call = {
            val value = transport.getData(KefApiPaths.DSP_SUBWOOFER_PRESET)
            SubwooferPreset.fromApiValue(extractStringOrEnum(value, "subwoofer preset"))
        }
    )

    /**
     * Set the subwoofer configuration preset.
     *
     * @param preset The desired [SubwooferPreset].
     * @return true if the command was accepted.
     */
    fun setSubwooferPreset(preset: SubwooferPreset): Boolean = withDspVersion(
        v2Call = {
            transport.setData(KefApiPaths.DSP_V2_SUBWOOFER_PRESET, KefValue.string(preset.apiValue))
        },
        v1Call = {
            val value = KefValue.kefEnum(KefApiPaths.EnumTypes.SUBWOOFER_PRESET, preset.apiValue)
            transport.setData(KefApiPaths.DSP_SUBWOOFER_PRESET, value)
        }
    )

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
