package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedStream
import org.dr460nf1r3.dragoneye.core.auth.StreamEnd
import org.dr460nf1r3.dragoneye.core.auth.StreamEvent
import org.dr460nf1r3.dragoneye.core.auth.http.GrafanaServer
import org.dr460nf1r3.dragoneye.core.auth.http.SocketEnd
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then

/**
 * Has the rules of [SessionHttp] for the credential and for a late answer. Grafana checks the credential only when the
 * connection opens, so this class closes it when the user goes.
 */
internal class SessionStream(
    private val grafana: GrafanaServer,
    private val credentials: SessionCredentials,
    private val users: SessionUsers,
) : AuthenticatedStream {
    override fun open(
        profile: Profile,
        request: ApiRequest,
    ): Flow<StreamEvent> =
        channelFlow {
            val end =
                users.current(profile).then { user ->
                    val end =
                        connect(profile, request) { event ->
                            if (event == StreamEvent.Open) launch { send(goneAfter(user, profile)) }
                            send(event)
                        }
                    end.unlessLate(user, users.current(profile))
                }
            val reason =
                when (end) {
                    is Outcome.Success -> end.value
                    is Outcome.Failure -> StreamEnd.Failed(end.error)
                }
            send(StreamEvent.Ended(reason))
        }.buffer(Channel.RENDEZVOUS).transformWhile { event ->
            emit(event)
            event !is StreamEvent.Ended
        }

    private suspend fun connect(
        profile: Profile,
        request: ApiRequest,
        onEvent: suspend (StreamEvent) -> Unit,
    ): Outcome<StreamEnd> {
        val end =
            credentials.use(profile, isRefused = ::isUnauthorized) {
                grafana.stream(profile = profile, request = request, credential = it, onEvent = onEvent)
            }
        return end.then(::reasonOf)
    }

    private fun isUnauthorized(end: SocketEnd): Boolean = end is SocketEnd.Refused && end.answer.isUnauthorized

    private fun reasonOf(end: SocketEnd): Outcome<StreamEnd> =
        when (end) {
            is SocketEnd.Closed -> Outcome.Success(StreamEnd.Closed(end.code, end.reason))
            is SocketEnd.Refused -> end.answer.toResponse().then { Outcome.Success(StreamEnd.Refused(it)) }
        }

    // A phone that cannot read its logins does not know if the user is still there.
    private suspend fun goneAfter(
        user: String?,
        profile: Profile,
    ): StreamEvent {
        val next = users.watch(profile).first { it != Outcome.Success(user) }
        return StreamEvent.Ended(StreamEnd.Failed(if (next is Outcome.Failure) next.error else StackError.SignedOut))
    }
}
