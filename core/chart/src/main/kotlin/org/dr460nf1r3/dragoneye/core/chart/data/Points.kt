package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.CellValue
import org.dr460nf1r3.dragoneye.core.chart.format.cells
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/** The place of a value with links. Null for a field without them, because a touch there has no use. */
internal fun PanelField.pointAt(
    row: Int?,
    cell: CellValue,
    text: String,
): DataPoint? =
    options.links?.takeIf { it.isNotEmpty() }?.let { links ->
        DataPoint(
            frame = frame,
            column = frame.fields.indexOfFirst { it === field },
            row = row,
            text = text,
            number = (cell as? CellValue.Number)?.value,
            seriesName = name,
            links = links,
        )
    }

internal fun PanelField.cellAt(row: Int): CellValue = field.column.cells().getOrElse(row) { CellValue.Missing }

/** The last row that is not later than the [time], or the last one of all without a time. */
internal fun Frame.rowAt(time: Long?): Int? =
    times()
        ?.asSequence()
        .orEmpty()
        .withIndex()
        .filter { (_, start) -> start != null && (time == null || start <= time) }
        .maxByOrNull { (_, start) -> start ?: Long.MIN_VALUE }
        ?.index
