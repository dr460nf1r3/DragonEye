package org.dr460nf1r3.dragoneye.login

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * Deletes the data of a profile with each sign-out, because the next user of the profile can be another one. It goes
 * before the login, so the end of the process cannot leave the data without it. It goes again after it, because an open
 * dashboard or a widget can save an answer as long as the login exists. The user can leave the screen while the app
 * waits for a server, and that must not leave this data either.
 */
internal class SessionsWithProfileData(
    private val sessions: Sessions,
    private val data: AllProfileData,
) : Sessions by sessions {
    override suspend fun signOut(profile: ProfileId) {
        data.forget(profile, ProfileEnd.SIGNED_OUT)
        try {
            sessions.signOut(profile)
        } finally {
            withContext(NonCancellable) { data.forget(profile, ProfileEnd.SIGNED_OUT) }
        }
    }
}
