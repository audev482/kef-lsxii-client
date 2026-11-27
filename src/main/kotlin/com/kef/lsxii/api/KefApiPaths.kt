package com.kef.lsxii.api

/**
 * Constants for all known API paths in the KEF LSX II speaker tree.
 *
 * Paths use a `namespace:path` format:
 * - `settings:/...` — Device configuration and settings
 * - `player:...` — Playback state and controls
 * - `firmwareupdate:...` — Firmware update operations
 */
object KefApiPaths {

    // ── Player ──────────────────────────────────────────────────────────
    const val PLAYER_VOLUME = "player:volume"
    const val PLAYER_DATA = "player:player/data"

    /** Current playback position in milliseconds (i64_ value). */
    const val PLAYER_PLAY_TIME = "player:player/data/playTime"

    /**
     * Player control path — used to send playback commands (pause, next, previous).
     *
     * Commands are sent as JSON strings via setData with role "activate":
     * `{"control":"pause"}`, `{"control":"next"}`, `{"control":"previous"}`
     */
    const val PLAYER_CONTROL = "player:player/control"

    // ── Playlist Queue (read-only) ─────────────────────────────────────
    /**
     * Read the current playback queue via getRows.
     * Returns rows with title and path (e.g. "playlists:item/1").
     * Note: The item paths are read-only identifiers; they cannot be
     * used with setData/getData.
     */
    const val PLAYLIST_QUEUE = "playlists:pq/getitems"

    // ── Power / Host ────────────────────────────────────────────────────
    const val SPEAKER_STATUS = "settings:/kef/host/speakerStatus"
    const val MODEL_NAME = "settings:/kef/host/modelName"
    const val FIRMWARE_VERSION = "settings:/kef/host/firmwareVersion"
    const val SERIAL_NUMBER = "settings:/kef/host/serialNumber"
    const val SERIAL_NUMBER_SLAVE = "settings:/kef/host/serialNumberSlave"
    const val CABLE_MODE = "settings:/kef/host/cableMode"
    const val MASTER_CHANNEL_MODE = "settings:/kef/host/masterChannelMode"
    const val VOLUME_LIMIT = "settings:/kef/host/volumeLimit"
    const val MAXIMUM_VOLUME = "settings:/kef/host/maximumVolume"
    const val VOLUME_STEP = "settings:/kef/host/volumeStep"
    const val SPEAKER_CONTINENT = "settings:/kef/host/speakerContinent"
    const val HARDWARE_VERSION = "settings:/kef/host/hardwareVersion"
    const val GROUP_ID = "settings:/kef/host/groupId"
    const val GROUP_NAME = "settings:/kef/host/groupName"
    const val KEF_ID = "settings:/kef/host/kefId"

    // ── Host Settings (Sleep/Wake/LED/Defaults) ─────────────────────────
    const val STANDBY_MODE = "settings:/kef/host/standbyMode"
    const val WAKE_UP_SOURCE = "settings:/kef/host/wakeUpSource"
    const val STANDBY_DEFAULT_VOL = "settings:/kef/host/standbyDefaultVol"
    const val STARTUP_TONE = "settings:/kef/host/startupTone"
    const val DISABLE_FRONT_LED = "settings:/kef/host/disableFrontLED"
    const val DISABLE_FRONT_STANDBY_LED = "settings:/kef/host/disableFrontStandbyLED"
    const val DISABLE_TOP_PANEL = "settings:/kef/host/disableTopPanel"
    const val DISABLE_TOP_PANEL_LED = "settings:/kef/host/disableTopPanelLED"
    const val DISABLE_TOP_PANEL_STANDBY_LED = "settings:/kef/host/disableTopPanelStandbyLED"
    const val DEFAULT_VOLUME_ALL = "settings:/kef/host/defaultVolume"
    const val DEFAULT_VOLUME_GLOBAL = "settings:/kef/host/defaultVolumeGlobal"
    const val DEFAULT_VOLUME_WIFI = "settings:/kef/host/defaultVolumeWifi"
    const val DEFAULT_VOLUME_BLUETOOTH = "settings:/kef/host/defaultVolumeBluetooth"
    const val DEFAULT_VOLUME_TV = "settings:/kef/host/defaultVolumeTV"
    const val DEFAULT_VOLUME_OPTICAL = "settings:/kef/host/defaultVolumeOptical"
    const val DEFAULT_VOLUME_COAXIAL = "settings:/kef/host/defaultVolumeCoaxial"
    const val DEFAULT_VOLUME_ANALOGUE = "settings:/kef/host/defaultVolumeAnalogue"
    const val DEFAULT_VOLUME_USB = "settings:/kef/host/defaultVolumeUSB"
    const val AUTO_SWITCH_HDMI = "settings:/kef/host/autoSwitchHDMI"
    const val AUTO_SWITCH_TO_HDMI = "settings:/kef/host/autoSwitchToHDMI"
    const val USB_CHARGING = "settings:/kef/host/usbCharging"

    // ── Media Player Settings ───────────────────────────────────────────
    /** Play mode: normal, repeatAll, repeatOne, shuffle */
    const val PLAY_MODE = "settings:/mediaPlayer/playMode"
    const val MUTE = "settings:/mediaPlayer/mute"

    // ── Source ──────────────────────────────────────────────────────────
    const val PHYSICAL_SOURCE = "settings:/kef/play/physicalSource"

