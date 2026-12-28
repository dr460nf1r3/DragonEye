package org.dr460nf1r3.dragoneye.core.model

/** Knows which profiles have a login. Nothing outside of the app may keep a value of the other ones. */
public fun interface ProfileLogins {
    public suspend fun isSignedIn(profile: ProfileId): Boolean
}
