package org.dr460nf1r3.dragoneye.core.chart.data

/** The [items] of a pie chart and the number of values that are [missing], because no screen has space for them. */
internal data class Pie(
    val items: List<PieItem>,
    val missing: Int,
)
