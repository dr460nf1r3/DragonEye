package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/**
 * One value of a table. The [color] is null if the dashboard gives the value no colour. The [course] is the series in
 * the cell, or null if there is none. A table reads many cells only for their texts, so the rest of a cell is
 * built when it is drawn.
 */
internal class TableCell(
    val display: DisplayText,
    val color: ChartColor?,
    val pills: List<Pill> = emptyList(),
    /** The tables that belong to the row. */
    val tables: List<Frame> = emptyList(),
    private val course: Frame? = null,
    links: () -> List<DataLink> = ::emptyList,
) {
    /** The samples of the series, or null if it has none. */
    val trend: List<TimedValue<Double>>? by lazy { course?.trend() }

    /** The number of values that a [trend] reads. */
    val trendSize: Int get() = course?.run { fields.sumOf { it.column.size } } ?: 0

    /** All of them lead to web pages. */
    val links: List<DataLink> by lazy(links)

    internal data class Pill(
        val text: String,
        val color: ChartColor,
    )
}
