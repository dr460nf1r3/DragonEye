package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

private const val MEASURED_ROWS = 50
private val MIN_COLUMN = 72.dp
private val MAX_COLUMN = 240.dp
private val MARK_SPACE = 16.dp
private val BAR_SPACE = 72.dp
private val PILL_SPACE = 20.dp
private val ROUNDING = 2.dp

/** The widths of the dashboard, or else the widths of the texts with an equal part of the space that is left. */
@Composable
internal fun rememberColumnWidths(
    columns: StableList<TableColumn>,
    available: Dp,
): List<Dp> {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val header = MaterialTheme.typography.labelLargeEmphasized
    val body = MaterialTheme.typography.bodyMedium
    val footers = columns.map { column -> column.footer.map { it.shownText() } }
    return remember(columns, available, density, header, body, footers) {
        val texts = TextWidths(measurer, density)
        val natural =
            columns.zip(footers).map { (column, footer) ->
                val title = (footer + column.name).maxOf { texts.widthOf(it, header) }
                val value = texts.widthOf(column.longestText(), body) + column.look.space()
                column.width?.dp ?: column.naturalWidth(maxOf(a = title, b = value))
            }
        val flexible = columns.count { it.width == null }.coerceAtLeast(1)
        val spare = (available - natural.fold(0.dp, Dp::plus)).coerceAtLeast(0.dp) / flexible
        columns.zip(natural) { column, width -> if (column.width == null) width + spare else width }
    }
}

private fun TableColumn.naturalWidth(content: Dp): Dp =
    (content + CELL_PADDING * 2 + ROUNDING)
        .coerceIn(minimumValue = MIN_COLUMN, maximumValue = MAX_COLUMN)
        .coerceAtLeast((minWidth ?: 0).dp)

private class TextWidths(
    private val measurer: TextMeasurer,
    private val density: Density,
) {
    fun widthOf(
        text: String,
        style: TextStyle,
    ): Dp {
        val width = measurer.measure(text, style).size.width
        return with(density) { width.toDp() }
    }
}

// A list only knows the rows that are visible, but all rows need the same widths.
private fun TableColumn.longestText(): String =
    cells
        .take(MEASURED_ROWS)
        .map { it.display.text }
        .maxByOrNull(String::length)
        .orEmpty()

private fun Look.space(): Dp =
    when (this) {
        Look.Plain -> 0.dp
        Look.ColoredText, is Look.ColoredBackground -> MARK_SPACE
        is Look.Gauge -> BAR_SPACE
        Look.Pill -> PILL_SPACE
    }
