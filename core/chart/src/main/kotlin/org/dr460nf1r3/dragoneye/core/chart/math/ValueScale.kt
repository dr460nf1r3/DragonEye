package org.dr460nf1r3.dragoneye.core.chart.math

/** Gives each value its place on the axis: 0 is the lower end and 1 the upper one. */
internal sealed interface ValueScale {
    val bounds: Bounds

    /** Not a number if the value has no place, for example zero on a logarithmic axis. */
    fun fraction(value: Double): Double
}
