package org.dr460nf1r3.dragoneye.core.diagram.trace

/** One property of a span, of its service or of an event. */
internal data class Attribute(
    val name: String,
    val value: String,
)
