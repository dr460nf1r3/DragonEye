package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity

fun signedInAs(login: String): SessionState =
    SessionState.SignedIn(UserIdentity(login, displayName = null, email = null))
