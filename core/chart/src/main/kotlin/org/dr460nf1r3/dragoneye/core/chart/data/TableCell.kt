package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText

/** One value of a table. The [color] is null if the dashboard gives the value no colour. */
internal data class TableCell(
    val display: DisplayText,
    val color: ChartColor?,
    val pills: List<Pill> = emptyList(),
) {
    internal data class Pill(
        val text: String,
        val color: ChartColor,
    )
}
