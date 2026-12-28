package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/** One value of a table. The [color] is null if the dashboard gives the value no colour. */
internal data class TableCell(
    val display: DisplayText,
    val color: ChartColor?,
    val pills: List<Pill> = emptyList(),
    /** The series in the cell, or null if there is none. */
    val trend: List<TimedValue<Double>>? = null,
    /** The tables that belong to the row. */
    val tables: List<Frame> = emptyList(),
    /** All of them lead to web pages. */
    val links: List<DataLink> = emptyList(),
) {
    internal data class Pill(
        val text: String,
        val color: ChartColor,
    )
}
