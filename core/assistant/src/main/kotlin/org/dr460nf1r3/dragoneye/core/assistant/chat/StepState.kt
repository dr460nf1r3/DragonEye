package org.dr460nf1r3.dragoneye.core.assistant.chat

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize

@Serializable
public sealed interface StepState {
    @Serializable
    public data object Running : StepState

    @Serializable
    public data class Loaded(
        val size: ResultSize,
    ) : StepState

    /** The tool made a suggestion, which the turn has. */
    @Serializable
    public data class Suggested(
        val id: SuggestionId,
    ) : StepState

    /** The model got the English [message], and it can have words of a server. */
    @Serializable
    public data class Failed(
        val message: String,
    ) : StepState

    /** The user stopped the answer before the result was there. */
    @Serializable
    public data object Stopped : StepState
}
