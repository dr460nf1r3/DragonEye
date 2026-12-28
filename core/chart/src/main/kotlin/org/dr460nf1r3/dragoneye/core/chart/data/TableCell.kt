package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint

/** One value of a table. The [color] is null if the dashboard gives the value no colour. */
internal data class TableCell(
    val display: DisplayText,
    val color: ChartColor?,
    val pills: List<Pill> = emptyList(),
    /** Null without links. */
    val point: DataPoint? = null,
) {
    internal data class Pill(
        val text: String,
        val color: ChartColor,
    )
}
