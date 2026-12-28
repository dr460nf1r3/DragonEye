package org.dr460nf1r3.dragoneye.core.chart.math

import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Shown

/**
 * The lowest and the highest of the [counts] that are shown, or null without one. The [min] and the [max] of the
 * dashboard replace them.
 * Ported from public/app/plugins/panel/heatmap/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun countRange(
    counts: List<Double>,
    shown: Shown,
    min: Double? = null,
    max: Double? = null,
): ClosedFloatingPointRange<Double>? {
    val visible = counts.filter { it in shown }
    return if (visible.isEmpty()) null else (min ?: visible.min())..(max ?: visible.max())
}

internal operator fun Shown.contains(count: Double): Boolean =
    above.let { it == null || count > it } && below.let { it == null || count < it }

/**
 * Which of the [steps] of a palette a [count] has. A count outside the range has the first or the last one.
 * Ported from public/app/plugins/panel/heatmap/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun ClosedFloatingPointRange<Double>.stepOf(
    count: Double,
    steps: Int,
): Int {
    val length = (endInclusive - start).let { if (it == 0.0) 1.0 else it }
    return when {
        count < start -> 0
        count > endInclusive -> steps - 1
        else -> (steps * (count - start) / length).toInt().coerceIn(0..<steps)
    }
}
