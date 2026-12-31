package org.dr460nf1r3.dragoneye.core.assistant.tool

/** A call with a checked input. The chat shows the [query] before the answer is there. */
internal data class PreparedCall(
    val query: String = "",
    val target: StepTarget? = null,
    /** Can end with a [ToolFailure]. */
    val run: suspend () -> ToolAnswer,
)
