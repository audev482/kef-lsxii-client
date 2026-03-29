package com.kef.lsxii.client

import com.kef.lsxii.api.KefApiPaths
import com.kef.lsxii.api.KefApiTransport
import com.kef.lsxii.model.DeviceInfo
import com.kef.lsxii.model.enums.*
import com.kef.lsxii.model.values.KefValue

/**
 * Service for retrieving device information and identification.
 */
class DeviceInfoService internal constructor(private val transport: KefApiTransport) {

    /**
     * User-assigned speaker name from `settings:/deviceName` (e.g. "Basement speaker").
     * This string is typically what the speaker advertises as its Bluetooth device name.
     */
    fun getDeviceName(): String {
        val value = transport.getData(KefApiPaths.DEVICE_NAME)
        require(value is KefValue.StringValue) { "Unexpected value type for device name: $value" }
        return value.value
    }

    /** Get the speaker model identifier (e.g., "SP4041" for KEF LSX II). */
    fun getModelName(): String {
        val value = transport.getData(KefApiPaths.MODEL_NAME)
        require(value is KefValue.StringValue) { "Unexpected value type for model name: $value" }
        return value.value
    }

    /** Get the firmware version string. */
    fun getFirmwareVersion(): String {
        val value = transport.getData(KefApiPaths.FIRMWARE_VERSION)
        require(value is KefValue.StringValue) { "Unexpected value type for firmware version: $value" }
        return value.value
    }

    /** Get the primary speaker serial number. */
    fun getSerialNumber(): String {
        val value = transport.getData(KefApiPaths.SERIAL_NUMBER)
        require(value is KefValue.StringValue) { "Unexpected value type for serial number: $value" }
        return value.value
    }

    /** Get the StreamSDK software version. */
    fun getSoftwareVersion(): String {
        val value = transport.getData(KefApiPaths.SOFTWARE_VERSION)
        require(value is KefValue.StringValue) { "Unexpected value type for software version: $value" }
        return value.value
    }

    /** Get the firmware build type (e.g., "Release"). */
    fun getBuildType(): String {
        val value = transport.getData(KefApiPaths.BUILD_TYPE)
        require(value is KefValue.StringValue) { "Unexpected value type for build type: $value" }
        return value.value
    }

    /** Get the hardware version string. */
    fun getHardwareVersion(): String {
        val value = transport.getData(KefApiPaths.HARDWARE_VERSION)
        require(value is KefValue.StringValue) { "Unexpected value type for hardware version: $value" }
        return value.value
    }

    /** Get the configured timezone (e.g., "America/New_York"). */
    fun getTimezone(): String {
        val value = transport.getData(KefApiPaths.TIMEZONE)
        require(value is KefValue.StringValue) { "Unexpected value type for timezone: $value" }
        return value.value
    }

    /** Get the inter-speaker connection mode (wired or wireless). */
    fun getCableMode(): CableMode {
        val value = transport.getData(KefApiPaths.CABLE_MODE)
        require(value is KefValue.KefEnumValue) { "Unexpected value type for cable mode: $value" }
        return CableMode.fromApiValue(value.enumValue)
    }

    /** Get which speaker is the master/primary unit (left or right). */
    fun getMasterChannelMode(): MasterChannelMode {
        val value = transport.getData(KefApiPaths.MASTER_CHANNEL_MODE)
        require(value is KefValue.KefEnumValue) { "Unexpected value type for master channel mode: $value" }
        return MasterChannelMode.fromApiValue(value.enumValue)
    }

    /** Get the regional configuration of the speaker. */
    fun getSpeakerContinent(): SpeakerContinent {
        val value = transport.getData(KefApiPaths.SPEAKER_CONTINENT)
        require(value is KefValue.KefEnumValue) { "Unexpected value type for speaker continent: $value" }
        return SpeakerContinent.fromApiValue(value.enumValue)
    }

    /** Check if the volume limit feature is enabled. */
    fun isVolumeLimitEnabled(): Boolean {
        val value = transport.getData(KefApiPaths.VOLUME_LIMIT)
        require(value is KefValue.BoolValue) { "Unexpected value type for volume limit: $value" }
        return value.value
    }

    /** Get the multiroom group ID ("N/A" if not in a group). */
    fun getGroupId(): String {
        val value = transport.getData(KefApiPaths.GROUP_ID)
        require(value is KefValue.StringValue) { "Unexpected value type for group ID: $value" }
        return value.value
    }

    /** Get the multiroom group name ("N/A" if not in a group). */
    fun getGroupName(): String {
        val value = transport.getData(KefApiPaths.GROUP_NAME)
        require(value is KefValue.StringValue) { "Unexpected value type for group name: $value" }
        return value.value
    }

    /**
     * Get the primary MAC address of the speaker.
     *
     * Reads from `settings:/system/primaryMacAddress`.
     *
     * @return The MAC address string.
     */
    fun getMacAddress(): String {
        val value = transport.getData(KefApiPaths.MAC_ADDRESS)
        require(value is KefValue.StringValue) { "Unexpected value type for MAC address: $value" }
        return value.value
    }

    /**
     * Get the release text containing model and firmware version.
     *
     * The release text is a combined string like "SP4041_P2.3.1.240" where
     * the part before the underscore is the model code and the part after
     * is the firmware version. This matches the `settings:/releasetext` path
     * used by the pykefcontrol reference implementation.
     *
     * @return The raw release text string.
     */
    fun getReleaseText(): String {
        val value = transport.getData(KefApiPaths.RELEASE_TEXT)
        require(value is KefValue.StringValue) { "Unexpected value type for release text: $value" }
        return value.value
    }

    /**
     * Get the speaker model from the release text.
     *
     * Parses the model code from the release text (e.g., "SP4041" from "SP4041_P2.3.1.240").
     * This matches the pykefcontrol `speaker_model` property.
     *
     * @return The model code string.
     */
    fun getSpeakerModel(): String = getReleaseText().split("_")[0]

    /**
     * Get the firmware version from the release text.
     *
     * Parses the version from the release text (e.g., "P2.3.1.240" from "SP4041_P2.3.1.240").
     * This matches the pykefcontrol `firmware_version` property.
     *
     * @return The firmware version string.
     */
    fun getFirmwareVersionFromRelease(): String = getReleaseText().split("_").getOrElse(1) { "" }

    /**
     * Get a complete snapshot of all device information.
     * Makes multiple API calls to retrieve all values.
     *
     * @return A [DeviceInfo] snapshot.
     */
    fun getAll(): DeviceInfo = DeviceInfo(
        deviceName = getDeviceName(),
        modelName = getModelName(),
        firmwareVersion = getFirmwareVersion(),
        serialNumber = getSerialNumber(),
        softwareVersion = getSoftwareVersion(),
        buildType = getBuildType(),
        hardwareVersion = getHardwareVersion(),
        timezone = getTimezone(),
        cableMode = getCableMode(),
        masterChannelMode = getMasterChannelMode(),
        speakerContinent = getSpeakerContinent(),
        volumeLimit = isVolumeLimitEnabled(),
        groupId = getGroupId(),
        groupName = getGroupName()
    )
}
