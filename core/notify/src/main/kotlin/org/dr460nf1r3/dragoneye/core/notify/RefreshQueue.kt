package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** Calls [AlertNotifier.refresh] in work that Android does not stop when the push service has given its message. */
public interface RefreshQueue {
    /** Returns before the work is done. The work waits for a network and tries again after a failure. */
    public suspend fun refresh(
        profile: ProfileId,
        message: PushMessage?,
    )
}
