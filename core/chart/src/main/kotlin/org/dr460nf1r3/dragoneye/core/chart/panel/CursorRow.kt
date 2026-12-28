package org.dr460nf1r3.dragoneye.core.chart.panel

import org.dr460nf1r3.dragoneye.core.chart.data.ChartSeries
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineModel
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineRow
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineState
import org.dr460nf1r3.dragoneye.core.chart.data.cellAt
import org.dr460nf1r3.dragoneye.core.chart.data.cursorSeries
import org.dr460nf1r3.dragoneye.core.chart.data.isHiddenInTooltip
import org.dr460nf1r3.dragoneye.core.chart.data.pointAt
import org.dr460nf1r3.dragoneye.core.chart.data.rowAt
import org.dr460nf1r3.dragoneye.core.chart.data.stateAt
import org.dr460nf1r3.dragoneye.core.chart.format.CellValue
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.sampleNear
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

private const val SMALLEST_SHARE = 0.05
private const val NO_VALUE = "\u2013"

/** One series below the chart. The [valueAt] gives its value at the cursor, or the last one without a cursor. */
internal data class CursorRow(
    val name: String,
    val valueAt: (cursor: Long?) -> CursorValue,
)

/** A value can be a little beside the cursor, because the series can have different times. */
internal fun TimeSeriesModel.cursorRows(): StableList<CursorRow> {
    val distance = ((window.last - window.first) * SMALLEST_SHARE).toLong()
    return StableList(
        cursorSeries().map { series ->
            val mark = LegendItem(series.field.name, series.color)
            CursorRow(series.field.name) { cursor -> series.valueAt(cursor, distance).copy(mark = mark) }
        },
    )
}

private fun ChartSeries.valueAt(
    cursor: Long?,
    distance: Long,
): CursorValue {
    val sample =
        if (cursor == null) samples.lastOrNull { it.value != null } else samples.sampleNear(cursor, distance)
    val cell = sample?.value?.let(CellValue::Number)
    val text = cell?.let { field.display.show(it).text } ?: NO_VALUE
    return CursorValue(
        text = text,
        mark = null,
        point = cell?.let { field.pointAt(row = field.frame.rowAt(sample.time), cell = it, text = text) },
    )
}

internal fun TimelineModel.cursorRows(): StableList<CursorRow> =
    StableList(rows.filterNot { it.field.isHiddenInTooltip }.map { row -> CursorRow(row.field.name, row::valueAt) })

private fun TimelineRow.valueAt(cursor: Long?): CursorValue {
    val state: TimelineState? = if (cursor == null) spans.lastOrNull()?.value else stateAt(cursor)
    return CursorValue(
        text = state?.text ?: NO_VALUE,
        mark = state?.let { LegendItem(name = it.text, color = it.color, isFilled = true) },
        point =
            field.frame.rowAt(cursor)?.takeIf { state != null }?.let { row ->
                field.pointAt(row = row, cell = field.cellAt(row), text = state?.text.orEmpty())
            },
    )
}
