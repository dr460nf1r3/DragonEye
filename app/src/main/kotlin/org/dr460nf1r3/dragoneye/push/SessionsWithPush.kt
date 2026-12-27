package org.dr460nf1r3.dragoneye.push

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.PushRegistrar
import kotlin.time.Duration.Companion.seconds

private val LIMIT = 5.seconds

/**
 * Removes the phone from the relay before each sign-out, because the sign-out deletes the token of the relay. A relay
 * that is down does not stop the sign-out. The [scope] then still ends the registration at the push service.
 */
internal class SessionsWithPush(
    private val sessions: Sessions,
    private val profiles: ProfileStore,
    private val registrar: PushRegistrar,
    private val scope: CoroutineScope,
) : Sessions by sessions {
    override suspend fun signOut(profile: ProfileId) {
        profiles.profiles.first().find { it.id == profile }?.let { known ->
            val end = scope.launch { registrar.leave(known) }
            withTimeoutOrNull(LIMIT) { end.join() }
        }
        sessions.signOut(profile)
    }
}
