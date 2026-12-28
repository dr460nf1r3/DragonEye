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
            joined != null && field.field.column is Column.Times -> CellValue.Time(joined.timeOf(category))
            row == NO_ROW -> CellValue.Missing
            else -> field.field.column.cellAt(row)
        }
    }

    /** A negative number if the [frame] has no row for the [category]. */
    fun rowOf(
        frame: Frame,
        category: Int,
    ): Int = if (joined == null) first + category else joined.rowOf(frame, category)

    companion object {
        /** At most the [most] categories of the [fields]. If the categories are times, they are the last ones. */
        fun from(
            fields: List<PanelField>,
            isTime: Boolean,
            most: Int,
        ): CategoryRows {
            val frame = fields.first().frame
            val all = if (fields.any { it.frame !== frame }) fields.distinctTimes() else null
            val total = all?.size ?: frame.fields.maxOf { it.column.size }
            val count = minOf(a = total, b = most)
            val first = if (isTime) total - count else 0
            return CategoryRows(
                total = total,
                count = count,
                first = first,
                joined = all?.let { JoinedTimes.from(fields, times = it.drop(first).toLongArray()) },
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

internal fun List<PanelField>.distinctTimes(): List<Long> =
    filter { it.field.column is Column.Times }
        .asSequence()
        .flatMap { it.times().asSequence().filterNotNull() }
        .distinct()
        .sorted()
        .toList()

/** The times of a field, or nothing if it has no times. */
internal fun PanelField.times(): List<Long?> = (field.column as? Column.Times)?.epochMilliseconds.orEmpty()
