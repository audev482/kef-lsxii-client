package com.kef.lsxii.client

import com.kef.lsxii.api.KefApiPaths
import com.kef.lsxii.api.KefApiTransport
import com.kef.lsxii.model.enums.PlayMode
import com.kef.lsxii.model.enums.PlaybackState
import com.kef.lsxii.model.enums.PlayerControl
import com.kef.lsxii.model.player.PlayerData
import kotlinx.serialization.json.*

/**
 * Service for retrieving player state and controlling playback.
 *
 * Provides methods for:
 * - **Reading player state** (`player:player/data` via getData)
 * - **Playback control** (`player:player/control` via setData with role "activate")
 * - **Reading playlist queue** (`playlists:pq/getitems` via getRows)
 * - **Track information** (title, artist, album art, etc.)
 */
class PlayerService internal constructor(private val transport: KefApiTransport) {

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Get the current playback state and track information.
     *
     * @return The current [PlayerData] including track info, controls, and state.
     */
    fun getPlayerData(): PlayerData {
        val rawJson = transport.getDataRaw(KefApiPaths.PLAYER_DATA)
        val array = json.parseToJsonElement(rawJson).jsonArray

        require(array.isNotEmpty() && array[0] !is JsonNull) {
            "No player data available"
        }

        return PlayerData.fromJson(array[0].jsonObject)
    }

    /**
     * Get the current playback state.
     *
     * @return The current [PlaybackState].
     */
    fun getPlaybackState(): PlaybackState = getPlayerData().state

    /**
     * Check if the speaker is currently playing.
     *
     * @return true if playing.
     */
    fun isPlaying(): Boolean = getPlaybackState() == PlaybackState.PLAYING

    /**
     * Check if the speaker is currently paused.
     *
     * @return true if paused.
     */
    fun isPaused(): Boolean = getPlaybackState() == PlaybackState.PAUSED

    /**
     * Check if the speaker is currently stopped.
     *
     * @return true if stopped.
     */
    fun isStopped(): Boolean = getPlaybackState() == PlaybackState.STOPPED

