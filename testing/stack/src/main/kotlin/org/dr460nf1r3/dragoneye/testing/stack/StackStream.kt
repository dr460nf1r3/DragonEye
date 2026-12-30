package org.dr460nf1r3.dragoneye.testing.stack

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedStream
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.StreamEvent
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The streams of the app as a Viewer. It has the connection of the app, because a proxy must forward its handshake. */
class StackStream(
    connection: CuttableConnection = CuttableConnection(),
) : AuthenticatedStream {
    private val authentication = stackAuthentication(connection)
    private val signIn = Mutex()
    private var isSignedIn = false

    override fun open(
        profile: Profile,
        request: ApiRequest,
    ): Flow<StreamEvent> =
        flow {
            val viewer = profile.copy(login = LoginMethod.ServiceAccount)
            signIn.withLock { if (!isSignedIn) signIn(viewer) }
            emitAll(authentication.stream.open(viewer, request))
        }

    private suspend fun signIn(profile: Profile) {
        val login = authentication.sessions.signInWithToken(profile, TestStack.serviceToken)
        check(login == LoginResult.SignedIn) { "Grafana refused the token: $login" }
        isSignedIn = true
    }
}
