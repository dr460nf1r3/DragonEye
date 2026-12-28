package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cells
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/** The times of the frame, or null if it is not a time series. */
internal fun Frame.times(): List<Long?>? =
    fields.firstNotNullOfOrNull { (it.column as? Column.Times)?.epochMilliseconds }

/** The values of the column in the order of time. A row without a time has no place on a time axis. */
internal fun PanelField.timedCells(): List<TimedValue<CellValue>> =
    frame
        .times()
        .orEmpty()
        .asSequence()
        .zip(field.column.cells().asSequence())
        .mapNotNull { (time, cell) -> time?.let { TimedValue(it, cell.takeIf { cell != CellValue.Missing }) } }
        .sortedBy { it.time }
        .toList()

/** The same with numbers. A flag is 1 or 0, and a text has no place on a value axis. */
internal fun PanelField.timedNumbers(): List<TimedValue<Double>> =
    timedCells().map { (time, cell) ->
        val number =
            when (cell) {
                is CellValue.Number -> cell.value

                is CellValue.Flag -> if (cell.isTrue) 1.0 else 0.0

                is CellValue.Text,
                is CellValue.Time,
                is CellValue.Several,
                is CellValue.Nested,
                CellValue.Missing,
                null,
                -> null
            }
        TimedValue(time, number)
    }

/** The period to draw. Without one from the dashboard it goes from the first to the last sample. */
internal fun windowOf(
    range: LongRange?,
    times: List<Long>,
): LongRange {
    val first = times.minOrNull() ?: 0
    val last = times.maxOrNull() ?: 0
    return range ?: if (first < last) first..last else first - SINGLE_SAMPLE_MARGIN..last + SINGLE_SAMPLE_MARGIN
}

private const val SINGLE_SAMPLE_MARGIN = 1_800_000L
