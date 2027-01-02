package org.dr460nf1r3.dragoneye.core.device.settings

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd

/** For data that lives only as long as the session of its user, so each end has to [delete] it. */
internal suspend fun ProfileEnd.endSession(delete: suspend () -> Outcome<Unit>): Outcome<Unit> =
    when (this) {
        ProfileEnd.DELETED, ProfileEnd.MOVED, ProfileEnd.SIGNED_OUT, ProfileEnd.SESSION_ENDED -> delete()
    }
