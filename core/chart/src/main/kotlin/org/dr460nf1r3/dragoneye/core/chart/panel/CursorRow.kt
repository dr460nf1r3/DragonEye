package org.dr460nf1r3.dragoneye.core.chart.panel

import org.dr460nf1r3.dragoneye.core.chart.data.ChartSeries
import org.dr460nf1r3.dragoneye.core.chart.data.HeatmapCell
import org.dr460nf1r3.dragoneye.core.chart.data.HeatmapModel
import org.dr460nf1r3.dragoneye.core.chart.data.HistogramModel
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineModel
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineRow
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineState
import org.dr460nf1r3.dragoneye.core.chart.data.cursorSeries
import org.dr460nf1r3.dragoneye.core.chart.data.isHiddenInTooltip
import org.dr460nf1r3.dragoneye.core.chart.data.pointAt
import org.dr460nf1r3.dragoneye.core.chart.data.pointWith
import org.dr460nf1r3.dragoneye.core.chart.data.rowAt
import org.dr460nf1r3.dragoneye.core.chart.data.shownAt
import org.dr460nf1r3.dragoneye.core.chart.data.stateAt
import org.dr460nf1r3.dragoneye.core.chart.data.textOf
import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.sampleNear
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

private const val SMALLEST_SHARE = 0.05
internal const val NO_VALUE = "\u2013"

/** One series below the chart. The [valueAt] gives its value at the cursor, or the last one without a cursor. */
internal data class CursorRow(
    val name: String,
    val valueAt: (cursor: Long?) -> CursorValue,
)

/**
 * A value can be a little beside the cursor, because the series can have different times. Without a cursor, a row has
 * the last value only if [hasLast] is true, because numbers and categories have no last one.
 */
internal fun TimeSeriesModel.cursorRows(hasLast: Boolean = true): StableList<CursorRow> {
    val distance = ((window.last - window.first) * SMALLEST_SHARE).toLong()
    return StableList(
        cursorSeries().map { series ->
            val mark = if (series.isMark) null else LegendItem(series.field.name, series.color)
            CursorRow(series.field.name) { cursor ->
                val value = if (cursor != null || hasLast) series.valueAt(cursor, distance) else CursorValue(NO_VALUE)
                value.copy(mark = mark)
            }
        },
    )
}

private fun ChartSeries.valueAt(
    cursor: Long?,
    distance: Long,
): CursorValue {
    val sample =
        if (cursor == null) samples.lastOrNull { it.value != null } else samples.sampleNear(cursor, distance)
    val shown = sample?.value?.let { field.display.show(CellValue.Number(it)) } ?: return CursorValue(NO_VALUE)
    return CursorValue(
        text = shown.text,
        point = field.pointWith(shown.text) { field.frame.rowAt(sample.time) to shown },
    )
}

internal fun TimelineModel.cursorRows(): StableList<CursorRow> =
    StableList(rows.filterNot { it.field.isHiddenInTooltip }.map { row -> CursorRow(row.field.name, row::valueAt) })

private fun TimelineRow.valueAt(cursor: Long?): CursorValue {
    val state: TimelineState? = if (cursor == null) spans.lastOrNull()?.value else stateAt(cursor)
    return CursorValue(
        text = state?.text ?: NO_VALUE,
        mark = state?.let { LegendItem(name = it.text, color = it.color, isFilled = true) },
        point = state?.run { field.pointWith(text) { field.placeAt(cursor) } },
    )
}

private fun PanelField.placeAt(cursor: Long?): Pair<Int?, DisplayText>? =
    frame.rowAt(cursor)?.let { row -> row to shownAt(row) }

/** The count of each series in the bucket at the cursor. Between two buckets there is none. */
internal fun HistogramModel.cursorRows(): StableList<CursorRow> =
    StableList(
        bars.cursorSeries().map { series ->
            val mark = LegendItem(series.field.name, series.color)
            CursorRow(series.field.name) { cursor ->
                val index = cursor?.let(buckets::indexAt)
                val count = index?.let { series.samples[it].value }
                if (count == null) {
                    CursorValue(NO_VALUE, mark)
                } else {
                    CursorValue(series.textOf(count), mark, pointAt(series.field, index))
                }
            }
        },
    )

/** The limits and the count of the cell at the cursor. Without a cursor it is the fullest one of the last column. */
internal fun HeatmapModel.cursorRows(
    names: Pair<String, String>,
    place: () -> Float?,
): StableList<CursorRow> {
    val values: List<Pair<String, (HeatmapCell) -> CursorValue>> =
        listOf(
            names.first to { cell -> CursorValue(scale.textOf(cell)) },
            names.second to { cell -> CursorValue(text = textOf(cell.count), point = pointOf(cell)) },
        )
    return StableList(
        values.map { (name, valueOf) ->
            CursorRow(name) { cursor ->
                cellAt(cursor ?: columns.last().time.last, place = cursor?.let { place() })
                    ?.let(valueOf)
                    ?: CursorValue(NO_VALUE)
            }
        },
    )
}
