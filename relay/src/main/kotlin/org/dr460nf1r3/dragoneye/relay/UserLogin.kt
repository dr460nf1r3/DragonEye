package org.dr460nf1r3.dragoneye.relay

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.routing.RoutingCall
import org.dr460nf1r3.dragoneye.core.model.Logger
import java.time.Clock

/**
 * Finds the user of a request of the app. Each path of the app begins with it, so no path can read the data of the
 * relay without a user. The [shared] token is null if the operator does not use it.
 */
internal class UserLogin(
    private val users: UserStore,
    private val shared: SharedSecret?,
    private val clock: Clock,
    private val logger: Logger,
) {
    private val requests = RequestLimit(clock)

    /** Null if the relay refuses the request, and the call then has its answer. */
    suspend fun userOrRefuse(call: RoutingCall): RelayUser? {
        val user = userOf(call.request.headers[HttpHeaders.Authorization])
        val wait = user?.let(requests::waitOf)
        return when {
            user == null -> null.also { refuse(call) }
            wait != null -> null.also { failForNow(call, wait, "This user sends too many requests") }
            else -> user.also { remember(it) }
        }
    }

    suspend fun refuse(call: RoutingCall) {
        logger.warn("Refused a request of the app, because the token is missing or wrong")
        fail(call, HttpStatusCode.Unauthorized, "This is not the token of the relay")
    }

    // The table finds a token by its hash, and the hash of a guess tells nothing about the token.
    private suspend fun userOf(header: String?): RelayUser? =
        users.shared().takeIf { shared?.accepts(header) == true }
            ?: RelayToken.inHeader(header)?.let { users.withToken(it) }

    // The time is only for the operator, so a full disk must not stop the request.
    private suspend fun remember(user: RelayUser) {
        isolated { users.sawAt(user, clock.instant()) }
    }
}
