package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.time.Instant

/** Calls the notifiers in work that Android does not stop when the push service has given its message. */
public interface RefreshQueue {
    /** Returns before the work is done. The work waits for a network and tries again after a failure. */
    public suspend fun refresh(
        profile: ProfileId,
        scope: RefreshScope,
    )

    /** Calls only [SilenceNotifier.refresh], for example after the user changed a silence. */
    public suspend fun refreshSilences(profile: ProfileId)

    /** Does the same at the [moment], or later if the phone sleeps. Null removes the last moment. */
    public suspend fun refreshSilencesAt(
        profile: ProfileId,
        moment: Instant?,
    )
}
