package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.FieldDisplay
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.contains
import org.dr460nf1r3.dragoneye.core.chart.math.stepOf
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent.Shown

/** The [columns] go from the earliest one to the latest one. */
internal class HeatmapModel(
    val columns: List<HeatmapColumn>,
    val scale: HeatmapScale,
    /** The counts of the first and the last colour, or null if no cell is shown. */
    val range: ClosedFloatingPointRange<Double>?,
    private val shown: Shown,
    private val counts: FieldDisplay,
    private val buckets: HeatmapBucketFields?,
) {
    fun isShown(cell: HeatmapCell): Boolean = cell.count in shown

    /** The place of the count in the [range], from 0 to 1. */
    fun shareOf(cell: HeatmapCell): Float {
        val (start, end) = range?.run { start to endInclusive } ?: return 0f
        val length = if (end == start) 1.0 else end - start
        return ((cell.count - start) / length).coerceIn(minimumValue = 0.0, maximumValue = 1.0).toFloat()
    }

    fun stepOf(
        cell: HeatmapCell,
        steps: Int,
    ): Int = range?.stepOf(cell.count, steps) ?: 0

    fun columnAt(time: Long): HeatmapColumn? {
        val index = columns.binarySearchBy(time) { it.time.first }
        val before = if (index < 0) -index - 2 else index
        return columns.getOrNull(before)?.takeIf { time <= it.time.last }
    }

    /** The cell at the [place] of the vertical axis, or the fullest one of the column if the place is null. */
    fun cellAt(
        time: Long,
        place: Float?,
    ): HeatmapCell? {
        val cells = columnAt(time)?.cells
        return if (place == null) {
            cells?.maxByOrNull { it.count }
        } else {
            cells?.firstOrNull { cell -> placesOf(cell)?.contains(place.toDouble()) == true }
        }
    }

    /** The lower and the upper end of the cell in the plot. Null if the axis cannot show it. */
    fun placesOf(cell: HeatmapCell): ClosedFloatingPointRange<Double>? {
        val ends = listOf(cell.low, cell.high).map(scale::placeOf)
        val (low, high) = ends.map { if (it.isNaN()) 0.0 else it }
        return if (ends.last().isNaN()) null else minOf(a = low, b = high)..maxOf(a = low, b = high)
    }

    /** The value of the result behind the cell with its links. Null if there is none. */
    fun pointOf(cell: HeatmapCell): DataPoint? = buckets?.pointOf(cell)

    fun textOf(count: Double): String = counts.show(CellValue.Number(count)).text
}
