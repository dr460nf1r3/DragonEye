package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds

private const val PERCENT = 100

/**
 * The highest step that starts at or below the value. The [share] is the place of the value in the range of the field.
 * A value below all steps has the first one. Ported from packages/grafana-data/src/field/thresholds.ts of Grafana
 * 13.4.0 (Apache-2.0).
 */
internal fun Thresholds.activeStep(
    value: Double,
    share: Double,
): Thresholds.Step? {
    val compared = if (mode == Thresholds.Mode.PERCENTAGE) share * PERCENT else value
    val sorted = steps.sortedBy { it.startOrLowest() }
    return sorted.lastOrNull { compared >= it.startOrLowest() } ?: sorted.firstOrNull()
}

/** The steps with values instead of percentages of the [range]. */
internal fun Thresholds.absoluteSteps(range: Bounds): List<Thresholds.Step> =
    steps
        .map { step -> step.copy(start = step.start?.let { startOf(it, range) }) }
        .sortedBy { it.startOrLowest() }

private fun Thresholds.startOf(
    start: Double,
    range: Bounds,
): Double = if (mode == Thresholds.Mode.PERCENTAGE) range.min + (range.max - range.min) * start / PERCENT else start

private fun Thresholds.Step.startOrLowest(): Double = start ?: Double.NEGATIVE_INFINITY
