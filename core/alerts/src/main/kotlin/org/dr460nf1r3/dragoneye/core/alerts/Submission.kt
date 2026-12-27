package org.dr460nf1r3.dragoneye.core.alerts

/** The end of an attempt to save a silence. */
public sealed interface Submission {
    /** To undo the action, expire the silence with this [id]. */
    public data class Saved(
        val id: SilenceId,
    ) : Submission

    /** Nothing is saved, because the silence matches this number of [alerts]. */
    public data class NeedsConfirmation(
        val alerts: Int,
    ) : Submission
}
