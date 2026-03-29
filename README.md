# KEF LSX II Kotlin Client Library

A comprehensive Kotlin/JVM client library for controlling KEF LSX II wireless speakers via their local REST API.

## Features

- **Speaker Discovery** — Automatically find KEF speakers on the local network (works in standby and powered on)
- **Power Management** — Power on, standby, power cycle
- **Volume Control** — Get/set volume, mute/unmute, step up/down
- **Source Selection** — Switch between WiFi, Bluetooth, TV, Optical, Coaxial, Analog, USB
- **Playback State** — Get current track info, playback state, playlist queue
- **Playback Control** — ⚠️ Play/pause/next/prev/stop via `player:player/control` is **non-functional** on firmware ≤ 2.6.120 (see Known Limitations)
- **DSP Settings** — Bass, treble, wall mode, desk mode, bass extension, subwoofer settings, audio polarity
- **Streaming Media** — Browse and play content from Deezer, TIDAL, Qobuz, internet radio, podcasts
- **Device Info** — Model name, serial number, firmware version, MAC address
- **Network Info** — IP address, SSID, connection status
- **Host Settings** — Standby mode, wake-up source, LED control, volume limits, startup tone
- **Firmware** — Check for updates, get firmware version

## Speaker Discovery

The library can automatically discover KEF speakers on your local network — no IP address needed. Discovery works both when speakers are **powered on** and in **standby mode**.

```kotlin
// Auto-discover and connect to the first KEF speaker found
val speaker = KefSpeaker.discoverAndConnect()
    ?: error("No KEF speakers found on the network")

// Or discover all speakers and choose one
val speakers = KefSpeakerDiscovery.discover()
speakers.forEach { println("Found: ${it.deviceName} (${it.modelName}) at ${it.host}") }

// Scan a specific subnet
val speakers = KefSpeakerDiscovery.scanSubnetRange("192.168.1")
```

### How Discovery Works

Discovery uses a two-phase approach:
1. **Port scan** — Concurrently scans all hosts on detected local subnets for an open HTTP port (port 80)
2. **API probe** — Probes each open host with the KEF REST API to identify speakers and retrieve metadata (name, model, serial, MAC address)

This approach is fast (~2 seconds for a /24 subnet) and reliable — it works regardless of whether SSDP or mDNS is available on the network. SSDP multicast is also attempted as a supplementary method.

## Quick Start

```kotlin
// Connect by IP address
val speaker = KefSpeaker("192.168.68.50")

// Or auto-discover (no IP needed!)
val speaker = KefSpeaker.discoverAndConnect()
    ?: error("No KEF speakers found")

// Power & source
speaker.power.powerOn()
speaker.source.setSource(PhysicalSource.WIFI)

// Volume
speaker.volume.setVolume(30)
speaker.volume.mute()

// Playback control (when streaming is active)
speaker.player.play()
speaker.player.pause()
speaker.player.next()
speaker.player.previous()

// Get current track info
val playerData = speaker.player.getPlayerData()
println("Now playing: ${playerData.title} by ${playerData.artist}")

// Browse Deezer
val services = speaker.media.getAvailableServices()
val deezerMenu = speaker.media.browseService(StreamingServiceId.DEEZER)
val favourites = speaker.media.browseDeezerFavouriteTracks()
favourites.items.forEach { println("  ${it.title} by ${it.artist}") }

// Play Deezer Flow
speaker.media.playDeezerFlow()

// Play Deezer favourite tracks
speaker.media.playDeezerFavouriteTracks()

// DSP settings
speaker.dsp.setBass(-2)
speaker.dsp.setTreble(1)
speaker.dsp.setBassExtension(BassExtension.LESS)

// Host settings
speaker.hostSettings.setStandbyMode(StandbyMode.STANDBY_60_MINS)
speaker.hostSettings.setWakeUpSource(WakeUpSource.WIFI)

// Device info
val info = speaker.deviceInfo.getDeviceInfo()
println("Model: ${info.modelName}, Serial: ${info.serialNumber}")

speaker.close()
```

