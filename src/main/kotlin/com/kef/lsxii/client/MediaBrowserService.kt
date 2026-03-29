package com.kef.lsxii.client

import com.kef.lsxii.api.KefApiTransport
import com.kef.lsxii.model.enums.StreamingServiceId
import com.kef.lsxii.model.media.*
import kotlinx.serialization.json.*

/**
 * Service for browsing and playing streaming media content.
 *
 * The KEF LSX II uses "airable" as a middleware layer to access streaming services
 * like Deezer, TIDAL, Qobuz, Amazon Music, and internet radio. This service
 * provides a high-level API for:
 *
 * - **Discovering** available streaming services
 * - **Browsing** service catalogs (playlists, albums, artists, tracks, etc.)
 * - **Playing** content (tracks, playlists, programs like Deezer Flow)
 *
 * ## Architecture
 *
 * The airable tree is hierarchical:
 * ```
 * airable: (root)
 *   ├── Radio
 *   ├── Podcasts
 *   ├── TIDAL
 *   ├── Deezer
 *   │   ├── Flow          (program — activatable)
 *   │   ├── Charts         (container — browsable)
 *   │   ├── My library     (container — browsable)
 *   │   │   ├── Favourite Tracks  (container with playable tracks)
 *   │   │   ├── Favourite Playlists
 *   │   │   └── ...
 *   │   └── Search
 *   ├── Qobuz
 *   └── ...
 * ```
 *
 * ## Playback Mechanism
 *
 * To play content, use [play] with an [AirableItem]'s path. This sends a
 * `setData` request with `role: "activate"` and `value: null` to the speaker,
 * which triggers the speaker to start streaming from the airable service.
 *
 * ## Usage
 *
 * ```kotlin
 * val speaker = KefSpeaker("192.168.68.50")
 *
 * // List available services
 * val services = speaker.media.getAvailableServices()
 *
 * // Browse Deezer
 * val deezer = speaker.media.browseService(StreamingServiceId.DEEZER)
 *
 * // Play Deezer Flow
 * val flow = deezer.items.first { it.title == "Flow" }
 * speaker.media.play(flow)
 *
 * // Browse deeper
 * val library = deezer.items.first { it.title == "My library" }
 * val libraryItems = speaker.media.browse(library)
 * ```
 */
class MediaBrowserService internal constructor(private val transport: KefApiTransport) {

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        /** The root path for the airable browsing tree. */
        const val AIRABLE_ROOT = "airable:"