    /**
     * Send a playback control command.
     *
     * The KEF API expects the control command as a JSON object string:
     * `{"control":"pause"}` sent to `player:player/control` with role "activate".
     *
     * @param control The [PlayerControl] command to send.
     * @return true if the command was accepted.
     */
    fun sendControl(control: PlayerControl): Boolean {
        return try {
            val controlValue = """{"control":"${control.apiValue}"}"""
            transport.setDataString(KefApiPaths.PLAYER_CONTROL, controlValue, "activate")
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Resume playback. */
    fun play(): Boolean = sendControl(PlayerControl.PLAY)

    /** Pause playback. */
    fun pause(): Boolean = sendControl(PlayerControl.PAUSE)

    /** Skip to next track. */
    fun next(): Boolean = sendControl(PlayerControl.NEXT)

    /** Go to previous track. */
    fun previous(): Boolean = sendControl(PlayerControl.PREVIOUS)

    /**
     * Stop playback.
     *
     * **WARNING:** The `stop` command destroys the airable streaming session.
     * After calling stop, the speaker will not respond to activate commands
     * until the session is re-established (e.g., via the KEF Connect app or
     * a power cycle). Use [pause] instead to temporarily halt playback.
     */
    fun stop(): Boolean = sendControl(PlayerControl.STOP)

    /**
     * Toggle play/pause based on current state.
     *
     * @return true if the command was sent.
     */
    fun togglePlayPause(): Boolean {
        return if (isPlaying()) pause() else play()
    }

    /**
     * Get the currently playing track title.
     *
     * @return The track title, or null if nothing is playing.
     */
    fun getCurrentTitle(): String? {
        return try {
            val data = getPlayerData()
            data.trackRoles.title.ifEmpty { null }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Get the currently playing artist name.
     *
     * @return The artist name, or null if not available.
     */
    fun getCurrentArtist(): String? {
        return try {
            val data = getPlayerData()
            data.trackRoles.mediaData.metaData.artist.ifEmpty { null }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Get the album art URL for the currently playing track.
     *
     * @return The album art URL, or null if not available.
     */
    fun getAlbumArtUrl(): String? {
        return try {
            getPlayerData().trackRoles.icon
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Get the current playback position in milliseconds.
     *
     * Reads from `player:player/data/playTime` which returns an `i64_` value.
     * This matches the pykefcontrol `song_status` property.
     *
     * @return The current playback position in ms, or null if not playing.
     */
    fun getPlaybackPosition(): Long? {
        return try {
            val rawJson = transport.getDataRaw(KefApiPaths.PLAYER_PLAY_TIME)
            val array = json.parseToJsonElement(rawJson).jsonArray
            if (array.isEmpty() || array[0] is JsonNull) return null
            array[0].jsonObject["i64_"]?.jsonPrimitive?.long
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Get the total duration of the currently playing track in milliseconds.
     *
     * Reads from `player:player/data` → `status.duration`.
     * This matches the pykefcontrol `song_length` property.
     *
     * @return The track duration in ms, or null if not playing.
     */
    fun getSongLength(): Long? {
        return try {
            val data = getPlayerData()
            if (data.state != PlaybackState.PLAYING) return null
            data.status?.duration
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Get complete song information matching the pykefcontrol format.
     *
     * Returns a map with keys: title, artist, album, album_artist, cover_url, service_id.
     * This matches the pykefcontrol `get_song_information()` method.
     *
     * @return Map of song information, or empty map if not available.
     */
    fun getSongInformation(): Map<String, String?> {
        return try {
            val data = getPlayerData()
            val trackRoles = data.trackRoles
            val metaData = trackRoles.mediaData.metaData

            mapOf(
                "title" to trackRoles.title.ifEmpty { null },
                "artist" to metaData.artist.ifEmpty { null },
                "album" to metaData.album.ifEmpty { null },
                "album_artist" to (metaData.albumArtist?.ifEmpty { null } ?: metaData.artist.ifEmpty { null }),
                "cover_url" to trackRoles.icon,
                "service_id" to metaData.serviceID.ifEmpty { null }
            )
        } catch (_: Exception) {
            emptyMap()
        }
    }

    /**
     * Get audio codec information from the currently playing track.
     *
     * Returns codec, sample rate, and channel information from the active resource.
     * This matches the pykefcontrol `get_audio_codec_information()` method.
     *
     * @return Map of codec information, or empty map if not available.
     */
    fun getAudioCodecInformation(): Map<String, Any?> {
        return try {
            val data = getPlayerData()
            val activeResource = data.trackRoles.mediaData.activeResource ?: return emptyMap()
            val metaData = data.trackRoles.mediaData.metaData

            buildMap {
                put("codec", activeResource.codec)
                put("sampleFrequency", activeResource.sampleFrequency)
                put("streamSampleRate", activeResource.streamSampleRate)
                put("streamChannels", activeResource.streamChannels)
                put("nrAudioChannels", activeResource.nrAudioChannels)
                put("serviceID", metaData.serviceID.ifEmpty { null })
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    // ── Play Mode ───────────────────────────────────────────────────────

    /**
     * Get the current play mode.
     *
     * @return The current [PlayMode] (normal, repeatAll, repeatOne, shuffle).
     */
    fun getPlayMode(): PlayMode {
        return try {
            val rawJson = transport.getDataRaw(KefApiPaths.PLAY_MODE)
            val array = json.parseToJsonElement(rawJson).jsonArray
            val value = array[0].jsonObject["playerPlayMode"]?.jsonPrimitive?.content ?: "normal"
            PlayMode.fromApiValue(value)
        } catch (_: Exception) {
            PlayMode.NORMAL
        }
    }

    /**
     * Set the play mode.
     *
     * @param mode The [PlayMode] to set.
     * @return true if the command was accepted.
     */
    fun setPlayMode(mode: PlayMode): Boolean {
        return try {
            val value = """{"type":"playerPlayMode","playerPlayMode":"${mode.apiValue}"}"""
            transport.setDataString(KefApiPaths.PLAY_MODE, value)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Enable shuffle mode.
     *
     * In shuffle mode, the `next` command picks a random track from the
     * current playlist queue.
     *
     * @return true if the command was accepted.
     */
    fun enableShuffle(): Boolean = setPlayMode(PlayMode.SHUFFLE)

    /**
     * Disable shuffle and return to normal play mode.
     *
     * @return true if the command was accepted.
     */
    fun disableShuffle(): Boolean = setPlayMode(PlayMode.NORMAL)

    // ── Playlist Queue ──────────────────────────────────────────────────

    /**
     * Get the current playlist queue.
     *
     * Returns a list of (title, path) pairs for all tracks in the queue.
     * The paths are read-only identifiers (e.g., "playlists:item/1") and
     * cannot be used with setData.
     *
     * @param maxItems Maximum number of items to retrieve (default 100).
     * @return List of pairs (title, path), or empty list if no queue.
     */
    fun getPlaylistQueue(maxItems: Int = 100): List<Pair<String, String>> {
        return try {
            val rawJson = transport.getRowsRaw(KefApiPaths.PLAYLIST_QUEUE, "title,path", 0, maxItems)
            val obj = json.parseToJsonElement(rawJson).jsonObject
            val rows = obj["rows"]?.jsonArray ?: return emptyList()
            rows.mapNotNull { row ->
                val arr = row.jsonArray
                if (arr.size >= 2) {
                    val title = arr[0].jsonPrimitive.contentOrNull ?: ""
                    val path = arr[1].jsonPrimitive.contentOrNull ?: ""
                    Pair(title, path)
                } else null
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Get the full playlist queue as raw JSON rows (with @all roles).
     *
     * This returns the complete track metadata needed for playback initiation,
     * including images, mediaData, context, etc.
     *
     * @param maxItems Maximum number of items to retrieve.
     * @return Raw JSON response string.
     */
    fun getPlaylistQueueRaw(maxItems: Int = Int.MAX_VALUE): String {
        return transport.getRowsRaw(KefApiPaths.PLAYLIST_QUEUE, "@all", 0, maxItems)
    }

    /**
     * Clear the current playlist queue.
     *
     * This is the first step before loading new tracks. The KEF Connect app
     * sends: `POST {"path":"playlists:pl/clear","role":"activate","value":{"plid":0}}`
     *
     * @return true if the queue was cleared successfully.
     */
    fun clearPlaylistQueue(): Boolean {
        return try {
            val response = transport.setDataPost("playlists:pl/clear", "activate", """{"plid":0}""")
            response.contains("true")
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Add tracks to the playlist queue from raw JSON track data.
     *
     * This replicates the KEF Connect app's `playlists:pl/addexternalitems` call.
     * Each item in the list should be a complete JSON string of the track's nsdkRoles
     * (the full row data from getRows with @all roles, serialized as a JSON string).
     *
     * @param trackJsonItems List of JSON strings, each representing a track's full metadata.
     * @param mode The add mode ("2" = replace and play, as used by the app).
     * @return true if tracks were added successfully.
     */
    fun addTracksToQueue(trackJsonItems: List<String>, mode: String = "2"): Boolean {
        return try {
            val itemsJson = trackJsonItems.joinToString(",") { item ->
                // Each item is wrapped as {"nsdkRoles": "<escaped json string>"}
                val escaped = item
                    .replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                """{"nsdkRoles":"$escaped"}"""
            }
            val value = """{"plid":0,"items":[$itemsJson],"mode":"$mode"}"""
            val response = transport.setDataPost("playlists:pl/addexternalitems", "activate", value)
            response.contains("true") || response.contains("itemsAdded")
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Initiate playback of a specific track from the playlist queue.
     *
     * This replicates the KEF Connect app's `player:player/control` POST call
     * with `type: "itemInContainer"`. It requires the full queue metadata
     * (mediaRoles) and the specific track metadata (trackRoles).
     *
     * @param trackRolesJson The full JSON of the track to play (from the queue row).
     * @param mediaRolesJson The full JSON of the queue container metadata.
     * @param trackIndex The 0-based index of the track in the queue.
     * @param startPaused Whether to start in paused state (default false).
     * @return true if playback was initiated.
     */
    fun playFromQueue(
        trackRolesJson: String,
        mediaRolesJson: String,
        trackIndex: Int = 0,
        startPaused: Boolean = false
    ): Boolean {
        return try {
            val value = """{"type":"itemInContainer","mediaRoles":$mediaRolesJson,"trackRoles":$trackRolesJson,"index":$trackIndex,"startPaused":$startPaused,"control":"play"}"""
            transport.setDataPost(KefApiPaths.PLAYER_CONTROL, "activate", value)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Play Deezer favourite tracks by replicating the KEF Connect app's full sequence:
     *
     * 1. Browse favourite tracks from Deezer library
     * 2. Clear the current playlist queue
     * 3. Add all favourite tracks to the queue
     * 4. Start playback of the first track (or a random one if shuffle is enabled)
     *
     * This is the proper way to initiate playback, matching exactly what the
     * KEF Connect app does when you tap a favourite track.
     *
     * @param airableBaseUrl The airable base URL (e.g., "https://8448239770.airable.io").
     *                       If null, it will be auto-detected from the current player data.
     * @param trackIndex The index of the track to start playing (default 0 = first).
     * @return true if playback was initiated successfully.
     */
    fun playDeezerFavourites(airableBaseUrl: String? = null, trackIndex: Int = 0): Boolean {
        return try {
            // Step 1: Get the airable base URL from current player data if not provided
            val baseUrl = airableBaseUrl ?: run {
                val rawData = transport.getDataRaw(KefApiPaths.PLAYER_DATA)
                val match = Regex("""https://(\d+)\.airable\.io""").find(rawData)
                match?.value ?: throw IllegalStateException("Cannot detect airable base URL. Provide it explicitly.")
            }

            // Step 2: Browse favourite tracks
            val favTracksPath = "airable:$baseUrl/deezer/library/tracks"
            val tracksRaw = transport.getRowsRaw(favTracksPath, "@all", 0, 1000)
            val tracksObj = json.parseToJsonElement(tracksRaw).jsonObject
            val rows = tracksObj["rows"]?.jsonArray
                ?: throw IllegalStateException("No favourite tracks found")

            if (rows.isEmpty()) throw IllegalStateException("Favourite tracks list is empty")

            // Step 3: Set play mode to normal first (app does this)
            setPlayMode(PlayMode.NORMAL)

            // Step 4: Clear the playlist queue
            clearPlaylistQueue()

            // Step 5: Add tracks to queue
            val trackItems = rows.map { row -> row.toString() }
            addTracksToQueue(trackItems)

            // Step 6: Get the queue metadata for playback
            Thread.sleep(500) // Brief pause for queue to populate
            val queueMetaRaw = transport.getDataRaw(KefApiPaths.PLAYLIST_QUEUE, "@all")
            val queueMeta = json.parseToJsonElement(queueMetaRaw).jsonArray[0].toString()

            // Step 7: Get the queue rows to find the track to play
            val queueRowsRaw = transport.getRowsRaw(KefApiPaths.PLAYLIST_QUEUE, "@all", 0, Int.MAX_VALUE)
            val queueRowsObj = json.parseToJsonElement(queueRowsRaw).jsonObject
            val queueRows = queueRowsObj["rows"]?.jsonArray
                ?: throw IllegalStateException("Queue is empty after adding tracks")

            val idx = trackIndex.coerceIn(0, queueRows.size - 1)
            val trackToPlay = queueRows[idx].toString()

            // Step 8: Initiate playback
            playFromQueue(trackToPlay, queueMeta, idx)

            true
        } catch (e: Exception) {
            println("Error playing Deezer favourites: ${e.message}")
            false
        }
    }
}
