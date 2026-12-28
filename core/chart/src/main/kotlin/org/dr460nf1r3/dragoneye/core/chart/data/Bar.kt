package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.math.Extent
import org.dr460nf1r3.dragoneye.core.chart.math.Slot

/** One bar of a category. The [slot] is its part of the space that the category has. */
internal data class Bar(
    val series: BarSeries,
    val slot: Slot,
    val extent: Extent,
    val color: ChartColor,
    val text: String,
    /** False for a part of a stack that has another part after it. */
    val isLast: Boolean,
)
