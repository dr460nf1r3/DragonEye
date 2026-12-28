package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.auth.owner.GuardedProfile
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/** The active profile for one view model, with the rule of the app. */
fun ProfileStore.own(
    sessions: Sessions = FakeSessions(),
    dispatcher: CoroutineDispatcher = Dispatchers.Unconfined,
): OwnProfile = GuardedProfile(profiles = this, sessions = sessions, scope = CoroutineScope(dispatcher))

fun FakeSessions.startSession(
    profile: ProfileId,
    user: String,
) {
    setState(profile, SessionState.SignedIn(UserIdentity(user, displayName = null, email = null)))
}
