package com.kef.lsxii.model.enums

/**
 * Known streaming services available through the KEF speaker's airable middleware.
 *
 * The speaker uses "airable" as a middleware layer to access various streaming
 * services. Each service has a unique ID used in API paths.
 *
 * @param serviceId The service identifier used in airable API paths.
 * @param displayName The human-readable service name.
 */
enum class StreamingServiceId(val serviceId: String, val displayName: String) {
    /** Internet radio stations. */
    RADIO("airable.radios", "Radio"),

    /** Podcast feeds. */
    PODCASTS("airable.feeds", "Podcasts"),

    /** TIDAL streaming service. */
    TIDAL("tidal", "TIDAL"),

    /** Deezer streaming service. */
    DEEZER("deezer", "Deezer"),

    /** Qobuz hi-res streaming service. */
    QOBUZ("qobuz", "Qobuz"),

    /** Amazon Music streaming service. */
    AMAZON_MUSIC("amazon", "Amazon Music"),

    /** HIGHRESAUDIO streaming service. */
    HIGHRESAUDIO("highresaudio", "HIGHRESAUDIO"),

    /** Sony Select streaming service. */
    SONY_SELECT("sonyselect", "Sony Select");

    companion object {
        /**
         * Find a streaming service by its service ID.
         *
         * @param serviceId The service ID string (e.g., "deezer", "tidal").
         * @return The matching [StreamingServiceId], or null if not found.
         */
        fun fromServiceId(serviceId: String): StreamingServiceId? =
            entries.find { it.serviceId.equals(serviceId, ignoreCase = true) }
    }
}
