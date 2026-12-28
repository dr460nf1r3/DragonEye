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
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.AlertScope
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.alerts.MAX_MATCHERS
import org.dr460nf1r3.dragoneye.core.alerts.hasSmallPatterns
import org.dr460nf1r3.dragoneye.core.alerts.isPermitted
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private const val QUERIES_OF_USER = 2
private val PAUSE = java.time.Duration.ofSeconds(5)

/**
 * Answers the questions about the history. A query reads each row of its time, so it ends when the app closes the
 * connection or after the [limit]. The app waits for 30 seconds. The filter of the app has one matcher for each label
 * that the user touches, so the limit of the matchers is far above it. A user has only some queries at the same time,
 * because all of them use one connection to the database.
 */
internal class HistoryRoute(
    private val store: OccurrenceStore,
    private val login: UserLogin,
    private val scopes: UserScopes,
    private val limit: Duration = 20.seconds,
) {
    private val turns = ConcurrentHashMap<Long, Semaphore>()

    fun install(application: Application) {
        application.routing {
            route(HistoryQuery.PATH) {
                install(HttpRequestLifecycle) { cancelCallOnClose = true }
                post { answer(call) }
            }
        }
    }

    private suspend fun answer(call: RoutingCall) {
        val user = login.userOrRefuse(call)
        val query = user?.let { readOrRefuse(call, HistoryQuery.serializer()) }
        if (query != null && query.matchers.size > MAX_MATCHERS) {
            fail(call, HttpStatusCode.BadRequest, "The query has more than $MAX_MATCHERS matchers")
        } else if (query != null && !query.matchers.hasSmallPatterns()) {
            fail(call, HttpStatusCode.BadRequest, "The regular expressions of the query are too large")
        } else if (query != null && !query.matchers.isPermitted()) {
            fail(call, HttpStatusCode.BadRequest, "A matcher of the query is not valid or too long")
        } else if (query != null) {
            inTurn(call, user) { find(call, query, scopes.scopeOf(user)) }
        }
    }

    private suspend fun inTurn(
        call: RoutingCall,
        user: RelayUser,
        find: suspend () -> Unit,
    ) {
        val turn = turns.computeIfAbsent(user.id) { Semaphore(QUERIES_OF_USER) }
        when {
            user.login == RelayUser.Login.SHARED -> {
                find()
            }

            turn.tryAcquire() -> {
                try {
                    find()
                } finally {
                    turn.release()
                }
            }

            else -> {
                failForNow(call, PAUSE, "This user already has $QUERIES_OF_USER queries that run")
            }
        }
    }

    private suspend fun find(
        call: RoutingCall,
        query: HistoryQuery,
        scope: AlertScope,
    ) {
        val page = withTimeoutOrNull(limit) { store.find(query, scope) }
        if (page == null) {
            fail(call, HttpStatusCode.ServiceUnavailable, "The query takes too long. Use a shorter time range.")
        } else {
            call.respondText(Json.encodeToString(page), ContentType.Application.Json)
        }
    }
}
