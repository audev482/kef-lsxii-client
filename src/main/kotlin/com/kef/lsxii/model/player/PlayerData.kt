package com.kef.lsxii.model.player

import com.kef.lsxii.model.enums.PlaybackState
import kotlinx.serialization.json.*

/**
 * Current playback state and track information returned by `player:player/data`.
 */
data class PlayerData(
    /** Error message (empty string if no error). */
    val error: String,
    /** Play session identifier. */
    val playId: PlayId,
    /** Track metadata and roles. */
    val trackRoles: TrackRoles,
    /** Available playback controls. */
    val controls: PlaybackControls,
    /** Current playback state. */
    val state: PlaybackState,
    /** Playback status including duration (null if not playing). */
    val status: PlaybackStatus?
) {
    companion object {
        /**
         * Parse a [JsonObject] from the API into a [PlayerData] instance.
         */
        fun fromJson(json: JsonObject): PlayerData {
            val error = json["error"]?.jsonPrimitive?.content ?: ""

            val playIdObj = json["playId"]?.jsonObject
            val playId = PlayId(
                timestamp = playIdObj?.get("timestamp")?.jsonPrimitive?.long ?: 0L,
                systemMemberId = playIdObj?.get("systemMemberId")?.jsonPrimitive?.content ?: ""
            )

            val trackRolesObj = json["trackRoles"]?.jsonObject
            val trackRoles = TrackRoles.fromJson(trackRolesObj)

            val controlsObj = json["controls"]?.jsonObject
            val controls = PlaybackControls(
                pause = controlsObj?.get("pause")?.jsonPrimitive?.boolean ?: false,
                previous = controlsObj?.get("previous")?.jsonPrimitive?.boolean ?: false,
                next = controlsObj?.get("next_")?.jsonPrimitive?.boolean ?: false
            )

            val stateStr = json["state"]?.jsonPrimitive?.content ?: "stopped"
            val state = PlaybackState.fromApiValue(stateStr)

            val statusObj = json["status"]?.jsonObject
            val status = if (statusObj != null) {
                PlaybackStatus(
                    duration = statusObj["duration"]?.jsonPrimitive?.longOrNull
                )
            } else null

            return PlayerData(
                error = error,
                playId = playId,
                trackRoles = trackRoles,
                controls = controls,
                state = state,
                status = status
            )
        }
    }
}

/**
 * Play session identifier.
 */
data class PlayId(
    /** Timestamp of the play session. */
    val timestamp: Long,
    /** System member ID of the speaker. */
    val systemMemberId: String
)

/**
 * Playback status information.
 */
data class PlaybackStatus(
    /** Total track duration in milliseconds. */
    val duration: Long?
)

/**
 * Track metadata and roles.
 */
data class TrackRoles(
    /** Type of audio content (e.g., "song", "audioBroadcast"). */
    val audioType: String,
    /** Media type (usually "audio"). */
    val type: String,
    /** Internal playback path (e.g., "kef:/playlogic/TV"). */
    val path: String,
    /** Track title or source name. */
    val title: String,
    /** Album art URL (for streaming sources, may be null). */
    val icon: String?,
    /** Media metadata. */
    val mediaData: MediaData
) {
    companion object {
        fun fromJson(json: JsonObject?): TrackRoles {
            if (json == null) return TrackRoles(
                "", "", "", "", null,
                MediaData(MetaData("", "", "", "", null), null)
            )

            val mediaDataObj = json["mediaData"]?.jsonObject
            val metaDataObj = mediaDataObj?.get("metaData")?.jsonObject
            val metaData = MetaData(
                artist = metaDataObj?.get("artist")?.jsonPrimitive?.content ?: "",
                album = metaDataObj?.get("album")?.jsonPrimitive?.content ?: "",
                serviceID = metaDataObj?.get("serviceID")?.jsonPrimitive?.content ?: "",
                playLogicPath = metaDataObj?.get("playLogicPath")?.jsonPrimitive?.content ?: "",
                albumArtist = metaDataObj?.get("albumArtist")?.jsonPrimitive?.contentOrNull
            )

            val activeResourceObj = mediaDataObj?.get("activeResource")?.jsonObject
            val activeResource = if (activeResourceObj != null) {
                ActiveResource(
                    codec = activeResourceObj["codec"]?.jsonPrimitive?.contentOrNull,
                    mimeType = activeResourceObj["mimeType"]?.jsonPrimitive?.contentOrNull,
                    bitRate = activeResourceObj["bitRate"]?.jsonPrimitive?.longOrNull,
                    sampleFrequency = activeResourceObj["sampleFrequency"]?.jsonPrimitive?.intOrNull,
                    streamSampleRate = activeResourceObj["streamSampleRate"]?.jsonPrimitive?.intOrNull,
                    streamChannels = activeResourceObj["streamChannels"]?.jsonPrimitive?.intOrNull,
                    nrAudioChannels = activeResourceObj["nrAudioChannels"]?.jsonPrimitive?.intOrNull,
                    uri = activeResourceObj["uri"]?.jsonPrimitive?.contentOrNull
                )
            } else null

            return TrackRoles(
                audioType = json["audioType"]?.jsonPrimitive?.content ?: "",
                type = json["type"]?.jsonPrimitive?.content ?: "",
                path = json["path"]?.jsonPrimitive?.content ?: "",
                title = json["title"]?.jsonPrimitive?.content ?: "",
                icon = json["icon"]?.jsonPrimitive?.contentOrNull,
                mediaData = MediaData(metaData, activeResource)
            )
        }
    }
}

/**
 * Media data container.
 */
data class MediaData(
    /** Track metadata. */
    val metaData: MetaData,
    /**
     * Active audio resource with codec and stream information.
     * Only present when actively streaming (not for TV/optical/etc.).
     */
    val activeResource: ActiveResource?
)

/**
 * Track metadata from the streaming service.
 */
data class MetaData(
    /** Artist name (empty if not available, e.g., TV source). */
    val artist: String,
    /** Album name (empty if not available). */
    val album: String,
    /** Streaming service identifier (e.g., "deezer", "tidal", "TV", "Spotify"). */
    val serviceID: String,
    /** Internal play logic path. */
    val playLogicPath: String,
    /** Album artist (may differ from track artist on compilations). */
    val albumArtist: String?
)

/**
 * Active audio resource with codec and stream quality information.
 *
 * This matches the `activeResource` field in the pykefcontrol
 * `get_audio_codec_information()` method.
 */
data class ActiveResource(
    /** Audio codec (e.g., "FLAC", "MP3", "AAC"). */
    val codec: String?,
    /** MIME type (e.g., "audio/flac", "audio/mpeg"). */
    val mimeType: String?,
    /** Bit rate in bits per second (e.g., 1411000 for FLAC). */
    val bitRate: Long?,
    /** Sample frequency in Hz (e.g., 44100, 96000). */
    val sampleFrequency: Int?,
    /** Stream sample rate. */
    val streamSampleRate: Int?,
    /** Number of stream channels. */
    val streamChannels: Int?,
    /** Number of audio channels. */
    val nrAudioChannels: Int?,
    /** Stream URI. */
    val uri: String?
)
