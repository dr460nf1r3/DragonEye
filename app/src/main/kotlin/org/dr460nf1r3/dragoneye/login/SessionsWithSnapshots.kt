package org.dr460nf1r3.dragoneye.login

import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * Deletes the snapshots of a profile with each sign-out, because the next user of the profile can be another one. They
 * go before the login, so the end of the process cannot leave them without it. They go again after it, because an open
 * dashboard can write a snapshot as long as the login exists.
 */
internal class SessionsWithSnapshots(
    private val sessions: Sessions,
    private val snapshots: SnapshotStore,
) : Sessions by sessions {
    override suspend fun signOut(profile: ProfileId) {
        snapshots.deleteAll(profile)
        sessions.signOut(profile)
        snapshots.deleteAll(profile)
    }
}
