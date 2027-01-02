package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** Starts investigations in work that Android does not stop with the screen or the push message. */
public interface InvestigationQueue {
    /** Returns before the work is done. The work waits for a network. A second call for the same group replaces it. */
    public suspend fun investigate(
        profile: ProfileId,
        group: NotificationKey,
    )

    public suspend fun cancel(
        profile: ProfileId,
        group: NotificationKey,
    )
}
