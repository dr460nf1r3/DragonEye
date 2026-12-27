package org.dr460nf1r3.dragoneye.core.chart.math

internal data class LinearScale(
    override val bounds: Bounds,
) : ValueScale {
    override fun fraction(value: Double): Double = (value - bounds.min) / (bounds.max - bounds.min)
}
