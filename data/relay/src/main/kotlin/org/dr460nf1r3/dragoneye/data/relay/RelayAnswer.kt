package org.dr460nf1r3.dragoneye.data.relay

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.RelayHttp
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.net.HttpURLConnection
import java.time.format.DateTimeParseException

private val JSON = Json { ignoreUnknownKeys = true }
private val NOT_THE_FORMAT = Outcome.Failure(StackError.Malformed("The relay did not give the expected JSON"))

internal suspend fun <T> RelayHttp.read(
    profile: Profile,
    path: String,
    format: KSerializer<T>,
): Outcome<T> = send(profile, ApiRequest(ApiRequest.Method.GET, path)).then { it.read(format) }

/** Ignores a field that it does not know, because the relay can be newer than the app. */
internal fun <T> ApiResponse.read(format: KSerializer<T>): Outcome<T> = check().then { decode(body, format) }

/** The relay gives the reason for a request that it refuses. */
internal fun ApiResponse.check(): Outcome<Unit> =
    if (status == HttpURLConnection.HTTP_BAD_REQUEST) {
        Outcome.Failure(StackError.Server(status, reasonIn(body)))
    } else {
        Outcome.Success(Unit)
    }

private fun reasonIn(body: String): String? {
    val answer = (decode(body, JsonElement.serializer()) as? Outcome.Success)?.value as? JsonObject
    return (answer?.get("message") as? JsonPrimitive)?.contentOrNull
}

private fun <T> decode(
    body: String,
    format: KSerializer<T>,
): Outcome<T> =
    try {
        Outcome.Success(JSON.decodeFromString(format, body))
    } catch (_: SerializationException) {
        NOT_THE_FORMAT
    } catch (_: DateTimeParseException) {
        NOT_THE_FORMAT
    }
