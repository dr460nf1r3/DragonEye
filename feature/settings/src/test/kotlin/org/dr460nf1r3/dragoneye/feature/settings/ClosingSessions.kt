package org.dr460nf1r3.dragoneye.feature.settings

import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** The app closes all screens and deletes the token of the relay with the session, so [close] runs in a sign-out. */
internal class ClosingSessions(
    private val sessions: Sessions,
    private val close: suspend () -> Unit,
) : Sessions by sessions {
    override suspend fun signOut(profile: ProfileId): Outcome<Unit> = sessions.signOut(profile).also { close() }

    override suspend fun <T> signOutWith(
        profile: ProfileId,
        change: suspend () -> Outcome<T>,
    ): Outcome<T> = sessions.signOutWith(profile, change).also { if (it is Outcome.Success) close() }
}
