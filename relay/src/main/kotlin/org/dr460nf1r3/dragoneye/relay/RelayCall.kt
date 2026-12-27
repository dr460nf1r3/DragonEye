package org.dr460nf1r3.dragoneye.relay

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receiveText
import io.ktor.server.response.respondText
import io.ktor.server.routing.RoutingCall
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.model.Logger
import java.time.DateTimeException

private val JSON = Json { ignoreUnknownKeys = true }

/** Refuses a request of the app without the [token]. The caller then must not answer. */
internal suspend fun hasAccess(
    call: RoutingCall,
    token: SharedSecret,
    logger: Logger,
): Boolean {
    val isAccepted = token.accepts(call.request.headers[HttpHeaders.Authorization])
    if (!isAccepted) {
        logger.warn("Refused a request of the app, because the token is missing or wrong")
        fail(call, HttpStatusCode.Unauthorized, "This is not the token of the relay")
    }
    return isAccepted
}

/** Null for a body that is not correct, and the call then has its answer. */
internal suspend fun <T> readOrRefuse(
    call: RoutingCall,
    format: DeserializationStrategy<T>,
): T? =
    try {
        JSON.decodeFromString(format, call.receiveText())
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: DateTimeException) {
        null
    } ?: null.also { fail(call, HttpStatusCode.BadRequest, "The body is not the expected JSON") }

/** The text `message` as in Grafana, so the app reads the errors of both in the same way. */
internal suspend fun fail(
    call: RoutingCall,
    status: HttpStatusCode,
    message: String,
) {
    val body = JsonObject(mapOf("message" to JsonPrimitive(message)))
    call.respondText("$body", ContentType.Application.Json, status)
}
