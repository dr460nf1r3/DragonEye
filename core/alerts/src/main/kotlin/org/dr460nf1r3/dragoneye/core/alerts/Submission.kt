package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.UnlockResult

/** The end of an attempt to save a silence. */
public sealed interface Submission {
    /** To undo the action, expire the silence with this [id]. */
    public data class Saved(
        val id: SilenceId,
    ) : Submission

    /** Nothing is saved, because the silence matches this number of [alerts]. */
    public data class NeedsConfirmation(
        val alerts: Int,
        /** Why the last confirmation did not count. Null before the first one. */
        val refusal: UnlockResult.Refused? = null,
    ) : Submission
}
