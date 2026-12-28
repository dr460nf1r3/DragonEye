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
