package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.JsonObject
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.KeyHeader
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.connection.hasValidAddress
import org.dr460nf1r3.dragoneye.core.assistant.connection.hasValidKey
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelRequest

private const val VERSION = "v1"
private const val OFFICIAL_API = "2026-10-21"

// Each compatible server knows it, and the app uses nothing that differs in the newer one.
private const val COMMON_API = "2023-06-01"
private const val LARGEST_PAGE = "1000"
private val JSON_TYPE = "application/json".toMediaType()

/** The requests to the server of one [connection]. */
internal class Endpoint(
    private val connection: ModelConnection,
) {
    private val format = connection.format.wire()
    private val base =
        connection.address
            .trim()
            .takeIf { connection.hasValidAddress }
            ?.toHttpUrlOrNull()
    private val isOfficial get() = base?.host == format.officialHost

    /** Why no request is possible, or null. */
    val failure: ModelFailure? =
        when {
            base == null -> ModelFailure.NotFound(null)
            !connection.hasValidKey -> ModelFailure.KeyRefused
            else -> null
        }

    fun reader(): AnswerReader = format.reader()

    fun answer(request: ModelRequest): Request =
        request(format.path)
            .header(name = "Accept", value = "text/event-stream")
            .post(bodyOf(format.body(request, isOfficial)))
            .build()

    /** The first page of Anthropic has only 20 models without the limit. */
    fun models(): Request {
        val isPaged = isOfficial && connection.format == ApiFormat.ANTHROPIC
        return request("models") { if (isPaged) addQueryParameter(name = "limit", value = LARGEST_PAGE) }.build()
    }

    // With a text, OkHttp adds a charset, which some servers refuse.
    private fun bodyOf(content: JsonObject) = "$content".encodeToByteArray().toRequestBody(JSON_TYPE)

    private fun request(
        path: String,
        change: HttpUrl.Builder.() -> Unit = {},
    ): Request.Builder {
        val builder = Request.Builder().url(urlOf(path, change)).header(name = "User-Agent", value = "DragonEye")
        val isAnthropic = connection.format == ApiFormat.ANTHROPIC
        if (isAnthropic) {
            builder.header(name = "anthropic-version", value = if (isOfficial) OFFICIAL_API else COMMON_API)
        }
        connection.key?.value?.ifEmpty { null }?.let { key ->
            if (isAnthropic && connection.keyHeader == KeyHeader.OF_FORMAT) {
                builder.header(name = "x-api-key", value = key)
            } else {
                builder.header(name = "Authorization", value = "Bearer $key")
            }
        }
        return builder
    }

    // The user can also enter the address with the version, as the pages of many servers show it.
    private fun urlOf(
        path: String,
        change: HttpUrl.Builder.() -> Unit,
    ): HttpUrl {
        val server = checkNotNull(base) { "Read the failure first" }
        val segments = server.pathSegments.filter { it.isNotEmpty() }
        val builder = server.newBuilder().encodedPath("/")
        segments.forEach(builder::addPathSegment)
        if (segments.lastOrNull() != VERSION) builder.addPathSegment(VERSION)
        return builder.addPathSegments(path).apply(change).build()
    }
}