    // ── DSP (v1 - firmware 2.x) ─────────────────────────────────────────
    const val DSP_AUDIO_POLARITY = "settings:/kef/dsp/audioPolarity"
    const val DSP_BALANCE = "settings:/kef/dsp/balance"
    const val DSP_BASS_EXTENSION = "settings:/kef/dsp/bassExtension"
    const val DSP_DESK_MODE = "settings:/kef/dsp/deskMode"
    const val DSP_WALL_MODE = "settings:/kef/dsp/wallMode"
    const val DSP_HIGH_PASS_MODE = "settings:/kef/dsp/highPassMode"
    const val DSP_PHASE_CORRECTION = "settings:/kef/dsp/phaseCorrection"
    const val DSP_SUBWOOFER_GAIN = "settings:/kef/dsp/subwooferGain"
    const val DSP_SUBWOOFER_POLARITY = "settings:/kef/dsp/subwooferPolarity"
    const val DSP_SUBWOOFER_PRESET = "settings:/kef/dsp/subwooferPreset"

    // ── DSP (v2 - firmware 3.x) ─────────────────────────────────────────
    const val DSP_V2 = "settings:/kef/dsp/v2"
    const val DSP_V2_AUDIO_POLARITY = "settings:/kef/dsp/v2/audioPolarity"
    const val DSP_V2_BALANCE = "settings:/kef/dsp/v2/balance"
    const val DSP_V2_BASS_EXTENSION = "settings:/kef/dsp/v2/bassExtension"
    const val DSP_V2_DESK_MODE = "settings:/kef/dsp/v2/deskMode"
    const val DSP_V2_DESK_MODE_SETTING = "settings:/kef/dsp/v2/deskModeSetting"
    const val DSP_V2_DIALOGUE_MODE = "settings:/kef/dsp/v2/dialogueMode"
    const val DSP_V2_WALL_MODE = "settings:/kef/dsp/v2/wallMode"
    const val DSP_V2_WALL_MODE_SETTING = "settings:/kef/dsp/v2/wallModeSetting"
    const val DSP_V2_HIGH_PASS_MODE = "settings:/kef/dsp/v2/highPassMode"
    const val DSP_V2_HIGH_PASS_MODE_FREQ = "settings:/kef/dsp/v2/highPassModeFreq"
    const val DSP_V2_PHASE_CORRECTION = "settings:/kef/dsp/v2/phaseCorrection"
    const val DSP_V2_TREBLE_AMOUNT = "settings:/kef/dsp/v2/trebleAmount"
    const val DSP_V2_SUBWOOFER_GAIN = "settings:/kef/dsp/v2/subwooferGain"
    const val DSP_V2_SUBWOOFER_OUT = "settings:/kef/dsp/v2/subwooferOut"
    const val DSP_V2_SUBWOOFER_COUNT = "settings:/kef/dsp/v2/subwooferCount"
    const val DSP_V2_SUB_OUT_LP_FREQ = "settings:/kef/dsp/v2/subOutLPFreq"
    const val DSP_V2_SUBWOOFER_POLARITY = "settings:/kef/dsp/v2/subwooferPolarity"
    const val DSP_V2_SUBWOOFER_PRESET = "settings:/kef/dsp/v2/subwooferPreset"

    // ── System ──────────────────────────────────────────────────────────
    /** Primary MAC address of the speaker (string_ value). */
    const val MAC_ADDRESS = "settings:/system/primaryMacAddress"

    /** Release text containing model and firmware version (e.g., "SP4041_P2.3.1.240"). */
    const val RELEASE_TEXT = "settings:/releasetext"

    // ── Network Info ────────────────────────────────────────────────────
    /** Network info including WiFi signal, SSID, frequency, BSSID. */
    const val NETWORK_INFO = "network:info"

    // ── Settings Root ───────────────────────────────────────────────────
    const val DEVICE_NAME = "settings:/deviceName"
    const val SOFTWARE_VERSION = "settings:/version"
    const val BUILD_TYPE = "settings:/buildType"
    const val TIMEZONE = "settings:/timezone"

    // ── Network (getRows) ───────────────────────────────────────────────
    const val NETWORK = "settings:/kef/network"

    // ── DSP (getRows) ───────────────────────────────────────────────────
    const val DSP = "settings:/kef/dsp"

    // ── Host (getRows) ──────────────────────────────────────────────────
    const val HOST = "settings:/kef/host"

    // ── Firmware ────────────────────────────────────────────────────────
    const val CHECK_FOR_UPDATE = "firmwareupdate:checkForUpdate"

    // ── KEF Enum Type Names ─────────────────────────────────────────────
    object EnumTypes {
        const val SPEAKER_STATUS = "kefSpeakerStatus"
        const val PHYSICAL_SOURCE = "kefPhysicalSource"
        const val BASS_EXTENSION = "kefBassExtension"
        const val AUDIO_POLARITY = "kefAudioPolarity"
        const val SUBWOOFER_POLARITY = "kefSubwooferPolarity"
        const val SUBWOOFER_PRESET = "kefSubwooferPreset"
        const val CABLE_MODE = "kefCableMode"
        const val MASTER_CHANNEL_MODE = "kefMasterChannelMode"
        const val SPEAKER_CONTINENT = "kefSpeakerContinent"
    }
}
