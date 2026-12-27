package org.dr460nf1r3.dragoneye.relay

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.bodylimit.RequestBodyLimit
import io.ktor.server.request.receiveText
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.RoutingCall
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.core.model.Logger
import java.time.Clock
import java.time.DateTimeException
import java.time.Instant
import java.util.concurrent.atomic.AtomicReference

private const val BODY_LIMIT = 5L * 1024 * 1024
private val JSON = Json { ignoreUnknownKeys = true }

/**
 * The HTTP API of the relay. Each path checks who calls before it reads the body. An error has the text `message` as in
 * Grafana, so the app reads both in the same way.
 */
class RelayServer(
    private val store: OccurrenceStore,
    private val secrets: RelaySecrets,
    private val clock: Clock,
    private val logger: Logger,
    private val statusAtStart: RelayStatus,
) {
    private val lastWebhookAt = AtomicReference<Instant>()

    fun install(application: Application) {
        application.install(RequestBodyLimit) { bodyLimit { BODY_LIMIT } }
        application.routing {
            get("/api/v1/health") { call.respondText("""{"status":"ok"}""", ContentType.Application.Json) }
            post("/api/v1/webhook/alertmanager") { receiveWebhook(call) }
            post(HistoryQuery.PATH) { answerHistory(call) }
            get(RelayStatus.PATH) { answerStatus(call) }
        }
    }

    private suspend fun receiveWebhook(call: RoutingCall) {
        if (!secrets.webhook.accepts(call.request.headers[HttpHeaders.Authorization])) {
            logger.warn("Refused a webhook, because the secret is missing or wrong")
            fail(call, HttpStatusCode.Unauthorized, "This is not the secret of the webhook")
            return
        }
        readOrRefuse(call, WebhookMessage.serializer())?.let { message ->
            val now = clock.instant()
            store.save(message.alerts, now)
            lastWebhookAt.set(now)
            call.respond(HttpStatusCode.NoContent)
        }
    }

    private suspend fun answerHistory(call: RoutingCall) {
        if (isAppOrRefused(call)) {
            readOrRefuse(call, HistoryQuery.serializer())?.let { query ->
                call.respondText(JSON.encodeToString(store.find(query)), ContentType.Application.Json)
            }
        }
    }

    private suspend fun answerStatus(call: RoutingCall) {
        if (isAppOrRefused(call)) {
            val status = statusAtStart.copy(lastWebhookAt = lastWebhookAt.get())
            call.respondText(JSON.encodeToString(status), ContentType.Application.Json)
        }
    }

    private suspend fun isAppOrRefused(call: RoutingCall): Boolean {
        val isApp = secrets.access.accepts(call.request.headers[HttpHeaders.Authorization])
        if (!isApp) {
            logger.warn("Refused a request of the app, because the token is missing or wrong")
            fail(call, HttpStatusCode.Unauthorized, "This is not the token of the relay")
        }
        return isApp
    }

    private suspend fun <T> readOrRefuse(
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

    private suspend fun fail(
        call: RoutingCall,
        status: HttpStatusCode,
        message: String,
    ) {
        val body = JsonObject(mapOf("message" to JsonPrimitive(message)))
        call.respondText("$body", ContentType.Application.Json, status)
    }
}
