package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.graphics.Color
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.GaugeRange
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors

/** The colour of the threshold at the [share], or [own] without thresholds. */
internal fun ChartColors.colorAt(
    share: Float,
    ranges: List<GaugeRange>,
    own: ChartColor,
): Color = ranges.lastOrNull { it.start <= share }?.let { colorOf(it.severity) } ?: colorOf(own)

/** The colours of the thresholds that the value has passed, with their places. There are at least two of them. */
internal fun ChartColors.passedColors(
    share: Float,
    ranges: List<GaugeRange>,
    own: ChartColor,
): List<Pair<Float, Color>> {
    val passed = ranges.filter { it.start <= share }.map { it.start to colorOf(it.severity) }
    val only = passed.singleOrNull()?.second ?: colorOf(own)
    return if (passed.size < 2) listOf(0f to only, 1f to only) else passed
}
