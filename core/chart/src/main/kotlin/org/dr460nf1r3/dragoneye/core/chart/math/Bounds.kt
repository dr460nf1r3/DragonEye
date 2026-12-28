package org.dr460nf1r3.dragoneye.core.chart.math

/** The lowest and the highest value of an axis. Both are finite, and [min] is below [max]. */
internal data class Bounds(
    val min: Double,
    val max: Double,
)
