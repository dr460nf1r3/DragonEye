package org.dr460nf1r3.dragoneye.core.ui.markdown

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

// A longer text has several lines, so a table with a sentence in a cell stays readable.
private val WIDEST_COLUMN = 240.dp

/** Each column has the width of its widest cell. A table that is wider than the screen scrolls in itself. */
@Composable
internal fun TextTable(
    table: TextPart.Table,
    modifier: Modifier = Modifier,
) {
    val columnGap = MaterialTheme.spacing.partGap
    val rowGap = MaterialTheme.spacing.itemGap
    Layout(
        contents = listOf({ Cells(table) }, { HorizontalDivider() }),
        modifier = modifier.horizontalScroll(rememberScrollState()),
    ) { (cells, dividers), _ ->
        val size = table.header.size
        val rows = cells.map { it.measure(Constraints()) }.chunked(size)
        val widths = List(size) { column -> rows.maxOf { it[column].width } }
        val heights = rows.map { row -> row.maxOf { it.height } }
        val width = widths.sum() + columnGap.roundToPx() * (size - 1)
        val divider = dividers.first().measure(Constraints(minWidth = width, maxWidth = width))
        val gap = rowGap.roundToPx()
        val gaps = gap * (rows.size - 1).coerceAtLeast(1)
        layout(width = width, height = heights.sum() + gaps + divider.height) {
            var y = 0
            rows.forEachIndexed { index, row ->
                var x = 0
                row.forEachIndexed { column, cell ->
                    cell.placeRelative(x = x, y = y)
                    x += widths[column] + columnGap.roundToPx()
                }
                y += heights[index] + gap
                if (index == 0) {
                    divider.placeRelative(x = 0, y = y - gap / 2)
                    y += divider.height
                }
            }
        }
    }
}

@Composable
private fun Cells(table: TextPart.Table) {
    val cell = Modifier.widthIn(max = WIDEST_COLUMN)
    table.header.forEach { MarkedLine(it, cell, MaterialTheme.typography.titleSmallEmphasized) }
    table.rows.flatten().forEach { MarkedLine(it, cell, MaterialTheme.typography.bodyMedium) }
}
