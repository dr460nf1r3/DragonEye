package org.dr460nf1r3.dragoneye.push

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/**
 * Removes the phone from the relay before each sign-out, because the sign-out deletes the token of the relay. Until
 * then, the phone must not register with this token again. A change that fails has no sign-out, so [renew] registers
 * the phone again.
 */
internal class SessionsWithPush(
    private val sessions: Sessions,
    private val profiles: ProfileStore,
    private val exit: RelayExit,
    private val renew: () -> Unit,
) : Sessions by sessions {
    override suspend fun signOut(profile: ProfileId): Outcome<Unit> = leaving(profile) { sessions.signOut(profile) }

    override suspend fun <T> signOutWith(
        profile: ProfileId,
        change: suspend () -> Outcome<T>,
    ): Outcome<T> =
        leaving(profile) {
            sessions.signOutWith(profile, change).also { if (it is Outcome.Failure) renew() }
        }

    private suspend fun <T> leaving(
        profile: ProfileId,
        signOut: suspend () -> Outcome<T>,
    ): Outcome<T> =
        exit.pauseDuring {
            profiles.profiles
                .first()
                .find { it.id == profile }
                ?.let { exit.leave(it) }
            signOut()
        }
}
