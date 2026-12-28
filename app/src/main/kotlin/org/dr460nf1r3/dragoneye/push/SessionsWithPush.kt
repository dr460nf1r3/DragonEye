package org.dr460nf1r3.dragoneye.push

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/** Removes the phone from the relay before each sign-out, because the sign-out deletes the token of the relay. */
internal class SessionsWithPush(
    private val sessions: Sessions,
    private val profiles: ProfileStore,
    private val exit: RelayExit,
) : Sessions by sessions {
    override suspend fun signOut(profile: ProfileId): Outcome<Unit> {
        profiles.profiles
            .first()
            .find { it.id == profile }
            ?.let { exit.leave(it) }
        return sessions.signOut(profile)
    }
}
