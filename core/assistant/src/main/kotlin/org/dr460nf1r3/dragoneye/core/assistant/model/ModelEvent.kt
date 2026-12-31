package org.dr460nf1r3.dragoneye.core.assistant.model

/** What arrives during an answer. The last event is [Finished] or [Failed]. */
public sealed interface ModelEvent {
    public data class TextAdded(
        val text: String,
    ) : ModelEvent

    public data class Finished(
        val answer: ModelMessage.Answer,
        /** False if the server stopped the answer at a limit of its length. Its calls must not run then. */
        val isComplete: Boolean,
        /** Null if the server does not count. */
        val usage: TokenUsage?,
    ) : ModelEvent

    public data class Failed(
        val failure: ModelFailure,
    ) : ModelEvent
}
