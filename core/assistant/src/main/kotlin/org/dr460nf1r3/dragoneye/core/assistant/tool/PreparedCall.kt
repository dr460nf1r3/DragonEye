package org.dr460nf1r3.dragoneye.core.assistant.tool

/** A call with a checked input. The chat shows the [query] before the answer is there. */
internal data class PreparedCall(
    val query: String = "",
    val target: StepTarget? = null,
    /** The name of the data source. Only for a query that can write, which the chat shows with its whole text. */
    val source: String? = null,
    /** Can end with a [ToolFailure]. */
    val run: suspend () -> ToolAnswer,
)
