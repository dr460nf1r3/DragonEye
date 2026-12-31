package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.links.resolvedLinks
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/** The value of the row as a text. A series in a cell has one number. */
internal fun PanelField.cellDisplay(row: Int): DisplayText {
    val cell = field.column.cellAt(row)
    val number =
        (cell as? CellValue.Nested)
            ?.frames
            ?.singleOrNull()
            ?.value
            ?.let(CellValue::Number)
    return display.show(if (cell is CellValue.Nested) number ?: CellValue.Missing else cell)
}

internal fun PanelField.tableCell(
    row: Int,
    look: Look,
    colored: PanelField? = null,
): TableCell {
    val cell = field.column.cellAt(row)
    val frames = (cell as? CellValue.Nested)?.frames.orEmpty()
    val text = cellDisplay(row)
    val isDrawn = look is Look.Gauge || look is Look.Sparkline
    return TableCell(
        display = text,
        color =
            when {
                colored != null && look.hasRowColor() -> colored.colorAt(row)
                isDrawn -> text.color ?: ownColor()
                else -> text.color.takeIf { look != Look.Plain }
            },
        pills = if (look == Look.Pill) pillsOf(cell) else emptyList(),
        tables = if (hasTables) frames else emptyList(),
        course = if (look is Look.Sparkline) frames.firstOrNull() else null,
        links = { pointAt(row, text)?.resolvedLinks().orEmpty() },
    )
}

private fun PanelField.colorAt(row: Int): ChartColor? = display.show(field.column.cellAt(row)).color

internal fun Look.hasRowColor() = this == Look.Plain || this == Look.ColoredText || this == Look.Links

/**
 * The first times and numbers of the frame, or null if it is not a series.
 * Ported from packages/grafana-ui/src/components/Table/TableNG/utils.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun Frame.trend(): List<TimedValue<Double>>? {
    val times = times().orEmpty()
    val numbers = fields.firstNotNullOfOrNull { it.column as? Column.Numbers }?.values.orEmpty()
    val samples =
        times.asSequence().zip(numbers.asSequence()) { time, value ->
            time?.let { TimedValue(it, value?.takeIf(Double::isFinite)) }
        }
    val course = samples.filterNotNull().sortedBy { it.time }.toList()
    return course.ifEmpty { null }
}
