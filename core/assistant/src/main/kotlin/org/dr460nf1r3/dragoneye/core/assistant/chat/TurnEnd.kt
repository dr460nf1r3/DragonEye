package org.dr460nf1r3.dragoneye.core.assistant.chat

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure

/** Why an answer runs no more. */
@Serializable
public sealed interface TurnEnd {
    @Serializable
    public data object Completed : TurnEnd

    /** By the user, or by the end of the process. */
    @Serializable
    public data object Stopped : TurnEnd

    /** The question used all rounds of tools. The user can let the model continue. */
    @Serializable
    public data object LimitReached : TurnEnd

    /** The server ended the answer at a limit of its length. The user can let the model continue. */
    @Serializable
    public data object Incomplete : TurnEnd

    /** The user can try again, which repeats only the last request. */
    @Serializable
    public data class Failed(
        val failure: ModelFailure,
    ) : TurnEnd
}
