package org.dr460nf1r3.dragoneye.data.alertmanager

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.time.format.DateTimeParseException

/** The API v2 of Alertmanager behind the data source proxy of Grafana. It reads each answer on the [threads]. */
internal class AlertmanagerApi(
    private val http: AuthenticatedHttp,
    private val threads: ParserThreads,
) {
    /** The [convert] makes the model from the answer, on the same thread as the parser. */
    suspend fun <T, R> read(
        profile: Profile,
        endpoint: String,
        format: DeserializationStrategy<T>,
        convert: (T) -> R,
    ): Outcome<R> =
        send(profile, Method.GET, endpoint).then { response ->
            threads.parse { response.parse(format).then { Outcome.Success(convert(it)) } }
        }

    suspend fun <T> post(
        profile: Profile,
        endpoint: String,
        json: String,
        format: DeserializationStrategy<T>,
    ): Outcome<T> =
        send(profile = profile, method = Method.POST, endpoint = endpoint, body = RequestContent.Json(json)).then {
            threads.parse { it.parse(format) }
        }

    suspend fun delete(
        profile: Profile,
        endpoint: String,
    ): Outcome<Unit> = send(profile, Method.DELETE, endpoint).then { Outcome.Success(Unit) }

    private suspend fun send(
        profile: Profile,
        method: Method,
        endpoint: String,
        body: RequestContent? = null,
    ): Outcome<ApiResponse> {
        val source = profile.alertmanagerUid ?: return Outcome.Failure(StackError.NotFound)
        val path = "/api/datasources/proxy/uid/${segment(source)}/api/v2/$endpoint"
        return http.send(profile, ApiRequest(method, path, body = body)).then { response ->
            if (response.status == HttpURLConnection.HTTP_BAD_REQUEST) {
                Outcome.Failure(StackError.Server(response.status, reasonOfAlertmanagerOrGrafana(response.body)))
            } else {
                Outcome.Success(response)
            }
        }
    }

    companion object {
        val JSON = Json { ignoreUnknownKeys = true }

        fun segment(text: String): String =
            URLEncoder.encode(text, Charsets.UTF_8).replace(oldValue = "+", newValue = "%20")

        private fun reasonOfAlertmanagerOrGrafana(body: String): String? =
            when (val content = parseOrNull(body, JsonElement.serializer())) {
                is JsonPrimitive -> content.contentOrNull.takeIf { content.isString }
                is JsonObject -> (content["message"] as? JsonPrimitive)?.contentOrNull
                is JsonArray, null -> null
            }

        private fun <T> ApiResponse.parse(format: DeserializationStrategy<T>): Outcome<T> =
            parseOrNull(body, format)?.let { Outcome.Success(it) }
                ?: Outcome.Failure(StackError.Malformed("Alertmanager did not give the expected JSON"))

        private fun <T> parseOrNull(
            text: String,
            format: DeserializationStrategy<T>,
        ): T? =
            try {
                JSON.decodeFromString(format, text)
            } catch (_: SerializationException) {
                null
            } catch (_: DateTimeParseException) {
                null
            }
    }
}
