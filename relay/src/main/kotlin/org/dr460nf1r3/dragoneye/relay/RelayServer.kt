package org.dr460nf1r3.dragoneye.relay

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.bodylimit.RequestBodyLimit
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.RoutingCall
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.core.model.Logger
import java.time.Clock
import java.time.Instant
import java.util.concurrent.atomic.AtomicReference

private const val BODY_LIMIT = 5L * 1024 * 1024

/**
 * The webhook, the history and the status. Each path checks who calls before it reads the body. The push gets the
 * alerts with [onAlerts], which must not wait for a network.
 */
class RelayServer(
    private val store: OccurrenceStore,
    private val secrets: RelaySecrets,
    private val clock: Clock,
    private val logger: Logger,
    private val status: suspend () -> RelayStatus,
    private val onAlerts: (List<WebhookMessage.Alert>) -> Unit = {},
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
            onAlerts(message.alerts)
            call.respond(HttpStatusCode.NoContent)
        }
    }

    private suspend fun answerStatus(call: RoutingCall) {
        if (hasAccess(call, secrets.access, logger)) {
            val answer = status().copy(lastWebhookAt = lastWebhookAt.get())
            call.respondText(Json.encodeToString(answer), ContentType.Application.Json)
        }
    }

    private suspend fun answerHistory(call: RoutingCall) {
        if (hasAccess(call, secrets.access, logger)) {
            readOrRefuse(call, HistoryQuery.serializer())?.let { query ->
                call.respondText(Json.encodeToString(store.find(query)), ContentType.Application.Json)
            }
        }
    }
}
