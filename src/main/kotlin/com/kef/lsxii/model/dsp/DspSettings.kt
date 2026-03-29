package com.kef.lsxii.model.dsp

import com.kef.lsxii.model.enums.*

/**
 * Complete snapshot of all DSP (Digital Signal Processing) settings.
 */
data class DspSettings(
    /** Audio signal polarity. */
    val audioPolarity: AudioPolarity,
    /** Left/right balance (0-60, center = 30). */
    val balance: Int,
    /** Bass extension mode. */
    val bassExtension: BassExtension,
    /** Desk mode EQ compensation enabled. */
    val deskMode: Boolean,
    /** Wall mode EQ compensation enabled. */
    val wallMode: Boolean,
    /** High-pass filter enabled (for subwoofer use). */
    val highPassMode: Boolean,
    /** Phase correction DSP enabled. */
    val phaseCorrection: Boolean,
    /** Subwoofer output gain. */
    val subwooferGain: Int,
    /** Subwoofer output polarity. */
    val subwooferPolarity: SubwooferPolarity,
    /** Subwoofer configuration preset. */
    val subwooferPreset: SubwooferPreset
)
