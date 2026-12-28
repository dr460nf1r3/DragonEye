package org.dr460nf1r3.dragoneye.core.chart.math

import kotlin.math.ln

internal data class LogScale(
    override val bounds: Bounds,
) : ValueScale {
    override fun fraction(value: Double): Double =
        if (value > 0) (ln(value) - ln(bounds.min)) / (ln(bounds.max) - ln(bounds.min)) else Double.NaN
}
