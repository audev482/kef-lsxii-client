package com.kef.lsxii.model.media

/**
 * Represents an item in the airable media browsing tree.
 *
 * The KEF speaker uses "airable" as a middleware layer for streaming services.
 * The browsing tree is hierarchical: services contain categories, categories
 * contain playlists/albums/artists, and those contain individual tracks.
 *
 * Items can be either **containers** (browsable, have children) or **playable**
 * (can be activated to start playback).
 *
 * @param title The display title of the item (e.g., "Flow", "Favourite Tracks", "Treehouse").
 * @param id The unique airable identifier (e.g., "airable://deezer/program/flow").
 * @param path The airable path used for API calls (e.g., "airable:https://...").
 * @param containerType The container type ("none" for most items, "dynamicContent" for live lists).
 * @param icon The icon/artwork URL, or null if not available.
 * @param serviceId The streaming service ID (e.g., "deezer", "tidal"), or null.
 * @param artist The artist name, if this is a track.
 * @param album The album name, if this is a track.
 * @param contentPlayContextPath The play context path for playable items, or null.
 * @param playLogicPath The play logic path for playable items, or null.
 * @param prePlayPath The pre-play path used to prepare track playback (with escaped backslashes), or null.
 * @param resources Available audio resources/qualities for playable tracks.
 */
data class AirableItem(
    val title: String,
    val id: String,
    val path: String,
    val containerType: String = "none",
    val icon: String? = null,
    val serviceId: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val contentPlayContextPath: String? = null,
    val playLogicPath: String? = null,
    val prePlayPath: String? = null,
    val resources: List<AirableResource> = emptyList()
) {
    /**
     * Whether this item is a playable track (has audio resources or a play context).
     */
    val isPlayable: Boolean
        get() = resources.isNotEmpty() || contentPlayContextPath != null

    /**
     * Whether this item is a browsable container (has children to explore).
     * Items without resources and without a play context are typically containers.
     */
    val isBrowsable: Boolean
        get() = resources.isEmpty() && contentPlayContextPath == null ||
                containerType != "none"

    /**
     * Whether this item is a program/mix (like Deezer Flow) that can be activated
     * to start continuous playback.
     */
    val isProgram: Boolean
        get() = contentPlayContextPath != null && playLogicPath != null && resources.isEmpty()

    override fun toString(): String = buildString {
        append(title)
        if (artist != null) append(" — $artist")
        if (album != null) append(" [$album]")
        if (isPlayable) append(" ▶")
        if (isBrowsable && !isProgram) append(" 📁")
        if (isProgram) append(" 🔀")
    }
}

/**
 * Represents an available audio resource/quality for a playable track.
 *
 * Tracks typically have multiple resources at different quality levels
 * (e.g., FLAC 1411kbps, MP3 320kbps, MP3 128kbps).
 *
 * @param uid The unique resource identifier within the track.
 * @param title The quality description (e.g., "FLAC, 1411kb/s").
 * @param mimeType The audio MIME type (e.g., "audio/flac", "audio/mpeg").
 * @param codec The audio codec (e.g., "FLAC", "MP3").
 * @param bitRate The nominal bitrate in bits per second.
 * @param sampleFrequency The sample rate in Hz (e.g., 44100), or null for lossy.
 * @param bitsPerSample The bit depth (e.g., 16), or null for lossy.
 * @param nrAudioChannels The number of audio channels (e.g., 2), or null.
 * @param uri The streaming URI for this resource.
 */
data class AirableResource(
    val uid: String,
    val title: String,
    val mimeType: String,
    val codec: String,
    val bitRate: Int,
    val sampleFrequency: Int? = null,
    val bitsPerSample: Int? = null,
    val nrAudioChannels: Int? = null,
    val uri: String
) {
    /**
     * Whether this is a lossless resource (FLAC, ALAC, etc.).
     */
    val isLossless: Boolean
        get() = codec.equals("FLAC", ignoreCase = true) ||
                codec.equals("ALAC", ignoreCase = true) ||
                mimeType.contains("flac", ignoreCase = true)

    override fun toString(): String = "$codec ${bitRate / 1000}kbps"
}

/**
 * Result of browsing an airable path, containing the parent item info and child items.
 *
 * @param parent Information about the browsed container (title, path, etc.).
 * @param items The child items found at this level.
 * @param totalCount The total number of children (may be more than [items] if paginated).
 */
data class AirableBrowseResult(
    val parent: AirableParentInfo,
    val items: List<AirableItem>,
    val totalCount: Int
)

/**
 * Information about the parent container when browsing.
 *
 * @param title The container title (e.g., "Deezer", "My library").
 * @param id The container's airable ID.
 * @param path The container's airable path.
 * @param serviceId The streaming service ID, or null.
 */
data class AirableParentInfo(
    val title: String,
    val id: String,
    val path: String,
    val serviceId: String? = null
)

/**
 * Result of activating (playing) an airable item.
 *
 * @param success Whether the activation was accepted by the speaker.
 * @param path The path that was activated.
 */
data class AirableActivateResult(
    val success: Boolean,
    val path: String
)
