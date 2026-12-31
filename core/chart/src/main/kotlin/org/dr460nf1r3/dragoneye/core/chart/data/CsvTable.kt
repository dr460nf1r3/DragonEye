package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.numberText
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import java.time.Instant
import java.time.format.DateTimeFormatter

/**
 * The lines of a CSV file with all rows of the [table] and the columns of its [fields]. A number is the one of the data
 * source, so that a spreadsheet can calculate with it, and a time has its offset. A link only has its title.
 */
internal fun csvLines(
    fields: List<PanelField>,
    table: ShownTable,
): Sequence<String> {
    val columns = fields.visible().zip(table.columns).filterNot { (_, column) -> column.hasTables }
    val header = csvLine(columns.map { (_, column) -> column.title })
    val rows =
        table.order.asSequence().mapIndexed { place, row ->
            csvLine(
                columns.map { (field, column) ->
                    if (column.look == Look.Links) column.shownText(column.cells[place]) else field.csvValue(row)
                },
            )
        }
    return sequenceOf(header) + rows
}

private fun PanelField.csvValue(row: Int): String =
    when (val cell = field.column.cellAt(row)) {
        is CellValue.Number -> {
            numberText(cell.value)
        }

        is CellValue.Nested -> {
            cell.frames
                .singleOrNull()
                ?.value
                ?.let(::numberText)
                .orEmpty()
        }

        is CellValue.Time -> {
            display.mappingOf(cell)?.text ?: timeText(cell)
        }

        is CellValue.Text -> {
            display.mappingOf(cell)?.text ?: cell.value
        }

        is CellValue.Flag, is CellValue.Several, CellValue.Missing -> {
            display.show(cell).text
        }
    }

private fun PanelField.timeText(time: CellValue.Time): String =
    DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(
        Instant.ofEpochMilli(time.epochMilliseconds).atZone(display.zone).toOffsetDateTime(),
    )
