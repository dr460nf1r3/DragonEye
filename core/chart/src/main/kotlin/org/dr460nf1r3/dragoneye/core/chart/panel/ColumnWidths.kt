package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look

// A measurement is slow, and nobody sees the columns behind the first ones at once.
private const val MEASURED_COLUMNS = 200
private val UNMEASURED = ColumnWidth(total = 120.dp, value = 48.dp)
private val MIN_COLUMN = 72.dp
private val MAX_COLUMN = 240.dp
private val MARK_SPACE = 16.dp
private val DRAWING_SPACE = 72.dp
private val PILL_SPACE = 20.dp
private val ROUNDING = 2.dp

/** The width of the icon of a row with its padding. */
internal val OPENER_WIDTH = 40.dp

/** The widths of the dashboard, or else the widths of the texts with an equal part of the space that is left. */
@Composable
internal fun rememberColumnWidths(
    columns: StableList<TableColumn>,
    available: Dp,
): List<ColumnWidth> {
    val density = LocalDensity.current
    val header = rememberPlotText(MaterialTheme.typography.labelLargeEmphasized)
    val body = rememberPlotText(MaterialTheme.typography.bodyMedium)
    val footers = columns.map { column -> column.footer.map { it.shownText() } }
    return remember(columns, available, density, header, body, footers) {
        val natural =
            columns.zip(footers).mapIndexed { index, (column, footer) ->
                if (index < MEASURED_COLUMNS) {
                    val title = (footer + column.name).maxOf(header::widthOf)
                    val value = body.widthOf(column.longestText())
                    with(density) { column.widthFor(title = title.toDp(), value = value.toDp()) }
                } else {
                    UNMEASURED
                }
            }
        val flexible = columns.count { it.isFlexible }.coerceAtLeast(1)
        val spare = (available - natural.fold(0.dp) { sum, width -> sum + width.total }).coerceAtLeast(0.dp) / flexible
        columns.zip(natural) { column, width ->
            if (column.isFlexible) width.copy(total = width.total + spare) else width
        }
    }
}

private val TableColumn.isFlexible: Boolean get() = width == null && !hasTables

private fun TableColumn.widthFor(
    title: Dp,
    value: Dp,
): ColumnWidth {
    val content = maxOf(a = title, b = value + look.space()) + CELL_PADDING * 2 + ROUNDING
    val natural =
        content
            .coerceIn(minimumValue = MIN_COLUMN, maximumValue = MAX_COLUMN)
            .coerceAtLeast((minWidth ?: 0).dp)
    return ColumnWidth(total = if (hasTables) OPENER_WIDTH else width?.dp ?: natural, value = value + ROUNDING)
}

private fun Look.space(): Dp =
    when (this) {
        Look.Plain, Look.Links -> 0.dp
        Look.ColoredText, is Look.ColoredBackground -> MARK_SPACE
        is Look.Gauge, is Look.Sparkline -> DRAWING_SPACE
        Look.Pill -> PILL_SPACE
    }
