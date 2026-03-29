package com.kef.lsxii.model.enums

/**
 * Source that wakes the speaker from standby when it receives a signal.
 */
enum class WakeUpSource(val apiValue: String) {
    TV("tv"),
    BLUETOOTH("bluetooth"),
    WIFI("wifi"),
    OPTICAL("optical"),
    COAXIAL("coaxial"),
    ANALOGUE("analogue"),
    USB("usb");

    companion object {
        fun fromApiValue(value: String): WakeUpSource =
            entries.find { it.apiValue.equals(value, ignoreCase = true) }
                ?: throw IllegalArgumentException("Unknown wake-up source: $value")
    }
}