## Architecture

```
KefSpeakerDiscovery (network scanner)
├── detectLocalSubnets()   → auto-detect network interfaces
├── portScan()             → concurrent TCP port 80 scan
├── probeKefApi()          → verify KEF REST API + get metadata
└── ssdpDiscover()         → supplementary SSDP multicast

KefSpeaker (main facade)
├── companion object
│   ├── discover()         → find all speakers (via KefSpeakerDiscovery)
│   └── discoverAndConnect() → find + connect to first speaker
├── power          → PowerService
├── volume         → VolumeService
├── source         → SourceService
├── player         → PlayerService
├── dsp            → DspService
├── media          → MediaBrowserService
├── deviceInfo     → DeviceInfoService
├── network        → NetworkService
├── firmware       → FirmwareService
└── hostSettings   → HostSettingsService
```

### API Transport Layer

The library communicates with the speaker via three HTTP endpoints:
- `GET /api/getData` — Read settings/player values
- `POST /api/setData` — Write settings, send commands
- `GET /api/getRows` — Browse hierarchical trees (settings, streaming content)

### Streaming Media (Airable)

The speaker uses **airable** as middleware for streaming services. Content is organized in a hierarchical tree:

```
airable: (root)
├── Radio
├── Podcasts
├── TIDAL
├── Deezer
│   ├── Flow              (program — activatable)
│   ├── Charts            (container — browsable)
│   ├── My library        (container)
│   │   ├── Favourite Tracks    ← use deezer/library/tracks path
│   │   ├── Favourite Playlists
│   │   ├── Favourite Albums
│   │   └── Favourite Artists
│   └── Search
├── Qobuz
└── Amazon Music
```

**Key discovery:** The `deezer/library/tracks` path is more reliable than `id/deezer/favourites/tracks` for accessing user content. The latter returns intermittent 500 errors.

### PrePlayPath Mechanism

Track metadata can be resolved via the `prePlayPath` endpoint, which uses **backslash-escaped query parameters**:

```
airable:preplay\?serviceType\=deezer&dataType\=track&objectId\=1630599342
```

This returns full track metadata including stream URLs (FLAC, MP3), album art, and context actions.

## Building

```bash
cd kef-lsxii-client
./gradlew build
```

## Dependencies

- **Kotlin** 1.9+
- **OkHttp** 4.12 — HTTP client
- **kotlinx-serialization-json** 1.6 — JSON parsing

## API Reference

### KefSpeakerDiscovery
| Method | Description |
|--------|-------------|
| `discover()` | Find all KEF speakers on the local network |
| `discoverOne()` | Find the first KEF speaker on the network |
| `discoverAndConnect()` | Discover and return a connected `KefSpeaker` |
| `scanSubnet(prefix, prefixLength)` | Scan a specific subnet for speakers |
| `scanSubnetRange(prefix, start, end)` | Scan a specific IP range for speakers |

### KefSpeaker (static)
| Method | Description |
|--------|-------------|
| `KefSpeaker.discover()` | Convenience: find all speakers (delegates to `KefSpeakerDiscovery`) |
| `KefSpeaker.discoverAndConnect()` | Convenience: discover and connect to first speaker |

### PowerService
| Method | Description |
|--------|-------------|
| `powerOn()` | Power on the speaker |
| `standby()` | Put speaker in standby |
| `getStatus()` | Get current power status |
| `powerCycle()` | Standby then power on |

### VolumeService
| Method | Description |
|--------|-------------|
| `getVolume()` | Get current volume (0-100) |
| `setVolume(level)` | Set volume level |
| `mute()` / `unmute()` | Mute/unmute |
| `isMuted()` | Check mute state |
| `stepUp()` / `stepDown()` | Adjust by volume step |

### SourceService
| Method | Description |
|--------|-------------|
| `getSource()` | Get current input source |
| `setSource(source)` | Switch input source |

