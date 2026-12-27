package org.dr460nf1r3.dragoneye.relay

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.http.HttpRequestLifecycle
import io.ktor.server.response.respondText
import io.ktor.server.routing.RoutingCall
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.model.Logger
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private const val MAX_MATCHERS = 50

/**
 * Answers the questions about the history. A query reads each row of its time, so it ends when the app closes the
 * connection or after the [limit]. The app waits for 30 seconds. The filter of the app has one matcher for each label
 * that the user touches, so the limit of the matchers is far above it.
 */
internal class HistoryRoute(
    private val store: OccurrenceStore,
    private val token: SharedSecret,
    private val logger: Logger,
    private val limit: Duration = 20.seconds,
) {
    fun install(application: Application) {
        application.routing {
            route(HistoryQuery.PATH) {
                install(HttpRequestLifecycle) { cancelCallOnClose = true }
                post { answer(call) }
            }
        }
    }

    private suspend fun answer(call: RoutingCall) {
        val query = if (hasAccess(call, token, logger)) readOrRefuse(call, HistoryQuery.serializer()) else null
        if (query != null && query.matchers.size > MAX_MATCHERS) {
            fail(call, HttpStatusCode.BadRequest, "The query has more than $MAX_MATCHERS matchers")
        } else if (query != null) {
            find(call, query)
        }
    }

    private suspend fun find(
        call: RoutingCall,
        query: HistoryQuery,
    ) {
        val page = withTimeoutOrNull(limit) { store.find(query) }
        if (page == null) {
            fail(call, HttpStatusCode.ServiceUnavailable, "The query takes too long. Use a shorter time range.")
        } else {
            call.respondText(Json.encodeToString(page), ContentType.Application.Json)
        }
    }
}
