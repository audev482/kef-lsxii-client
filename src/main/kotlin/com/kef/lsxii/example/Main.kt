package com.kef.lsxii.example

import com.kef.lsxii.client.KefSpeaker
import com.kef.lsxii.client.KefSpeakerDiscovery
import com.kef.lsxii.model.enums.StreamingServiceId

/**
 * Example demonstrating the KEF LSX II client library.
 *
 * If KEF_SPEAKER_HOST is set, connects to that IP directly.
 * Otherwise, automatically discovers KEF speakers on the local network.
 */
fun main() {
    println("╔══════════════════════════════════════════════════════════════╗")
    println("║           KEF LSX II Client Library Demo                    ║")
    println("╚══════════════════════════════════════════════════════════════╝")
    println()

    // ── Speaker Discovery / Connection ──────────────────────────────
    val speakerHost = System.getenv("KEF_SPEAKER_HOST")

    val speaker: KefSpeaker = if (speakerHost != null) {
        println("Using speaker at $speakerHost (from KEF_SPEAKER_HOST)")
        KefSpeaker(speakerHost)
    } else {
        println("═══ Network Discovery ═══")
        println("  Scanning local network for KEF speakers...")
        val startTime = System.currentTimeMillis()
        val discovered = KefSpeakerDiscovery.discover()
        val elapsed = System.currentTimeMillis() - startTime
        println("  Scan completed in ${elapsed}ms")
        println()

        if (discovered.isEmpty()) {
            println("  No KEF speakers found on the network!")
            println("  Set KEF_SPEAKER_HOST=<ip> to connect to a specific speaker.")
            return
        }

        println("  Found ${discovered.size} speaker(s):")
        discovered.forEachIndexed { index, d ->
            println("    ${index + 1}. ${d.deviceName ?: "Unknown"} (${d.modelName ?: "?"}) at ${d.host}")
            if (d.serialNumber != null) println("       Serial: ${d.serialNumber}")
            if (d.macAddress != null) println("       MAC:    ${d.macAddress}")
        }
        println()

        val chosen = discovered.first()
        println("  Connecting to: ${chosen.deviceName ?: chosen.host}")
        KefSpeaker(chosen.host, chosen.port)
    }

    speaker.use {
        // ── Connectivity Check ──────────────────────────────────────
        print("Connecting to ${speaker.host}... ")
        if (!speaker.isReachable()) {
            println("FAILED! Speaker not reachable.")
            return
        }
        println("OK!")
        println()

        // ── Device Info ─────────────────────────────────────────────
        println("═══ Device Info ═══")
        val info = speaker.deviceInfo.getAll()
        println("  Name:             ${info.deviceName}")
        println("  Model:            ${info.modelName}")
        println("  Serial:           ${info.serialNumber}")
        println("  Firmware:         ${info.firmwareVersion}")
        println("  Software:         ${info.softwareVersion}")
        println("  Build:            ${info.buildType}")
        println("  Hardware:         ${info.hardwareVersion}")
        println("  Timezone:         ${info.timezone}")
        println("  Cable Mode:       ${info.cableMode}")
        println("  Master Channel:   ${info.masterChannelMode}")
        println("  Region:           ${info.speakerContinent}")
        println("  Volume Limit:     ${info.volumeLimit}")
        println("  Group ID:         ${info.groupId}")
        println("  Group Name:       ${info.groupName}")
        println()

        // ── Power Status ────────────────────────────────────────────
        println("═══ Power ═══")
        val powerStatus = speaker.power.getStatus()
        println("  Status:           $powerStatus")
        println()

        // ── Volume ──────────────────────────────────────────────────
        println("═══ Volume ═══")
        val volume = speaker.volume.getVolume()
        println("  Current Volume:   $volume")
        println("  Volume Limit:     ${speaker.volume.isVolumeLimitEnabled()}")
        println()

        // ── Source ──────────────────────────────────────────────────
        println("═══ Source ═══")
        val source = speaker.source.getSource()
        println("  Current Source:   $source")
        println()

        // ── Player ──────────────────────────────────────────────────
        println("═══ Player ═══")
        try {
            val playerData = speaker.player.getPlayerData()
            println("  State:            ${playerData.state}")
            println("  Title:            ${playerData.trackRoles.title}")
            println("  Audio Type:       ${playerData.trackRoles.audioType}")
            println("  Service:          ${playerData.trackRoles.mediaData.metaData.serviceID}")
            val artist = playerData.trackRoles.mediaData.metaData.artist
            if (artist.isNotEmpty()) {
                println("  Artist:           $artist")
            }
            val album = playerData.trackRoles.mediaData.metaData.album
            if (album.isNotEmpty()) {
                println("  Album:            $album")
            }
            val icon = playerData.trackRoles.icon
            if (icon != null) {
                println("  Album Art:        $icon")
            }
            println("  Controls:")
            println("    Pause:          ${playerData.controls.pause}")
            println("    Previous:       ${playerData.controls.previous}")
            println("    Next:           ${playerData.controls.next}")
            println("  Play ID:")
            println("    Timestamp:      ${playerData.playId.timestamp}")
            println("    Member ID:      ${playerData.playId.systemMemberId}")
        } catch (e: Exception) {
            println("  (No player data available: ${e.message})")
        }
        println()

        // ── DSP Settings ────────────────────────────────────────────
        println("═══ DSP Settings ═══")
        val dsp = speaker.dsp.getAllSettings()
        val balanceCenterLabel = if (speaker.dsp.isV2Dsp()) "center=0" else "center=30"
        println("  Audio Polarity:   ${dsp.audioPolarity}")
        println("  Balance:          ${dsp.balance} ($balanceCenterLabel)")
        println("  Bass Extension:   ${dsp.bassExtension}")
        println("  Desk Mode:        ${dsp.deskMode}")
        println("  Wall Mode:        ${dsp.wallMode}")
        println("  High-Pass Mode:   ${dsp.highPassMode}")
        println("  Phase Correction: ${dsp.phaseCorrection}")
        println("  Sub Gain:         ${dsp.subwooferGain}")
        println("  Sub Polarity:     ${dsp.subwooferPolarity}")
        println("  Sub Preset:       ${dsp.subwooferPreset}")
        println()

        // ── Network Info ────────────────────────────────────────────
        println("═══ Network ═══")
        val net = speaker.network.getNetworkInfo()
        println("  Standby Timeout:  ${net.standbyTimeoutSeconds}s (${net.standbyTimeoutSeconds / 60}min)")
        println("  Speed Test:       ${net.speedTestServer}")
        println("  Speed Test URL:   ${net.speedTestUrl}")
        println("  WiFi Signal:      ${net.wifiSignalStrengthDbm} dBm")
        println()

        // ── Firmware ────────────────────────────────────────────────
        println("═══ Firmware ═══")
        println("  Version:          ${speaker.firmware.getFirmwareVersion()}")
        println("  SDK Version:      ${speaker.firmware.getSoftwareVersion()}")
        println("  Update Available: ${speaker.firmware.checkForUpdate()}")
        println()

        // ── Streaming Services ──────────────────────────────────────
        println("═══ Streaming Services ═══")
        val services = speaker.media.getAvailableServices()
        println("  Available services (${services.size}):")
        services.forEach { service ->
            println("    • ${service.title} (${service.id})")
        }
        println()

        // ── Deezer Browsing ─────────────────────────────────────────
        println("═══ Deezer ═══")
        try {
            val deezerMenu = speaker.media.browseService(StreamingServiceId.DEEZER)
            println("  Menu items (${deezerMenu.totalCount}):")
            deezerMenu.items.forEach { item ->
                val typeLabel = when {
                    item.isProgram -> "🔀 program"
                    item.isPlayable -> "▶ playable"
                    item.isBrowsable -> "📁 browsable"
                    else -> "?"
                }
                println("    • ${item.title} ($typeLabel)")
            }
            println()

            // Browse Deezer library
            println("═══ Deezer Library ═══")
            val library = speaker.media.browseDeezerLibrary()
            println("  Library sections (${library.totalCount}):")
            library.items.forEach { item ->
                println("    • ${item.title}")
            }
            println()

            // Browse favourite tracks
            println("═══ Deezer Favourite Tracks ═══")
            val favTracks = speaker.media.browseDeezerFavouriteTracks(0, 5)
            println("  Tracks (showing ${favTracks.items.size} of ${favTracks.totalCount}):")
            favTracks.items.forEach { track ->
                val qualities = track.resources.joinToString(", ") { it.toString() }
                println("    • ${track.title} — ${track.artist ?: "Unknown"} [${track.album ?: ""}]")
                if (qualities.isNotEmpty()) {
                    println("      Qualities: $qualities")
                }
            }
            println()

            // ── Play Deezer Flow ────────────────────────────────────
            println("═══ Playing Deezer Flow ═══")
            val result = speaker.media.playDeezerFlow()
            println("  Activated: ${result.success}")
            println("  Path:      ${result.path}")

            // Wait a moment for playback to start
            Thread.sleep(2000)

            // Check what's playing now
            try {
                val nowPlaying = speaker.player.getPlayerData()
                println("  Now Playing:")
                println("    Title:   ${nowPlaying.trackRoles.title}")
                println("    Artist:  ${nowPlaying.trackRoles.mediaData.metaData.artist}")
                println("    Album:   ${nowPlaying.trackRoles.mediaData.metaData.album}")
                println("    Service: ${nowPlaying.trackRoles.mediaData.metaData.serviceID}")
                println("    State:   ${nowPlaying.state}")
            } catch (e: Exception) {
                println("  (Could not read player data: ${e.message})")
            }
        } catch (e: Exception) {
            println("  Deezer not available or not logged in: ${e.message}")
        }
        println()

        println("═══ Done! ═══")
    }
}