### PlayerService
| Method | Description |
|--------|-------------|
| `play()` / `pause()` / `stop()` | Playback control |
| `next()` / `previous()` | Track navigation |
| `togglePlayPause()` | Toggle play/pause |
| `getPlayerData()` | Get current track info |
| `getPlaybackState()` | Get playback state |

### DspService
| Method | Description |
|--------|-------------|
| `getBass()` / `setBass(db)` | Bass adjustment (-10 to +10 dB) |
| `getTreble()` / `setTreble(db)` | Treble adjustment (-10 to +10 dB) |
| `getBassExtension()` / `setBassExtension(mode)` | Bass extension mode |
| `getWallMode()` / `setWallMode(db)` | Wall EQ compensation |
| `getDeskMode()` / `setDeskMode(db)` | Desk EQ compensation |
| `getSubwooferGain()` / `setSubwooferGain(db)` | Subwoofer gain |
| `getSubwooferCrossover()` / `setSubwooferCrossover(hz)` | Crossover frequency |
| `getSubwooferPolarity()` / `setSubwooferPolarity(pol)` | Subwoofer polarity |

### MediaBrowserService
| Method | Description |
|--------|-------------|
| `getAvailableServices()` | List streaming services |
| `browseService(service)` | Browse a service's menu |
| `browse(item)` | Browse into a container |
| `play(item)` | Play an item |
| `playDeezerFlow()` | Start Deezer Flow |
| `playDeezerFavouriteTracks()` | Play favourite tracks queue |
| `browseDeezerFavouriteTracks()` | List favourite tracks |
| `browseDeezerLibrary()` | Browse Deezer library |
| `prePlayDeezerTrack(trackId)` | Resolve track metadata |

### HostSettingsService
| Method | Description |
|--------|-------------|
| `getStandbyMode()` / `setStandbyMode(mode)` | Auto-standby timer |
| `getWakeUpSource()` / `setWakeUpSource(source)` | Default source after wake |
| `getMaxVolume()` / `setMaxVolume(vol)` | Maximum volume limit |
| `getStartupTone()` / `setStartupTone(enabled)` | Startup sound |
| `getFrontLedDisabled()` / `setFrontLedDisabled(disabled)` | Front LED control |

## Known Limitations

1. **⚠️ Player control is non-functional (firmware ≤ 2.6.120)**: The `player:player/control` node exists, and the speaker even reports available controls (`pause=true`, `next=true`) in `player:player/data`, but all setData calls to it return HTTP 500 with `"Directory is empty. No playable items found."` and **kill the active playback session** (state transitions from `playing` to `stopped`). This means play/pause/next/previous/stop commands cannot be sent via the REST API. The `play()`, `pause()`, `next()`, `previous()`, and `stop()` methods in PlayerService are marked as `@Deprecated` and will always return `false`.

2. **What DOES work for playback**:
   - **Start playback**: Activate an airable: path via setData (e.g., Deezer Flow program). See `MediaBrowserService`.
   - **Read player state**: `player:player/data` via getData — fully functional (track title, artist, album art, playback state).
   - **Read playlist queue**: `playlists:pq/getitems` via getRows — read-only list of queued tracks.
   - **Volume control**: `player:volume` via setData — fully functional.
   - **Source switching**: `settings:/kef/play/physicalSource` via setData — fully functional.

3. **Streaming playback initiation**: Starting Deezer playback from a cold state (after standby) may require the KEF Connect app to establish the initial session. Once a session is active, the API can browse content and start programs (like Deezer Flow).

4. **Track-level playback**: The API can activate containers (playlists, favourite tracks) to start playback, but jumping to a specific track within a queue is not supported. The playlist queue (`playlists:pq/getitems`) is read-only.

5. **Airable instance ID**: The airable instance ID (e.g., `8448239770`) is unique per speaker and must be discovered dynamically by browsing the airable tree. The library handles this automatically.

## License

MIT
