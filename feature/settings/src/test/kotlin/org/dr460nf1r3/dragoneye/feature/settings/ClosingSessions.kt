package org.dr460nf1r3.dragoneye.feature.settings

import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** The app closes all screens with the session, so [close] runs during a sign-out. */
internal class ClosingSessions(
    private val sessions: Sessions,
    private val close: () -> Unit,
) : Sessions by sessions {
    override suspend fun signOut(profile: ProfileId) {
        sessions.signOut(profile)
        close()
    }
}
