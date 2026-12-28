package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** Knows which profiles have a login. The file of the surfaces has no value of the other ones. */
public fun interface SurfaceLogins {
    /** `SignedOut` without a login, and `StorageFailed` if the phone cannot read this at the moment. */
    public suspend fun check(profile: ProfileId): Outcome<Unit>
}
