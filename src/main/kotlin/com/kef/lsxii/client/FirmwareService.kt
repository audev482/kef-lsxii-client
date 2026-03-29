package com.kef.lsxii.client

import com.kef.lsxii.api.KefApiPaths
import com.kef.lsxii.api.KefApiTransport
import com.kef.lsxii.model.values.KefValue

/**
 * Service for firmware information and update checks.
 */
class FirmwareService internal constructor(private val transport: KefApiTransport) {

    /**
     * Check for firmware updates.
     *
     * @return true if an update is available, false if no update (null response).
     */
    fun checkForUpdate(): Boolean {
        val value = transport.getData(KefApiPaths.CHECK_FOR_UPDATE)
        return value !is KefValue.NullValue
    }

    /**
     * Get the current firmware version string.
     *
     * @return The firmware version.
     */
    fun getFirmwareVersion(): String {
        val value = transport.getData(KefApiPaths.FIRMWARE_VERSION)
        require(value is KefValue.StringValue) { "Unexpected value type for firmware version: $value" }
        return value.value
    }

    /**
     * Get the current software/SDK version string.
     *
     * @return The software version.
     */
    fun getSoftwareVersion(): String {
        val value = transport.getData(KefApiPaths.SOFTWARE_VERSION)
        require(value is KefValue.StringValue) { "Unexpected value type for software version: $value" }
        return value.value
    }
}
