package com.kef.lsxii.model.enums

/**
 * Auto-standby timeout modes for the KEF LSX II.
 */
enum class StandbyMode(val apiValue: String) {
    /** Speaker goes to standby after 20 minutes of inactivity. */
    STANDBY_20_MINS("standby_20mins"),
    /** Speaker goes to standby after 60 minutes of inactivity. */
    STANDBY_60_MINS("standby_60mins"),
    /** Speaker never auto-enters standby. */
    STANDBY_NONE("standby_none");

    companion object {
        fun fromApiValue(value: String): StandbyMode =
            entries.find { it.apiValue == value }
                ?: throw IllegalArgumentException("Unknown standby mode: $value")
    }
}
