package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.MEASURED_ROWS
import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

// A measurement is slow, and nobody sees the columns behind the first ones at once.
private const val MEASURED_COLUMNS = 200

// The measurement of the name and the value of a column takes longer than one value.
private const val VALUES_OF_TEXTS = 200
private val UNMEASURED = ColumnWidth(total = 120.dp, value = 48.dp)
private val MIN_COLUMN = 72.dp
private val MAX_COLUMN = 240.dp
private val MARK_SPACE = 16.dp
private val DRAWING_SPACE = 72.dp
private val PILL_SPACE = 20.dp
private val ROUNDING = 2.dp

/** The width of the icon of a row with its padding. */
internal val OPENER_WIDTH = 40.dp

/** The [columns] with the widths that their texts need. */
internal data class MeasuredColumns(
    val columns: StableList<TableColumn>,
    val widths: List<ColumnWidth>,
)

/** The widths of the dashboard, or else the widths of the texts with an equal part of the space that is left. */
internal fun MeasuredColumns.widthsIn(available: Dp): List<ColumnWidth> {
    val flexible = columns.count { it.isFlexible }.coerceAtLeast(1)
    val spare = (available - widths.fold(0.dp) { sum, width -> sum + width.total }).coerceAtLeast(0.dp) / flexible
    return columns.zip(widths) { column, width ->
        if (column.isFlexible) width.copy(total = width.total + spare) else width
    }
}

/** A table keeps the columns before until the new ones are measured. */
@Composable
internal fun rememberMeasured(columns: StableList<TableColumn>): MeasuredColumns? {
    val density = LocalDensity.current
    val header = rememberPlotText(MaterialTheme.typography.labelLargeEmphasized)
    val body = rememberPlotText(MaterialTheme.typography.bodyMedium)
    val footers = columns.map { column -> column.footer.map { it.shownText() } }
    val values = columns.take(MEASURED_COLUMNS).sumOf { minOf(a = it.cells.size, b = MEASURED_ROWS) + VALUES_OF_TEXTS }
    return rememberCalculated(values, columns, density, header, body, footers) {
        val widths =
            columns.zip(footers).mapIndexed { index, (column, footer) ->
                if (index < MEASURED_COLUMNS) {
                    val title = (footer + column.name).maxOf(header::widthOf)
                    val value = body.widthOf(column.longestText())
                    with(density) { column.widthFor(title = title.toDp(), value = value.toDp()) }
                } else {
                    UNMEASURED
                }
            }
        MeasuredColumns(columns, widths)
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
        is Look.Gauge, is Look.Sparkline -> DRAWING_SPACE + MARK_SPACE
        Look.Pill -> PILL_SPACE + MARK_SPACE
    }
