package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** Knows which profiles have a login. The file of the surfaces has no value of the other ones. */
public fun interface SurfaceLogins {
    public suspend fun isSignedIn(profile: ProfileId): Boolean
}
