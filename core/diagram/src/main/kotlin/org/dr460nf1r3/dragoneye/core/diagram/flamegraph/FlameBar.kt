package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

/** A bar from [start] to [end] in one row. The [call] is null for a grey bar that stands for narrow calls. */
internal data class FlameBar(
    val call: Int?,
    val start: Float,
    val end: Float,
)
