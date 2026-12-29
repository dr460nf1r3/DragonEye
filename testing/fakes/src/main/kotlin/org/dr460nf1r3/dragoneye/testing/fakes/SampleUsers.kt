package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.model.Profile

fun signedInAs(login: String): SessionState =
    SessionState.SignedIn(UserIdentity(login, displayName = null, email = null))

/** The same user is signed in to each of the [profiles]. */
fun sessionsOf(vararg profiles: Profile): FakeSessions =
    FakeSessions().apply { profiles.forEach { setState(it.id, signedInAs("dragon")) } }
