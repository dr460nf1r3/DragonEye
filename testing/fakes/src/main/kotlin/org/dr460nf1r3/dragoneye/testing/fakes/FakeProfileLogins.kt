package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileLogins

/** Each profile has a login until the test adds it to [signedOut]. */
class FakeProfileLogins : ProfileLogins {
    val signedOut = mutableSetOf<ProfileId>()

    override suspend fun isSignedIn(profile: ProfileId): Boolean = profile !in signedOut
}
