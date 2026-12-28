package org.dr460nf1r3.dragoneye.core.diagram.trace

/** Something that happened during a span. The [time] is in milliseconds, as all times of a trace. */
internal data class SpanEvent(
    val name: String,
    val time: Double,
    val attributes: List<Attribute>,
)
