package com.kef.lsxii.client

import com.kef.lsxii.model.enums.*
import com.kef.lsxii.model.values.KefValue
import com.sun.net.httpserver.HttpServer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.InetSocketAddress
import java.net.URLDecoder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KefFirmwareV3CompatibilityTest {

    @Test
    fun kefValue_doubleRoundTrip() {
        val raw = """{"type":"double_","double_":-3.5}"""
        val parsed = KefValue.fromJson(Json.parseToJsonElement(raw))
        assertEquals(KefValue.DoubleValue(-3.5), parsed)
        assertEquals("""{"type":"double_","double_":-3.5}""", parsed.toJson().toString())
    }

    @Test
    fun subwooferPreset_supportsFirmware3Presets() {
        assertEquals(SubwooferPreset.OTHER, SubwooferPreset.fromApiValue("other"))
        assertEquals(SubwooferPreset.KUBE8B, SubwooferPreset.fromApiValue("kube8b"))
        assertEquals(SubwooferPreset.KUBE15MIE, SubwooferPreset.fromApiValue("kube15mie"))
        assertEquals(SubwooferPreset.T2, SubwooferPreset.fromApiValue("t2"))
    }

    @Test
    fun dspAndHostSettings_firmware3V2Endpoints() {
        val responses = mapOf(
            "settings:/kef/dsp/v2/audioPolarity" to """[{"type":"string_","string_":"normal"}]""",
            "settings:/kef/dsp/v2/balance" to """[{"type":"i32_","i32_":0}]""",
            "settings:/kef/dsp/v2/bassExtension" to """[{"type":"string_","string_":"standard"}]""",
            "settings:/kef/dsp/v2/deskMode" to """[{"type":"bool_","bool_":false}]""",
            "settings:/kef/dsp/v2/deskModeSetting" to """[{"type":"double_","double_":-3.0}]""",
            "settings:/kef/dsp/v2/wallMode" to """[{"type":"bool_","bool_":false}]""",
            "settings:/kef/dsp/v2/wallModeSetting" to """[{"type":"double_","double_":-3.0}]""",
            "settings:/kef/dsp/v2/trebleAmount" to """[{"type":"double_","double_":0.5}]""",
            "settings:/kef/dsp/v2/dialogueMode" to """[{"type":"bool_","bool_":true}]""",
            "settings:/kef/dsp/v2/highPassMode" to """[{"type":"bool_","bool_":false}]""",
            "settings:/kef/dsp/v2/phaseCorrection" to """[{"type":"bool_","bool_":true}]""",
            "settings:/kef/dsp/v2/subwooferGain" to """[{"type":"i32_","i32_":-2}]""",
            "settings:/kef/dsp/v2/subwooferPolarity" to """[{"type":"string_","string_":"inverted"}]""",
            "settings:/kef/dsp/v2/subwooferPreset" to """[{"type":"string_","string_":"kc62"}]""",
            "settings:/kef/host/defaultVolumeGlobal" to """[{"type":"i32_","i32_":30}]""",
            "settings:/kef/host/autoSwitchToHDMI" to """[{"type":"bool_","bool_":true}]"""
        )

        withMockKefServer(responses) { port, setCalls ->
            KefSpeaker("127.0.0.1", port).use { speaker ->
                val dsp = speaker.dsp.getAllSettings()
                assertTrue(speaker.dsp.isV2Dsp())
                assertEquals(AudioPolarity.NORMAL, dsp.audioPolarity)
                assertEquals(0, dsp.balance)
                assertEquals(BassExtension.STANDARD, dsp.bassExtension)
                assertFalse(dsp.deskMode)
                assertFalse(dsp.wallMode)
                assertFalse(dsp.highPassMode)
                assertTrue(dsp.phaseCorrection)
                assertEquals(-2, dsp.subwooferGain)
                assertEquals(SubwooferPolarity.INVERTED, dsp.subwooferPolarity)
                assertEquals(SubwooferPreset.KC62, dsp.subwooferPreset)

                assertEquals(-3.0, speaker.dsp.getDeskModeSetting())
                assertEquals(-3.0, speaker.dsp.getWallModeSetting())
                assertEquals(0.5, speaker.dsp.getTrebleAmount())
                assertTrue(speaker.dsp.isDialogueModeEnabled())

                assertEquals(30, speaker.hostSettings.getDefaultVolumeAll())
                assertTrue(speaker.hostSettings.isAutoSwitchHdmiEnabled())

                assertTrue(speaker.dsp.setBalance(-5))
                assertTrue(speaker.dsp.centerBalance())
                assertTrue(setCalls.any { it.first == "settings:/kef/dsp/v2/balance" && it.second.contains("-5") })
                assertTrue(setCalls.any { it.first == "settings:/kef/dsp/v2/balance" && it.second.contains("\"i32_\":0") })
            }
        }
    }

    @Test
    fun dspAndHostSettings_firmware2LegacyFallback() {
        val responses = mapOf(
            "settings:/kef/dsp/audioPolarity" to """[{"type":"kefAudioPolarity","kefAudioPolarity":"normal"}]""",
            "settings:/kef/dsp/balance" to """[{"type":"i16_","i16_":30}]""",
            "settings:/kef/dsp/bassExtension" to """[{"type":"kefBassExtension","kefBassExtension":"extra"}]""",
            "settings:/kef/dsp/deskMode" to """[{"type":"bool_","bool_":true}]""",
            "settings:/kef/dsp/wallMode" to """[{"type":"bool_","bool_":false}]""",
            "settings:/kef/dsp/highPassMode" to """[{"type":"bool_","bool_":true}]""",
            "settings:/kef/dsp/phaseCorrection" to """[{"type":"bool_","bool_":true}]""",
            "settings:/kef/dsp/subwooferGain" to """[{"type":"i16_","i16_":4}]""",
            "settings:/kef/dsp/subwooferPolarity" to """[{"type":"kefSubwooferPolarity","kefSubwooferPolarity":"normal"}]""",
            "settings:/kef/dsp/subwooferPreset" to """[{"type":"kefSubwooferPreset","kefSubwooferPreset":"custom"}]""",
            "settings:/kef/host/defaultVolume" to """[{"type":"i32_","i32_":25}]""",
            "settings:/kef/host/autoSwitchHDMI" to """[{"type":"bool_","bool_":false}]"""
        )

        withMockKefServer(responses) { port, setCalls ->
            KefSpeaker("127.0.0.1", port).use { speaker ->
                val dsp = speaker.dsp.getAllSettings()
                assertFalse(speaker.dsp.isV2Dsp())
                assertEquals(AudioPolarity.NORMAL, dsp.audioPolarity)
                assertEquals(30, dsp.balance)
                assertEquals(BassExtension.EXTRA, dsp.bassExtension)
                assertTrue(dsp.deskMode)
                assertFalse(dsp.wallMode)
                assertTrue(dsp.highPassMode)
                assertTrue(dsp.phaseCorrection)
                assertEquals(4, dsp.subwooferGain)
                assertEquals(SubwooferPolarity.NORMAL, dsp.subwooferPolarity)
                assertEquals(SubwooferPreset.CUSTOM, dsp.subwooferPreset)

                assertEquals(25, speaker.hostSettings.getDefaultVolumeAll())
                assertFalse(speaker.hostSettings.isAutoSwitchHdmiEnabled())

                assertTrue(speaker.dsp.centerBalance())
                assertTrue(setCalls.any { it.first == "settings:/kef/dsp/balance" && it.second.contains("\"i16_\":30") })
            }
        }
    }

    private fun withMockKefServer(
        getDataResponses: Map<String, String>,
        block: (port: Int, setCalls: MutableList<Pair<String, String>>) -> Unit
    ) {
        val setCalls = mutableListOf<Pair<String, String>>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/getData") { exchange ->
            val params = parseQuery(exchange.requestURI.rawQuery ?: "")
            val path = params["path"] ?: ""
            val body = getDataResponses[path]
            if (body != null) {
                val bytes = body.toByteArray()
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            } else {
                val err = """{"error":{"message":"Invalid path: $path"}}""".toByteArray()
                exchange.sendResponseHeaders(500, err.size.toLong())
                exchange.responseBody.use { it.write(err) }
            }
        }
        server.createContext("/api/setData") { exchange ->
            if (!exchange.requestMethod.equals("POST", ignoreCase = true)) {
                val err = "Method Not Allowed".toByteArray()
                exchange.sendResponseHeaders(405, err.size.toLong())
                exchange.responseBody.use { it.write(err) }
                return@createContext
            }
            val rawBody = exchange.requestBody.bufferedReader().use { it.readText() }
            val bodyObj = Json.parseToJsonElement(rawBody).jsonObject
            val path = bodyObj["path"]?.jsonPrimitive?.content ?: ""
            val value = bodyObj["value"]?.toString() ?: ""
            if (getDataResponses.containsKey(path)) {
                setCalls.add(path to value)
                val ok = """{"value":$value}""".toByteArray()
                exchange.sendResponseHeaders(200, ok.size.toLong())
                exchange.responseBody.use { it.write(ok) }
            } else {
                val err = """{"error":{"message":"Invalid path: $path"}}""".toByteArray()
                exchange.sendResponseHeaders(500, err.size.toLong())
                exchange.responseBody.use { it.write(err) }
            }
        }
        server.start()
        try {
            block(server.address.port, setCalls)
        } finally {
            server.stop(0)
        }
    }

    private fun parseQuery(query: String): Map<String, String> =
        query.split("&")
            .filter { it.isNotEmpty() }
            .associate { pair ->
                val idx = pair.indexOf('=')
                if (idx < 0) URLDecoder.decode(pair, "UTF-8") to ""
                else URLDecoder.decode(pair.substring(0, idx), "UTF-8") to
                    URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
            }
}
