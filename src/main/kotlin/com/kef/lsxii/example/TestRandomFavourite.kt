package com.kef.lsxii.example

import com.kef.lsxii.client.KefSpeaker

/**
 * Test: Play a random track from ALL Deezer favourites (tracks + albums).
 *
 * This collects every track from:
 * - Deezer Favourite Tracks (individual favourited songs)
 * - Deezer Favourite Albums (every track from every favourited album)
 *
 * Then picks one at random, activates the appropriate container (favourite
 * tracks or the specific album), enables shuffle, and skips to randomize.
 *
 * The speaker must already be on WiFi source with an active Deezer session.
 */
fun main() {
    val speakerHost = System.getenv("KEF_SPEAKER_HOST")
    val speaker: KefSpeaker = if (speakerHost != null) {
        println("Connecting to KEF speaker at $speakerHost...")
        KefSpeaker(speakerHost)
    } else {
        println("Discovering KEF speaker on local network (set KEF_SPEAKER_HOST=<ip> to specify directly)...")
        KefSpeaker.discoverAndConnect() ?: run {
            println("ERROR: No KEF speakers found on the network. Set KEF_SPEAKER_HOST=<ip>.")
            return
        }
    }

    speaker.use {
        if (!speaker.isReachable()) {
            println("ERROR: Speaker not reachable at ${speaker.host}")
            return
        }
        println("Speaker is reachable!")

        // Check current state
        val status = speaker.power.getStatus()
        println("Power status: $status")
        val source = speaker.source.getSource()
        println("Current source: $source")
        val volume = speaker.volume.getVolume()
        println("Current volume: $volume")

        // Show what's currently playing
        try {
            val playerData = speaker.player.getPlayerData()
            println("\nCurrently: ${playerData.state}")
            println("  Title: ${playerData.trackRoles.title}")
            println("  Artist: ${playerData.trackRoles.mediaData.metaData.artist}")
        } catch (e: Exception) {
            println("\nNo track currently loaded: ${e.message}")
        }

        // Play a random track from ALL favourites (tracks + albums)
        println("\n=== Playing random from ALL Deezer favourites ===\n")
        val title = speaker.media.playRandomFromAllDeezerFavourites(speaker.player)

        if (title != null) {
            println("\n=== Result ===")
            println("Now playing: $title")

            // Get full details
            try {
                val newData = speaker.player.getPlayerData()
                println("  State: ${newData.state}")
                println("  Title: ${newData.trackRoles.title}")
                println("  Artist: ${newData.trackRoles.mediaData.metaData.artist}")
                println("  Album: ${newData.trackRoles.mediaData.metaData.album}")
                println("  Service: ${newData.trackRoles.mediaData.metaData.serviceID}")

                // Show codec info if available
                val codecInfo = speaker.player.getAudioCodecInformation()
                if (codecInfo.isNotEmpty()) {
                    println("  Codec: ${codecInfo["codec"]}")
                }
            } catch (_: Exception) { }

            // Show the current queue
            println("\nCurrent playlist queue:")
            val queue = speaker.player.getPlaylistQueue()
            queue.forEachIndexed { i, (qTitle, _) ->
                println("  ${i + 1}. $qTitle")
            }
        } else {
            println("\nERROR: Could not play random track.")
            println("Make sure the speaker is on WiFi with an active Deezer session.")
        }

        println("\nDone!")
    }
}