        /** The roles requested when browsing the airable tree. */
        private const val BROWSE_ROLES = "title,id,path,containerType,icon,mediaData"
    }

    // ── Service Discovery ───────────────────────────────────────────────

    /**
     * Get all available streaming services on the speaker.
     *
     * Returns the top-level airable items which represent the available
     * streaming services (Deezer, TIDAL, Qobuz, Radio, Podcasts, etc.).
     *
     * @return A list of [AirableItem] representing available services.
     */
    fun getAvailableServices(): List<AirableItem> {
        val result = browseRaw(AIRABLE_ROOT)
        return result.items
    }

    /**
     * Get the airable item for a specific streaming service.
     *
     * @param service The [StreamingServiceId] to look up.
     * @return The [AirableItem] for the service, or null if not available.
     */
    fun getService(service: StreamingServiceId): AirableItem? {
        return getAvailableServices().find { item ->
            item.serviceId == service.serviceId ||
            item.id.contains(service.serviceId, ignoreCase = true)
        }
    }

    /**
     * Browse the top-level menu of a streaming service.
     *
     * @param service The [StreamingServiceId] to browse.
     * @return An [AirableBrowseResult] with the service's top-level items.
     * @throws IllegalStateException if the service is not available.
     */
    fun browseService(service: StreamingServiceId): AirableBrowseResult {
        val serviceItem = getService(service)
            ?: throw IllegalStateException("Service ${service.displayName} is not available on this speaker")
        return browseRaw(serviceItem.path)
    }

    // ── Browsing ────────────────────────────────────────────────────────

    /**
     * Browse the children of an airable item.
     *
     * Use this to navigate deeper into the streaming service tree.
     * For example, browse a service to see its categories, then browse
     * a category to see playlists, then browse a playlist to see tracks.
     *
     * @param item The [AirableItem] to browse into.
     * @param from Start index for pagination (default 0).
     * @param to End index for pagination (default 100).
     * @return An [AirableBrowseResult] with the item's children.
     */
    fun browse(item: AirableItem, from: Int = 0, to: Int = 100): AirableBrowseResult {
        return browseRaw(item.path, from, to)
    }

    /**
     * Browse an airable path directly.
     *
     * @param path The airable path to browse (e.g., "airable:https://xxx.airable.io/deezer").
     * @param from Start index for pagination (default 0).
     * @param to End index for pagination (default 100).
     * @return An [AirableBrowseResult] with the children at this path.
     */
    fun browsePath(path: String, from: Int = 0, to: Int = 100): AirableBrowseResult {
        return browseRaw(path, from, to)
    }

    // ── Playback ────────────────────────────────────────────────────────

    /**
     * Play an airable item on the speaker.
     *
     * This works for:
     * - **Tracks**: Starts playing the specific track
     * - **Programs**: Starts the program (e.g., Deezer Flow)
     * - **Playlists/Albums**: Starts playing from the beginning
     *
     * The speaker will automatically switch to WiFi source if needed.
     *
     * @param item The [AirableItem] to play.
     * @return An [AirableActivateResult] indicating success.
     */
    fun play(item: AirableItem): AirableActivateResult {
        return activateRaw(item.path)
    }

    /**
     * Play content at a specific airable path.
     *
     * @param path The airable path to activate (e.g., "airable:https://xxx.airable.io/id/deezer/program/flow").
     * @return An [AirableActivateResult] indicating success.
     */
    fun playPath(path: String): AirableActivateResult {
        return activateRaw(path)
    }

    // ── Deezer Convenience Methods ──────────────────────────────────────

    /**
     * Start playing Deezer Flow.
     *
     * Deezer Flow is a personalized continuous music stream based on
     * the user's listening history and preferences.
     *
     * @return An [AirableActivateResult] indicating success.
     * @throws IllegalStateException if Deezer is not available.
     */
    fun playDeezerFlow(): AirableActivateResult {
        val deezerMenu = browseService(StreamingServiceId.DEEZER)
        val flowItem = deezerMenu.items.find { it.title.equals("Flow", ignoreCase = true) }
            ?: throw IllegalStateException("Deezer Flow not found in Deezer menu")
        return play(flowItem)
    }

    /**
     * Browse Deezer favourite tracks.
     *
     * **Important:** This uses the `deezer/library/tracks` path which is more
     * reliable than the `id/deezer/favourites/tracks` path. The latter can
     * return 500 errors intermittently, while the library path works consistently.
     *
     * @param from Start index for pagination (default 0).
     * @param to End index for pagination (default 100).
     * @return An [AirableBrowseResult] with the user's favourite tracks.
     * @throws IllegalStateException if Deezer is not available.
     */
    fun browseDeezerFavouriteTracks(from: Int = 0, to: Int = 100): AirableBrowseResult {
        val library = browseDeezerLibrary()
        val tracks = library.items.find {
            it.title.contains("Favourite Tracks", ignoreCase = true) ||
            it.title.contains("Tracks", ignoreCase = true)
        } ?: throw IllegalStateException("Favourite Tracks not found in Deezer library")
        return browse(tracks, from, to)
    }

    /**
     * Browse Deezer favourite playlists.
     *
     * @param from Start index for pagination (default 0).
     * @param to End index for pagination (default 100).
     * @return An [AirableBrowseResult] with the user's favourite playlists.
     * @throws IllegalStateException if Deezer is not available.
     */
    fun browseDeezerFavouritePlaylists(from: Int = 0, to: Int = 100): AirableBrowseResult {
        val library = browseDeezerLibrary()
        val playlists = library.items.find {
            it.title.contains("Favourite Playlists", ignoreCase = true) ||
            it.title.contains("Playlists", ignoreCase = true)
        } ?: throw IllegalStateException("Favourite Playlists not found in Deezer library")
        return browse(playlists, from, to)
    }

    /**
     * Browse Deezer favourite albums.
     *
     * @param from Start index for pagination (default 0).
     * @param to End index for pagination (default 100).
     * @return An [AirableBrowseResult] with the user's favourite albums.
     * @throws IllegalStateException if Deezer is not available.
     */
    fun browseDeezerFavouriteAlbums(from: Int = 0, to: Int = 100): AirableBrowseResult {
        val library = browseDeezerLibrary()
        val albums = library.items.find {
            it.title.contains("Favourite Albums", ignoreCase = true) ||
            it.title.contains("Albums", ignoreCase = true)
        } ?: throw IllegalStateException("Favourite Albums not found in Deezer library")
        return browse(albums, from, to)
    }

    /**
     * Browse Deezer favourite artists.
     *
     * @param from Start index for pagination (default 0).
     * @param to End index for pagination (default 100).
     * @return An [AirableBrowseResult] with the user's favourite artists.
     * @throws IllegalStateException if Deezer is not available.
     */
    fun browseDeezerFavouriteArtists(from: Int = 0, to: Int = 100): AirableBrowseResult {
        val library = browseDeezerLibrary()
        val artists = library.items.find {
            it.title.contains("Favourite Artists", ignoreCase = true) ||
            it.title.contains("Artists", ignoreCase = true)
        } ?: throw IllegalStateException("Favourite Artists not found in Deezer library")
        return browse(artists, from, to)
    }

    /**
     * Browse the Deezer "My library" section.
     *
     * **Important:** This navigates through the Deezer root menu to find
     * "My library" (which maps to `deezer/library`). This path is more
     * reliable than the `id/deezer/favourites` path for accessing user content.
     *
     * @return An [AirableBrowseResult] with the library categories
     *         (Favourite Tracks, Favourite Playlists, Favourite Albums,
     *          Favourite Artists, My Mixes, My MP3s, History, Following, Followers).
     * @throws IllegalStateException if Deezer is not available.
     */
    fun browseDeezerLibrary(): AirableBrowseResult {
        val deezerMenu = browseService(StreamingServiceId.DEEZER)
        val library = deezerMenu.items.find { it.title.equals("My library", ignoreCase = true) }
            ?: throw IllegalStateException("My library not found in Deezer menu")
        return browse(library)
    }

    /**
     * Start playing Deezer favourite tracks.
     *
     * This activates the Deezer favourite tracks container, which starts
     * playing from the first track in the user's favourites list. Once
     * playing, you can use [PlayerService] to control playback (next,
     * previous, pause, etc.).
     *
     * **Note:** This requires an active Deezer session on the speaker.
     * If the speaker was recently powered on, you may need to activate
     * Deezer Flow first to establish the session, or start playback from
     * the KEF Connect app.
     *
     * @return An [AirableActivateResult] indicating success.
     * @throws IllegalStateException if Deezer is not available.
     */
    fun playDeezerFavouriteTracks(): AirableActivateResult {
        val library = browseDeezerLibrary()
        val tracks = library.items.find {
            it.title.contains("Favourite Tracks", ignoreCase = true) ||
            it.title.contains("Tracks", ignoreCase = true)
        } ?: throw IllegalStateException("Favourite Tracks not found in Deezer library")
        return play(tracks)
    }

    /**
     * Resolve a Deezer track's metadata via the prePlayPath mechanism.
     *
     * This calls the airable prePlayPath endpoint with backslash-escaped
     * query parameters to resolve a track's full metadata, including:
     * - Stream URLs (FLAC, MP3, etc.)
     * - Album art
     * - Context actions (add to playlist, remove from favourites)
     *
     * The track ID can be extracted from an [AirableItem]'s path. For example,
     * if the path is `airable:https://xxx.airable.io/id/deezer/track/1630599342`,
     * the track ID is `1630599342`.
     *
     * **Note:** This resolves metadata but does not start playback by itself.
     * To play a track, use [play] with the track's [AirableItem], or use
     * [playDeezerFavouriteTracks] to start the favourites queue.
     *
     * @param trackId The Deezer track ID (numeric string).
     * @return The raw JSON response with resolved track metadata.
     */
    fun prePlayDeezerTrack(trackId: String): String {
        return transport.prePlayTrack("deezer", "track", trackId)
    }

    /**
     * Extract the Deezer track ID from an [AirableItem]'s path.
     *
     * @param item The [AirableItem] whose path contains a Deezer track ID.
     * @return The track ID string, or null if the path doesn't contain a track ID.
     */
    fun extractDeezerTrackId(item: AirableItem): String? {
        val regex = Regex("""/track/(\d+)""")
        return regex.find(item.path)?.groupValues?.get(1)
    }

    /**
     * Skip to a random track from the current playlist queue.
     *
     * This works by enabling shuffle mode and then sending a `next` command,
     * which causes the speaker to pick a random track from the queue. The
     * previous play mode is optionally restored after skipping.
     *
     * **Prerequisite:** The speaker must already be playing from a queue
     * (e.g., Deezer Favourite Tracks started via the KEF Connect app).
     * The KEF REST API cannot initiate new playback — only control existing
     * playback.
     *
     * @param playerService The [PlayerService] used to control playback.
     * @param restorePlayMode If true, restores the previous play mode after
     *        skipping. If false, leaves shuffle mode enabled (default: false).
     * @return The track title after skipping, or null if not playing.
     */
    fun skipToRandomTrack(playerService: PlayerService, restorePlayMode: Boolean = false): String? {
        if (!playerService.isPlaying() && !playerService.isPaused()) return null

        // Save current play mode if we need to restore it
        val previousMode = if (restorePlayMode) playerService.getPlayMode() else null

        // Enable shuffle so next picks a random track
        playerService.enableShuffle()
        Thread.sleep(300)

        // Skip to a random track
        playerService.next()

        // Wait for the track to load
        Thread.sleep(2000)

        // Restore previous play mode if requested
        if (previousMode != null) {
            playerService.setPlayMode(previousMode)
        }

        return playerService.getCurrentTitle()
    }

    /**
     * Get a random favourite track from Deezer (metadata only).
     *
     * This browses the user's Deezer favourite tracks and returns a random
     * one. Note: this does NOT start playback — the KEF REST API cannot
     * initiate playback from a specific track. Use the KEF Connect app to
     * start playing favourites, then use [skipToRandomTrack] to navigate.
     *
     * @return A random [AirableItem] from the user's Deezer favourites, or null if empty.
     */
    fun getRandomDeezerFavouriteTrack(): AirableItem? {
        val tracks = browseDeezerFavouriteTracks(0, 200)
        if (tracks.items.isEmpty()) return null
        return tracks.items.random()
    }

    /**
     * Collect ALL tracks from Deezer favourites: both favourite tracks AND
     * every track from every favourite album.
     *
     * This browses:
     * 1. `deezer/library/tracks` — individual favourite tracks
     * 2. `deezer/library/albums` — favourite albums, then each album's tracks
     *
     * Tracks are deduplicated by path (so a track that appears both as a
     * favourite track and in a favourite album is only included once).
     *
     * @param maxTracksPerAlbum Maximum tracks to fetch per album (default 100).
     * @param maxAlbums Maximum favourite albums to process (default 100).
     * @param maxFavTracks Maximum favourite tracks to fetch (default 500).
     * @return A list of [AirableItem] representing all unique tracks, or empty list on error.
     */
    fun collectAllDeezerFavouriteTracks(
        maxTracksPerAlbum: Int = 100,
        maxAlbums: Int = 100,
        maxFavTracks: Int = 500
    ): List<AirableItem> {
        val allTracks = mutableMapOf<String, AirableItem>() // path -> item, for dedup

        // Step 1: Get favourite tracks
        try {
            val favTracks = browseDeezerFavouriteTracks(0, maxFavTracks)
            for (track in favTracks.items) {
                allTracks[track.path] = track
            }
            println("  Favourite tracks: ${favTracks.items.size}")
        } catch (e: Exception) {
            println("  Warning: Could not browse favourite tracks: ${e.message}")
        }

        // Step 2: Get favourite albums and their tracks
        try {
            val favAlbums = browseDeezerFavouriteAlbums(0, maxAlbums)
            println("  Favourite albums: ${favAlbums.items.size}")

            for (album in favAlbums.items) {
                try {
                    val albumTracks = browse(album, 0, maxTracksPerAlbum)
                    for (track in albumTracks.items) {
                        allTracks.putIfAbsent(track.path, track)
                    }
                    println("    ${album.title}: ${albumTracks.items.size} tracks")
                } catch (e: Exception) {
                    println("    Warning: Could not browse album '${album.title}': ${e.message}")
                }
            }
        } catch (e: Exception) {
            println("  Warning: Could not browse favourite albums: ${e.message}")
        }

        println("  Total unique tracks: ${allTracks.size}")
        return allTracks.values.toList()
    }

    /**
     * Play a random track from ALL Deezer favourites (tracks + albums).
     *
     * This is the main "play random favourite" method. It:
     * 1. Fetches full track metadata (@all roles) from favourite tracks AND all favourite albums
     * 2. Clears the playlist queue
     * 3. Loads ALL tracks into the playlist queue
     * 4. Picks a random index and starts playback from that track
     *
     * This properly replaces the queue with all favourite content, ensuring
     * the random track actually plays (unlike the activate+shuffle approach
     * which doesn't replace the queue).
     *
     * @param playerService The [PlayerService] used to control playback.
     * @param maxWaitForPlaybackMs Maximum time to wait for playback to start (default 15s).
     * @return The title of the track that started playing, or null on failure.
     */
    fun playRandomFromAllDeezerFavourites(
        playerService: PlayerService,
        maxWaitForPlaybackMs: Long = 15000
    ): String? {
        try {
            // Step 1: Ensure Deezer session is active
            // The airable middleware needs an authenticated Deezer session to stream.
            // From a cold start, this requires activating Flow (or any Deezer content)
            // and waiting for the speaker to re-authenticate with Deezer's OAuth and
            // start buffering. This can take 10-30 seconds on first activation.
            val currentState = try { playerService.getPlaybackState() } catch (_: Exception) { null }
            val needsSession = currentState == null || currentState == com.kef.lsxii.model.enums.PlaybackState.STOPPED
            if (needsSession) {
                println("Speaker is stopped, establishing Deezer session via Flow...")
                println("(This may take 15-30 seconds on first activation)")
                // Try activating Flow, retry once if needed
                for (attempt in 1..2) {
                    try {
                        playDeezerFlow()
                    } catch (_: Exception) { }
                    val startTime = System.currentTimeMillis()
                    while (System.currentTimeMillis() - startTime < maxWaitForPlaybackMs) {
                        Thread.sleep(1500)
                        try {
                            if (playerService.isPlaying()) {
                                println("Deezer session established!")
                                break
                            }
                        } catch (_: Exception) { }
                    }
                    if (try { playerService.isPlaying() } catch (_: Exception) { false }) break
                    if (attempt == 1) println("Retrying Flow activation...")
                }
                Thread.sleep(1000)
            }

            // Step 2: Detect the airable base URL from the Deezer service path
            val deezerService = getService(StreamingServiceId.DEEZER)
                ?: throw IllegalStateException("Deezer is not available on this speaker")
            val baseUrlMatch = Regex("""https://(\d+)\.airable\.io""").find(deezerService.path)
            val baseUrl = baseUrlMatch?.value
                ?: throw IllegalStateException("Cannot detect airable base URL from Deezer path: ${deezerService.path}")
            println("Airable base URL: $baseUrl")

            // Step 3: Collect full @all metadata rows from favourite tracks + all albums
            println("Collecting all track metadata...")
            val allTrackRows = mutableListOf<String>()
            val allTrackTitles = mutableListOf<String>()

            // Favourite tracks
            try {
                val favTracksPath = "airable:$baseUrl/deezer/library/tracks"
                val favRaw = transport.getRowsRaw(favTracksPath, "@all", 0, 500)
                val favObj = json.parseToJsonElement(favRaw).jsonObject
                val favRows = favObj["rows"]?.jsonArray ?: JsonArray(emptyList())
                for (row in favRows) {
                    allTrackRows.add(row.toString())
                    // Extract title from the row (first element is usually the title or the row is a complex object)
                    val title = extractTitleFromRow(row)
                    allTrackTitles.add(title ?: "Unknown")
                }
                println("  Favourite tracks: ${favRows.size}")
            } catch (e: Exception) {
                println("  Warning: Could not fetch favourite tracks: ${e.message}")
            }

            // Favourite albums - fetch each album's tracks with @all roles
            try {
                val library = browseDeezerLibrary()
                val albumsItem = library.items.find {
                    it.title.contains("Favourite Albums", ignoreCase = true) ||
                    it.title.contains("Albums", ignoreCase = true)
                }
                if (albumsItem != null) {
                    val albums = browse(albumsItem, 0, 100)
                    println("  Favourite albums: ${albums.items.size}")

                    for (album in albums.items) {
                        try {
                            val albumRaw = transport.getRowsRaw(album.path, "@all", 0, 100)
                            val albumObj = json.parseToJsonElement(albumRaw).jsonObject
                            val albumRows = albumObj["rows"]?.jsonArray ?: JsonArray(emptyList())
                            for (row in albumRows) {
                                allTrackRows.add(row.toString())
                                val title = extractTitleFromRow(row)
                                allTrackTitles.add(title ?: "Unknown")
                            }
                            println("    ${album.title}: ${albumRows.size} tracks")
                        } catch (e: Exception) {
                            println("    Warning: Could not fetch album '${album.title}': ${e.message}")
                        }
                    }
                }
            } catch (e: Exception) {
                println("  Warning: Could not fetch favourite albums: ${e.message}")
            }

            println("  Total tracks: ${allTrackRows.size}")
            if (allTrackRows.isEmpty()) {
                println("No tracks found")
                return null
            }

            // Step 4: Pick a random index
            val randomIndex = (0 until allTrackRows.size).random()
            println("Selected track #${randomIndex + 1}: ${allTrackTitles[randomIndex]}")

            // Step 5: Clear the playlist queue
            println("Clearing playlist queue...")
            playerService.clearPlaylistQueue()
            Thread.sleep(500)

            // Step 6: Add all tracks to the queue
            println("Loading ${allTrackRows.size} tracks into queue...")
            playerService.addTracksToQueue(allTrackRows)
            Thread.sleep(1000)

            // Step 7: Get queue metadata for playback initiation
            // getData for playlists:pq/getitems returns a JSON object (not array)
            val queueMetaRaw = transport.getDataRaw("playlists:pq/getitems", "@all")
            val queueMetaElement = json.parseToJsonElement(queueMetaRaw)
            val queueMeta = when (queueMetaElement) {
                is JsonArray -> if (queueMetaElement.isNotEmpty()) queueMetaElement[0].toString() else queueMetaElement.toString()
                else -> queueMetaElement.toString()
            }

            // Step 8: Get the queue rows to find the track to play
            val queueRowsRaw = transport.getRowsRaw("playlists:pq/getitems", "@all", 0, allTrackRows.size + 10)
            val queueRowsObj = json.parseToJsonElement(queueRowsRaw).jsonObject
            val queueRows = queueRowsObj["rows"]?.jsonArray
            if (queueRows == null || queueRows.isEmpty()) {
                println("Queue is empty after adding tracks, falling back to activate method...")
                // Fallback: just activate favourite tracks with shuffle
                playDeezerFavouriteTracks()
                Thread.sleep(3000)
                playerService.enableShuffle()
                Thread.sleep(300)
                playerService.next()
                Thread.sleep(2000)
                return playerService.getCurrentTitle()
            }

            val idx = randomIndex.coerceIn(0, queueRows.size - 1)
            val trackToPlay = queueRows[idx].toString()

            // Step 9: Enable shuffle and start playback from the random track
            playerService.enableShuffle()
            Thread.sleep(300)
            println("Starting playback from track #${idx + 1}...")
            playerService.playFromQueue(trackToPlay, queueMeta, idx)

            // Step 10: Wait for playback to start
            var title: String? = null
            for (attempt in 1..5) {
                Thread.sleep(1500)
                try {
                    val data = playerService.getPlayerData()
                    title = data.trackRoles.title.ifEmpty { null }
                    if (title != null && data.state == com.kef.lsxii.model.enums.PlaybackState.PLAYING) break
                } catch (_: Exception) { }
            }

            println("Now playing: $title")
            return title
        } catch (e: Exception) {
            println("Error playing random favourite: ${e.message}")
            return null
        }
    }

    /**
     * Extract the title from a raw @all row JSON element.
     * The @all row format varies, but title is typically the first string element
     * or can be found in the row's metadata.
     */
    private fun extractTitleFromRow(row: JsonElement): String? {
        return try {
            when (row) {
                is JsonArray -> {
                    // Find the first string that looks like a title
                    for (element in row) {
                        if (element is JsonPrimitive && element.isString) {
                            val content = element.content
                            // Skip paths, IDs, container types
                            if (!content.startsWith("airable:") &&
                                !content.startsWith("http") &&
                                content != "none" &&
                                content != "audio" &&
                                !content.contains("://")) {
                                return content
                            }
                        }
                    }
                    null
                }
                is JsonObject -> row["title"]?.jsonPrimitive?.contentOrNull
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    // ── Radio Convenience Methods ───────────────────────────────────────

    /**
     * Browse popular internet radio stations.
     *
     * @param from Start index for pagination (default 0).
     * @param to End index for pagination (default 50).
     * @return An [AirableBrowseResult] with popular radio stations.
     */
    fun browsePopularRadio(from: Int = 0, to: Int = 50): AirableBrowseResult {
        val radioMenu = browseService(StreamingServiceId.RADIO)
        val popular = radioMenu.items.find { it.title.contains("Popular", ignoreCase = true) }
        return if (popular != null) browse(popular, from, to) else radioMenu
    }

    // ── Internal Parsing ────────────────────────────────────────────────

    private fun browseRaw(path: String, from: Int = 0, to: Int = 100): AirableBrowseResult {
        val rawJson = transport.getRowsRaw(path, BROWSE_ROLES, from, to)
        return parseBrowseResult(rawJson)
    }

    private fun activateRaw(path: String): AirableActivateResult {
        val rawJson = transport.activatePath(path)
        return parseActivateResult(rawJson, path)
    }

    private fun parseBrowseResult(rawJson: String): AirableBrowseResult {
        val root = json.parseToJsonElement(rawJson).jsonObject

        // Parse parent info from "roles" object
        val rolesObj = root["roles"]?.jsonObject
        val parent = AirableParentInfo(
            title = rolesObj?.get("title")?.jsonPrimitive?.contentOrNull ?: "",
            id = rolesObj?.get("id")?.jsonPrimitive?.contentOrNull ?: "",
            path = rolesObj?.get("path")?.jsonPrimitive?.contentOrNull ?: "",
            serviceId = rolesObj?.get("mediaData")?.jsonObject
                ?.get("metaData")?.jsonObject
                ?.get("serviceID")?.jsonPrimitive?.contentOrNull
        )

        val totalCount = root["rowsCount"]?.jsonPrimitive?.int ?: 0
        val rowsArray = root["rows"]?.jsonArray ?: JsonArray(emptyList())

        // Each row is an array of role values in order: [title, id, path, containerType, icon, mediaData]
        val items = rowsArray.mapNotNull { row ->
            try {
                parseRowToItem(row.jsonArray)
            } catch (_: Exception) {
                null
            }
        }

        return AirableBrowseResult(parent, items, totalCount)
    }

    private fun parseRowToItem(row: JsonArray): AirableItem? {
        if (row.size < 4) return null

        val title = row.getOrNull(0)?.jsonPrimitiveOrNull?.contentOrNull ?: return null
        val id = row.getOrNull(1)?.jsonPrimitiveOrNull?.contentOrNull ?: ""
        val path = row.getOrNull(2)?.jsonPrimitiveOrNull?.contentOrNull ?: ""
        val containerType = row.getOrNull(3)?.jsonPrimitiveOrNull?.contentOrNull ?: "none"
        val icon = row.getOrNull(4)?.jsonPrimitiveOrNull?.contentOrNull
        val mediaData = row.getOrNull(5)

        // Parse mediaData for metadata
        var serviceId: String? = null
        var artist: String? = null
        var album: String? = null
        var contentPlayContextPath: String? = null
        var playLogicPath: String? = null
        var prePlayPath: String? = null
        var resources: List<AirableResource> = emptyList()

        if (mediaData != null && mediaData !is JsonNull) {
            val mediaObj = mediaData.jsonObject

            // Parse resources (for playable tracks)
            val resourcesArray = mediaObj["resources"]?.jsonArray
            if (resourcesArray != null) {
                resources = resourcesArray.mapNotNull { parseResource(it) }
            }

            // Parse metaData
            val metaData = mediaObj["metaData"]?.jsonObject
            if (metaData != null) {
                serviceId = metaData["serviceID"]?.jsonPrimitive?.contentOrNull
                artist = metaData["artist"]?.jsonPrimitive?.contentOrNull
                album = metaData["album"]?.jsonPrimitive?.contentOrNull
                contentPlayContextPath = metaData["contentPlayContextPath"]?.jsonPrimitive?.contentOrNull
                playLogicPath = metaData["playLogicPath"]?.jsonPrimitive?.contentOrNull
                prePlayPath = metaData["prePlayPath"]?.jsonPrimitive?.contentOrNull
            }
        }

        return AirableItem(
            title = title,
            id = id,
            path = path,
            containerType = containerType,
            icon = icon,
            serviceId = serviceId,
            artist = artist,
            album = album,
            contentPlayContextPath = contentPlayContextPath,
            playLogicPath = playLogicPath,
            prePlayPath = prePlayPath,
            resources = resources
        )
    }

    private fun parseResource(element: JsonElement): AirableResource? {
        if (element !is JsonObject) return null
        return try {
            AirableResource(
                uid = element["uid"]?.jsonPrimitive?.contentOrNull ?: "",
                title = element["title"]?.jsonPrimitive?.contentOrNull ?: "",
                mimeType = element["mimeType"]?.jsonPrimitive?.contentOrNull ?: "",
                codec = element["codec"]?.jsonPrimitive?.contentOrNull ?: "",
                bitRate = element["bitRate"]?.jsonPrimitive?.int ?: 0,
                sampleFrequency = element["sampleFrequency"]?.jsonPrimitive?.intOrNull,
                bitsPerSample = element["bitsPerSample"]?.jsonPrimitive?.intOrNull,
                nrAudioChannels = element["nrAudioChannels"]?.jsonPrimitive?.intOrNull,
                uri = element["uri"]?.jsonPrimitive?.contentOrNull ?: ""
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseActivateResult(rawJson: String, requestedPath: String): AirableActivateResult {
        return try {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val resultPath = root["result"]?.jsonObject?.get("path")?.jsonPrimitive?.contentOrNull
            AirableActivateResult(
                success = resultPath != null,
                path = resultPath ?: requestedPath
            )
        } catch (_: Exception) {
            // If we can't parse the response, assume success if no exception was thrown
            AirableActivateResult(success = true, path = requestedPath)
        }
    }

    // ── Extension helpers ───────────────────────────────────────────────

    private val JsonElement.jsonPrimitiveOrNull: JsonPrimitive?
        get() = try {
            if (this is JsonNull) null else this.jsonPrimitive
        } catch (_: Exception) {
            null
        }
}
