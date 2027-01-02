package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

@Serializable
public sealed interface InvestigationState {
    /** False if the notification has no line for it. */
    public val isVisible: Boolean
        get() = this != Waiting

    /** True if the work is over. */
    public val isResult: Boolean
        get() = this is Judged || this is Failed

    /** The work waits for Android, for example for a network. The user does not see this state. */
    @Serializable
    public data object Waiting : InvestigationState

    @Serializable
    public data class Running(
        /** The process can end without a word, so nobody must believe this state for longer than the time limit. */
        @Serializable(InstantSerializer::class)
        val since: Instant,
    ) : InvestigationState

    @Serializable
    public data class Judged(
        val verdict: Verdict,
        @Serializable(InstantSerializer::class)
        val at: Instant,
    ) : InvestigationState

    @Serializable
    public data class Failed(
        val problem: InvestigationProblem,
    ) : InvestigationState
}
