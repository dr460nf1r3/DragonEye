package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.data.ShownTable
import org.dr460nf1r3.dragoneye.core.chart.data.TableChoices
import org.dr460nf1r3.dragoneye.core.chart.data.shownTable
import org.dr460nf1r3.dragoneye.core.logs.line.KeyedLine
import org.dr460nf1r3.dragoneye.core.logs.line.withKeys

/** The [table] with the line of each of its rows. */
@Immutable
internal class ShownLines(
    val table: ShownTable,
    private val lines: List<KeyedLine?>,
) {
    val readable: List<KeyedLine> get() = lines.filterNotNull()

    /** Null for a row that was there before the last change. */
    fun lineOf(row: TableRow): KeyedLine? = if (row.columns === table.columns) lines[row.index] else null
}

internal fun shownLines(
    rows: LogRows,
    choices: TableChoices,
): ShownLines {
    val table = shownTable(rows.fields, rows.sort, choices)
    val lines = table.order.map(rows.lines::get)
    val keyed = lines.filterNotNull().withKeys().iterator()
    return ShownLines(table = table, lines = lines.map { line -> line?.let { keyed.next() } })
}
