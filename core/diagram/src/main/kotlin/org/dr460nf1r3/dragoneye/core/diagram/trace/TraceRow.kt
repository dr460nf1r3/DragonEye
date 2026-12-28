package org.dr460nf1r3.dragoneye.core.diagram.trace

/**
 * A [span] at its place in the list. The rows before [end] are below it, and [depth] is 0 for a span without a parent.
 */
internal data class TraceRow(
    val span: Span,
    val depth: Int,
    val childCount: Int,
    val end: Int,
)
