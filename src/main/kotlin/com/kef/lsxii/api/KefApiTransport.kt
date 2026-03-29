package com.kef.lsxii.api

import com.kef.lsxii.model.values.KefValue
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Low-level HTTP transport for the KEF LSX II REST API.
 *
 * Handles the three core endpoints:
 * - `GET /api/getData` — Read a single value
 * - `GET /api/setData` — Write a single value (via query parameters)
 * - `GET /api/getRows` — List child values under a tree node
 *
 * This class is thread-safe and can be shared across multiple callers.
 *
 * @param host The speaker's IP address or hostname.
 * @param port The HTTP port (default 80).
 * @param connectTimeoutMs Connection timeout in milliseconds.
 * @param readTimeoutMs Read timeout in milliseconds.
 */
class KefApiTransport(
    private val host: String,
    private val port: Int = 80,
    private val connectTimeoutMs: Long = 5000,
    private val readTimeoutMs: Long = 10000
) : AutoCloseable {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(connectTimeoutMs, TimeUnit.MILLISECONDS)
        .readTimeout(readTimeoutMs, TimeUnit.MILLISECONDS)
        .writeTimeout(readTimeoutMs, TimeUnit.MILLISECONDS)
        .build()

    /**
     * Read a value from the speaker's settings/player tree.
     *
     * @param path The path to read (e.g., "player:volume", "settings:/kef/host/speakerStatus").
     * @param roles The role to retrieve (default "value").
     * @return The parsed [KefValue], or [KefValue.NullValue] if the path has no value.
     * @throws KefApiException if the API returns an error.
     * @throws KefConnectionException if the speaker is unreachable.
     */
    fun getData(path: String, roles: String = "value"): KefValue {
        val url = HttpUrl.Builder()
            .scheme("http")
            .host(host)
            .port(port)
            .addPathSegments("api/getData")
            .addQueryParameter("path", path)
            .addQueryParameter("roles", roles)
            .build()

        val request = Request.Builder().url(url).get().build()
        val responseBody = executeRequest(request)

        // Check for error response: {"error": {...}}
        checkForError(responseBody)

        // Parse array response: [{...}] or [null]
        val array = json.parseToJsonElement(responseBody).jsonArray
        if (array.isEmpty()) return KefValue.NullValue

        val element = array[0]
        if (element is JsonNull) return KefValue.NullValue

        // PlayerData is a special case — it's a complex object, not a typed value wrapper
        // The caller should use getPlayerData() for that path
        if (element is JsonObject && element.containsKey("state")) {
            // Return as-is; the caller will handle PlayerData parsing
            return KefValue.NullValue // Caller should use getPlayerDataRaw()
        }

        return KefValue.fromJson(element)
    }

    /**
     * Read raw JSON from the speaker for complex objects like PlayerData.
     *
     * @param path The path to read.
     * @param roles The role to retrieve (default "value").
     * @return The raw JSON array response as a string.
     */
    fun getDataRaw(path: String, roles: String = "value"): String {
        val url = HttpUrl.Builder()
            .scheme("http")
            .host(host)
            .port(port)
            .addPathSegments("api/getData")
            .addQueryParameter("path", path)
            .addQueryParameter("roles", roles)
            .build()

        val request = Request.Builder().url(url).get().build()
        val responseBody = executeRequest(request)
        checkForError(responseBody)
        return responseBody
    }

    /**
     * Write a typed value to the speaker's settings/player tree.
     *
     * The KEF API uses GET requests with query parameters for setData,
     * where the value is a JSON string passed as a query parameter.
     *
     * @param path The path to write to.
     * @param value The [KefValue] to set.
     * @param role The role to set (default "value").
     * @return true if the operation succeeded.
     * @throws KefApiException if the API returns an error.
     * @throws KefConnectionException if the speaker is unreachable.
     */
    fun setData(path: String, value: KefValue, role: String = "value"): Boolean {
        val url = HttpUrl.Builder()
            .scheme("http")
            .host(host)
            .port(port)
            .addPathSegments("api/setData")
            .addQueryParameter("path", path)
            .addQueryParameter("roles", role)
            .addQueryParameter("value", value.toJson().toString())
            .build()

        val request = Request.Builder().url(url).get().build()
        val responseBody = executeRequest(request)

        // setData returns a JSON response on success
        if (responseBody.trim() == "true") return true

        // Check for error
        checkForError(responseBody)
        return true
    }

    /**
     * Write a raw string value to the speaker (used for player control commands).
     *
     * The KEF API uses GET requests with query parameters for setData,
     * where the value is passed as a query parameter string.
     *
     * @param path The path to write to.
     * @param value The raw string value (e.g., `{"control":"pause"}`).
     * @param role The role to set (default "activate").
     * @return true if the operation succeeded.
     */
    fun setDataString(path: String, value: String, role: String = "activate"): Boolean {
        val url = HttpUrl.Builder()
            .scheme("http")
            .host(host)
            .port(port)
            .addPathSegments("api/setData")
            .addQueryParameter("path", path)
            .addQueryParameter("roles", role)
            .addQueryParameter("value", value)
            .build()

        val request = Request.Builder().url(url).get().build()
        val responseBody = executeRequest(request)

        if (responseBody.trim() == "true") return true
        checkForError(responseBody)
        return true
    }

    /**
     * Write a complex JSON value to the speaker via POST.
     *
     * The KEF Connect app uses POST /api/setData with a JSON body for complex
     * operations like clearing the playlist queue, adding tracks, and initiating
     * playback. The JSON body has the format:
     * ```json
     * {"path":"...", "role":"...", "value":{...}}
     * ```
     *
     * @param path The path to write to.
     * @param role The role (e.g., "activate", "value").
     * @param value The JSON value object as a string.
     * @return The raw JSON response string.
     * @throws KefApiException if the API returns an error.
     * @throws KefConnectionException if the speaker is unreachable.
     */
    fun setDataPost(path: String, role: String, value: String): String {
        val url = HttpUrl.Builder()
            .scheme("http")
            .host(host)
            .port(port)
            .addPathSegments("api/setData")
            .build()

        val jsonBody = """{"path":"$path","role":"$role","value":$value}"""
        val mediaType = "application/json; charset=UTF-8".toMediaType()
        val body = jsonBody.toRequestBody(mediaType)

        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        return executeRequest(request)
    }

    /**
     * Activate a track's prePlayPath to resolve its metadata and stream URLs.
     *
     * The prePlayPath uses escaped backslashes for query parameters, which is
     * required by the airable middleware. For example:
     * `airable:preplay\?serviceType\=deezer&dataType\=track&objectId\=123`
     *
     * This resolves the track's full metadata including stream URLs, context
     * actions (add to playlist, remove from favourites), and album art.
     *
     * @param serviceType The streaming service (e.g., "deezer", "tidal").
     * @param dataType The content type (e.g., "track", "album").
     * @param objectId The service-specific content ID.
     * @return The raw JSON response with resolved track metadata.
     * @throws KefApiException if the API returns an error.
     * @throws KefConnectionException if the speaker is unreachable.
     */
    fun prePlayTrack(serviceType: String, dataType: String, objectId: String): String {
        // The prePlayPath requires backslash-escaped ? and = characters
        val path = "airable:preplay\\?serviceType\\=$serviceType&dataType\\=$dataType&objectId\\=$objectId"
        return activatePath(path)
    }

    /**
     * Activate an airable path to trigger playback of streaming content.
     *
     * This is the mechanism used to start playing content from streaming services
     * like Deezer, TIDAL, Qobuz, etc. The path should be an airable content path
     * (e.g., "airable:https://xxx.airable.io/id/deezer/program/flow").
     *
     * @param path The airable path to activate.
     * @return The raw JSON response string from the speaker.
     * @throws KefApiException if the API returns an error.
     * @throws KefConnectionException if the speaker is unreachable.
     */
    fun activatePath(path: String): String {
        val url = HttpUrl.Builder()
            .scheme("http")
            .host(host)
            .port(port)
            .addPathSegments("api/setData")
            .addQueryParameter("path", path)
            .addQueryParameter("roles", "activate")
            .addQueryParameter("value", "null")
            .build()

        val request = Request.Builder().url(url).get().build()
        val responseBody = executeRequest(request)
        return responseBody
    }

    /**
     * List child items under a tree node with multiple roles, returning raw JSON.
     *
     * This is used for browsing the airable streaming service tree where we need
     * multiple roles (title, id, path, containerType, icon, mediaData) to build
     * a complete picture of each item.
     *
     * @param path Parent path to list children of.
     * @param roles Comma-separated roles to retrieve (e.g., "title,id,path,containerType,icon,mediaData").
     * @param from Start index (0-based, default 0).
     * @param to End index (exclusive, default 100).
     * @return The raw JSON response string.
     * @throws KefApiException if the API returns an error.
     * @throws KefConnectionException if the speaker is unreachable.
     */
    fun getRowsRaw(path: String, roles: String, from: Int = 0, to: Int = 100): String {
        val url = HttpUrl.Builder()
            .scheme("http")
            .host(host)
            .port(port)
            .addPathSegments("api/getRows")
            .addQueryParameter("path", path)
            .addQueryParameter("from", from.toString())
            .addQueryParameter("to", to.toString())
            .addQueryParameter("roles", roles)
            .build()

        val request = Request.Builder().url(url).get().build()
        val responseBody = executeRequest(request)
        checkForError(responseBody)
        return responseBody
    }

    /**
     * List all child values under a tree node.
     *
     * @param path Parent path to list children of.
     * @param from Start index (0-based, default 0).
     * @param to End index (exclusive, default 100).
     * @param roles Role to retrieve for each row (default "value").
     * @return A [GetRowsResult] containing the rows and metadata.
     * @throws KefApiException if the API returns an error.
     * @throws KefConnectionException if the speaker is unreachable.
     */
    fun getRows(path: String, from: Int = 0, to: Int = 100, roles: String = "value"): GetRowsResult {
        val url = HttpUrl.Builder()
            .scheme("http")
            .host(host)
            .port(port)
            .addPathSegments("api/getRows")
            .addQueryParameter("path", path)
            .addQueryParameter("from", from.toString())
            .addQueryParameter("to", to.toString())
            .addQueryParameter("roles", roles)
            .build()

        val request = Request.Builder().url(url).get().build()
        val responseBody = executeRequest(request)
        checkForError(responseBody)

        val obj = json.parseToJsonElement(responseBody).jsonObject
        val rowsVersion = obj["rowsVersion"]?.jsonPrimitive?.int ?: 0
        val rowsCount = obj["rowsCount"]?.jsonPrimitive?.int ?: 0
        val rowsArray = obj["rows"]?.jsonArray ?: JsonArray(emptyList())

        val rows = rowsArray.map { row ->
            val rowArray = row.jsonArray
            rowArray.map { element ->
                if (element is JsonNull) KefValue.NullValue
                else KefValue.fromJson(element)
            }
        }

        return GetRowsResult(
            rowsVersion = rowsVersion,
            rowsCount = rowsCount,
            rows = rows
        )
    }

    private fun executeRequest(request: Request): String {
        try {
            val response = httpClient.newCall(request).execute()
            val body = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                throw KefApiException(
                    message = "HTTP ${response.code}: $body",
                    errorName = "HTTP_ERROR",
                    errorTitle = "HTTP Error"
                )
            }

            return body
        } catch (e: KefApiException) {
            throw e
        } catch (e: KefConnectionException) {
            throw e
        } catch (e: IOException) {
            throw KefConnectionException(
                message = "Failed to connect to KEF speaker at $host:$port: ${e.message}",
                cause = e
            )
        }
    }

    private fun checkForError(responseBody: String) {
        try {
            val element = json.parseToJsonElement(responseBody)
            if (element is JsonObject && element.containsKey("error")) {
                val errorObj = element["error"]
                if (errorObj is JsonObject) {
                    throw KefApiException(
                        message = errorObj["message"]?.jsonPrimitive?.content ?: "Unknown error",
                        errorName = errorObj["name"]?.jsonPrimitive?.content ?: "",
                        errorTitle = errorObj["title"]?.jsonPrimitive?.content ?: ""
                    )
                }
            }
        } catch (e: KefApiException) {
            throw e
        } catch (_: Exception) {
            // Not a JSON error response, ignore
        }
    }

    override fun close() {
        httpClient.dispatcher.executorService.shutdown()
        httpClient.connectionPool.evictAll()
    }
}

/**
 * Result from a getRows API call.
 */
data class GetRowsResult(
    /** Version counter for change detection. */
    val rowsVersion: Int,
    /** Total number of child rows. */
    val rowsCount: Int,
    /** Array of rows, each row is a list of [KefValue] role values. */
    val rows: List<List<KefValue>>
)
