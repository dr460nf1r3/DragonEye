package org.dr460nf1r3.dragoneye.core.chart.math

import java.math.BigDecimal
import java.math.RoundingMode

private const val MAX_DECIMALS = 6

/**
 * The decimals that tell the ticks apart, or null if the step is a whole number.
 * Ported from packages/grafana-ui/src/components/uPlot/config/UPlotAxisBuilder.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun ValueAxis.stepDecimals(): Int? {
    val step = ticks.zipWithNext { lower, upper -> clean(upper - lower) }.minOrNull() ?: 0.0
    val rounded =
        BigDecimal((if (step.isFinite()) step else 0.0).toString()).setScale(MAX_DECIMALS, RoundingMode.HALF_UP)
    val decimals = rounded.stripTrailingZeros().scale()
    return if (decimals > 0) decimals else null
}
