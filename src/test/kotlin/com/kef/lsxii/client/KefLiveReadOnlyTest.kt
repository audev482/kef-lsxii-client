package com.kef.lsxii.client

import org.junit.jupiter.api.Assumptions.assumeTrue
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Opt-in read-only validation against a live KEF LSX II speaker on the LAN.
 *
 * Strictly read-only — never changes power, volume, source, playback, or settings.
 * Run with: `KEF_LIVE_VALIDATE=1 KEF_LIVE_SUBNET=192.168.68 ./gradlew test --tests '*KefLiveReadOnlyTest'`
 */
class KefLiveReadOnlyTest {

    @Test
    fun validateAllReadOnlyServicesAgainstLiveSpeaker() {
        assumeTrue(System.getenv("KEF_LIVE_VALIDATE") == "1", "Set KEF_LIVE_VALIDATE=1 to run live speaker validation")

        val subnet = System.getenv("KEF_LIVE_SUBNET") ?: "192.168.68"
        val prefixLength = System.getenv("KEF_LIVE_PREFIX")?.toIntOrNull() ?: 22
        val explicitHost = System.getenv("KEF_SPEAKER_HOST")

        val startScan = System.currentTimeMillis()
        val host = if (explicitHost != null) {
            explicitHost
        } else {
            val found = KefSpeakerDiscovery.scanSubnet(subnet, prefixLength = prefixLength)
            val elapsed = System.currentTimeMillis() - startScan
            println("[DISCOVERY] scanSubnet($subnet/$prefixLength) found ${found.size} speaker(s) in ${elapsed}ms:")
            found.forEach { println("  -> $it (serial=${it.serialNumber}, mac=${it.macAddress})") }
            assertTrue(found.isNotEmpty(), "Expected at least one KEF speaker on $subnet/$prefixLength")
            found.first().host
        }

        KefSpeaker(host).use { speaker ->
            assertTrue(speaker.isReachable(), "Speaker at $host must be reachable")
            println("[CONNECT] Reachable at $host")

            val info = speaker.deviceInfo.getAll()
            println("[DEVICE_INFO] name=${info.deviceName}, model=${info.modelName}, serial=${info.serialNumber}, sw=${info.softwareVersion}, release=${speaker.deviceInfo.getReleaseText()}, mac=${speaker.deviceInfo.getMacAddress()}")
            assertTrue(info.deviceName.isNotEmpty())

            val power = speaker.power.getStatus()
            println("[POWER] status=$power, isPoweredOn=${speaker.power.isPoweredOn()}")
            assertNotNull(power)

            val vol = speaker.volume.getVolume()
            val volLimit = speaker.volume.isVolumeLimitEnabled()
            println("[VOLUME] level=$vol, volumeLimit=$volLimit")
            assertTrue(vol in 0..100)

            val source = speaker.source.getSource()
            println("[SOURCE] source=$source")
            assertNotNull(source)

            val player = speaker.player.getPlayerData()
            val playPos = speaker.player.getPlaybackPosition()
            val playMode = speaker.player.getPlayMode()
            val queue = speaker.player.getPlaylistQueue()
            println("[PLAYER] state=${player.state}, title=${player.trackRoles.title}, service=${player.trackRoles.mediaData.metaData.serviceID}, playPos=$playPos, playMode=$playMode, queueSize=${queue.size}")

            val dsp = speaker.dsp.getAllSettings()
            println("[DSP] v2=${speaker.dsp.isV2Dsp()}, polarity=${dsp.audioPolarity}, balance=${dsp.balance}, bassExt=${dsp.bassExtension}, desk=${dsp.deskMode}, wall=${dsp.wallMode}, hp=${dsp.highPassMode}, phase=${dsp.phaseCorrection}, subGain=${dsp.subwooferGain}, subPol=${dsp.subwooferPolarity}, subPreset=${dsp.subwooferPreset}")
            if (speaker.dsp.isV2Dsp()) {
                println("[DSP_V2] treble=${speaker.dsp.getTrebleAmount()}dB, deskDb=${speaker.dsp.getDeskModeSetting()}dB, wallDb=${speaker.dsp.getWallModeSetting()}dB, dialogue=${speaker.dsp.isDialogueModeEnabled()}")
            }

            val net = speaker.network.getNetworkInfo()
            val wifi = speaker.network.getWifiInformation()
            println("[NETWORK] standby=${net.standbyTimeoutSeconds}s, wifiDbm=${net.wifiSignalStrengthDbm}, wifiInfo=$wifi")

            val fw = speaker.firmware.getFirmwareVersion()
            val sw = speaker.firmware.getSoftwareVersion()
            val updateAvail = speaker.firmware.checkForUpdate()
            println("[FIRMWARE] fw=$fw, sw=$sw, updateAvailable=$updateAvail")

            val hs = speaker.hostSettings
            println(
                "[HOST_SETTINGS] standbyMode=${hs.getStandbyMode()}, wakeUp=${hs.getWakeUpSource()}, " +
                    "standbyDefaultVol=${hs.isStandbyDefaultVolumeEnabled()}, startupTone=${hs.isStartupToneEnabled()}, " +
                    "frontLedOff=${hs.isFrontLedDisabled()}, frontStandbyLedOff=${hs.isFrontStandbyLedDisabled()}, " +
                    "topPanelOff=${hs.isTopPanelDisabled()}, topPanelLedOff=${hs.isTopPanelLedDisabled()}, " +
                    "topPanelStandbyLedOff=${hs.isTopPanelStandbyLedDisabled()}, " +
                    "defaultVolAll=${hs.getDefaultVolumeAll()}, defaultVolWifi=${hs.getDefaultVolumeWifi()}, " +
                    "defaultVolBt=${hs.getDefaultVolumeBluetooth()}, defaultVolTv=${hs.getDefaultVolumeTv()}, " +
                    "defaultVolOpt=${hs.getDefaultVolumeOptical()}, defaultVolCoax=${hs.getDefaultVolumeCoaxial()}, " +
                    "defaultVolAnalog=${hs.getDefaultVolumeAnalogue()}, defaultVolUsb=${hs.getDefaultVolumeUsb()}, " +
                    "autoSwitchHdmi=${hs.isAutoSwitchHdmiEnabled()}, usbCharging=${hs.isUsbChargingEnabled()}, " +
                    "maxVol=${hs.getMaximumVolume()}, volStep=${hs.getVolumeStep()}"
            )

            val services = speaker.media.getAvailableServices()
            println("[MEDIA] availableServices (${services.size}): ${services.joinToString { it.title }}")
            assertTrue(services.isNotEmpty())
        }
    }
}
