package org.dr460nf1r3.dragoneye.core.auth

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** What the app does around the removal of a login. No server is asked before it is complete. */
public fun interface SessionEnding {
    /** Must call the [removal] and give its result. */
    public suspend fun end(
        profile: ProfileId,
        removal: suspend () -> Outcome<Unit>,
    ): Outcome<Unit>
}
