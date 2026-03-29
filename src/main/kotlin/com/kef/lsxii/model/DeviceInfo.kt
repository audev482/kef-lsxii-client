package com.kef.lsxii.model

import com.kef.lsxii.model.enums.*

/**
 * Complete device information snapshot.
 */
data class DeviceInfo(
    /** User-assigned speaker name (e.g., "Basement speaker"). */
    val deviceName: String,
    /** Speaker model identifier (e.g., "SP4041" for KEF LSX II). */
    val modelName: String,
    /** Firmware version string. */
    val firmwareVersion: String,
    /** Primary speaker serial number. */
    val serialNumber: String,
    /** StreamSDK software version. */
    val softwareVersion: String,
    /** Firmware build type (e.g., "Release"). */
    val buildType: String,
    /** Hardware version string. */
    val hardwareVersion: String,
    /** Configured timezone (e.g., "America/New_York"). */
    val timezone: String,
    /** Inter-speaker connection mode. */
    val cableMode: CableMode,
    /** Which speaker is the master/primary unit. */
    val masterChannelMode: MasterChannelMode,
    /** Regional configuration. */
    val speakerContinent: SpeakerContinent,
    /** Whether volume limit is enabled. */
    val volumeLimit: Boolean,
    /** Multiroom group ID ("N/A" if not in a group). */
    val groupId: String,
    /** Multiroom group name ("N/A" if not in a group). */
    val groupName: String
)
