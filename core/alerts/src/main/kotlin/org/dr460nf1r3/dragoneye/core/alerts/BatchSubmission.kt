package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.Outcome

/**
 * The end of an attempt to save several silences. Either one question is open for all of them, or each one has its own
 * result.
 */
public sealed interface BatchSubmission {
    /** Each order has its own result, because a part of them can fail. */
    public data class Ended(
        val results: Map<SilenceOrder, Outcome<SilenceId>>,
    ) : BatchSubmission

    /** Nothing is saved. The number in the [question] is the one of all profiles. */
    public data class Waiting(
        val question: Submission.NeedsConfirmation,
    ) : BatchSubmission
}
