package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.MEASURED_ROWS
import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

// A measurement is slow, and nobody sees the columns behind the first ones at once.
private const val MEASURED_COLUMNS = 200

// The measurement of the name and the value of a column takes longer than one value.
private const val VALUES_OF_TEXTS = 200
private val UNMEASURED = ColumnWidth(total = 120.dp, value = 48.dp)
private val MIN_COLUMN = 72.dp
private val MAX_COLUMN = 240.dp
private val SHORTEST_TEXT = 96.dp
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

/**
 * The widths of the dashboard, or else the widths of the texts with an equal part of the space that is left. If long
 * texts take the space of the other columns, they get shorter.
 */
internal fun MeasuredColumns.widthsIn(available: Dp): List<ColumnWidth> {
    val left = available - widths.map { it.total }.sum()
    return if (left < 0.dp) withoutEnds(missing = -left) else withSpare(left)
}

private fun MeasuredColumns.withSpare(left: Dp): List<ColumnWidth> {
    val spare = left / columns.count { it.isFlexible }.coerceAtLeast(1)
    return columns.zip(widths) { column, width ->
        if (column.isFlexible) width.copy(total = width.total + spare) else width
    }
}

// If the table has to scroll anyway, a shorter text has no use.
private fun MeasuredColumns.withoutEnds(missing: Dp): List<ColumnWidth> {
    val ends = columns.zip(widths) { column, width -> (width.total - column.shortest()).coerceAtLeast(0.dp) }
    val share = missing / ends.sum().coerceAtLeast(1.dp)
    return if (share > 1f) widths else widths.zip(ends) { width, end -> width.copy(total = width.total - end * share) }
}

internal fun List<Dp>.sum(): Dp = fold(0.dp) { sum, length -> sum + length }

private fun TableColumn.shortest(): Dp =
    if (kind == TableColumn.Kind.TEXTS && isFlexible && look.isOnlyText()) {
        maxOf(a = SHORTEST_TEXT, b = (minWidth ?: 0).dp)
    } else {
        Dp.Infinity
    }

private fun Look.isOnlyText() = this == Look.Plain || this == Look.ColoredText || this is Look.ColoredBackground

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
                    val name = header.widthOf(column.name)
                    val title = footer.maxOfOrNull(header::widthOf) ?: 0f
                    val value = body.widthOf(column.longestText())
                    with(density) {
                        column.widthFor(
                            title = maxOf(a = name.toDp() + column.arrowSpace, b = title.toDp()),
                            value = value.toDp(),
                        )
                    }
                } else {
                    UNMEASURED
                }
            }
        MeasuredColumns(columns, widths)
    }
}

private val TableColumn.arrowSpace: Dp get() = if (sorting == null) 0.dp else ARROW_SPACE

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
