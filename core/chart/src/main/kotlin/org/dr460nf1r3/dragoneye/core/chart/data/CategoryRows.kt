package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import java.util.IdentityHashMap

/** The place of a row that a frame does not have. */
internal const val NO_ROW = -1

/**
 * The rows of a result by category. The [total] is the number of categories in the result, which can be more than the
 * [count] that the panel can show.
 */
internal class CategoryRows private constructor(
    val total: Int,
    val count: Int,
    private val first: Int,
    private val joined: JoinedTimes?,
) {
    fun cellAt(
        field: PanelField,
        category: Int,
    ): CellValue {
        val row = rowOf(field.frame, category)
        return when {
            joined?.isKey(field) == true -> CellValue.Time(joined.timeOf(first + category))
            row == NO_ROW -> CellValue.Missing
            else -> field.field.column.cellAt(row)
        }
    }

    /** A negative number if the [frame] has no row for the [category]. */
    fun rowOf(
        frame: Frame,
        category: Int,
    ): Int = if (joined == null) first + category else joined.rowOf(frame, first + category)

    companion object {
        /** At most the [most] categories of the [fields]. If the categories are times, they are the last ones. */
        fun from(
            fields: List<PanelField>,
            isTime: Boolean,
            most: Int,
        ): CategoryRows {
            val frame = fields.first().frame
            val joined = if (fields.any { it.frame !== frame }) JoinedTimes.from(fields) else null
            val total = joined?.count ?: frame.fields.maxOf { it.column.size }
            val count = minOf(a = total, b = most)
            return CategoryRows(
                total = total,
                count = count,
                first = if (isTime) total - count else 0,
                joined = joined,
            )
        }
    }
}

/**
 * The fields that a bar chart can use. Frames with a time become one, if the first frame has a time. Otherwise the
 * chart only has the first frame.
 * Ported from prepSeries in public/app/plugins/panel/barchart/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun List<PanelField>.categoryFields(): List<PanelField> {
    val first = firstOrNull()?.frame
    val timed = IdentityHashMap<Frame, Boolean>()
    filter { it.field.column is Column.Times }.forEach { timed[it.frame] = true }
    return filter { if (first in timed) it.frame in timed else it.frame === first }
}
