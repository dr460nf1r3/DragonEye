package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn
import org.dr460nf1r3.dragoneye.core.chart.data.tableColumns
import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Coloring
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

private const val MEASURED_ROWS = 50
private val MIN_COLUMN = 72.dp
private val MAX_COLUMN = 240.dp
private val CELL_PADDING = 8.dp
private val MARK_SPACE = 16.dp

/** Shows one frame at a time, as Grafana does. The names of the frames are above the table if there are more. */
@Composable
internal fun TablePanel(
    fields: StableList<PanelField>,
    content: PanelContent.Table,
    modifier: Modifier = Modifier,
) {
    val frames = remember(fields) { fields.map { it.frame }.distinctBy(System::identityHashCode) }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val frame = frames.getOrNull(selected) ?: frames.firstOrNull()
    val columns =
        remember(fields, frame, content) {
            StableList(frame?.let { tableColumns(fields, it, content.sort) }.orEmpty())
        }
    Column(modifier = modifier) {
        if (frames.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                frames.forEachIndexed { index, choice ->
                    FilterChip(
                        selected = choice === frame,
                        onClick = { selected = index },
                        label = { Text(choice.name ?: choice.refId) },
                    )
                }
            }
        }
        if (columns.all { it.cells.isEmpty() }) {
            PanelMessage(stringResource(R.string.chart_no_data), Modifier.weight(1f))
        } else {
            CellTable(columns, content.hasHeader, Modifier.weight(1f))
        }
    }
}

@Composable
private fun CellTable(
    columns: StableList<TableColumn>,
    hasHeader: Boolean,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        val natural = rememberColumnWidths(columns)
        val spare = (maxWidth - natural.fold(0.dp, Dp::plus)).coerceAtLeast(0.dp) / columns.size
        val widths = natural.map { it + spare }
        Column(Modifier.horizontalScroll(rememberScrollState())) {
            if (hasHeader) {
                Row {
                    columns.zip(widths).forEach { (column, width) ->
                        Text(
                            text = column.name,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            textAlign = if (column.isNumeric) TextAlign.End else TextAlign.Start,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(width).padding(CELL_PADDING),
                        )
                    }
                }
                HorizontalDivider(Modifier.width(widths.fold(0.dp, Dp::plus)))
            }
            LazyColumn {
                items(columns.maxOf { it.cells.size }) { row ->
                    Row {
                        columns.zip(widths).forEach { (column, width) ->
                            Cell(column.cells[row], column, Modifier.width(width))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Cell(
    cell: DisplayText,
    column: TableColumn,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    val severity = cell.severity?.takeIf { column.coloring != Coloring.NONE }
    val meaning = severity?.let { ChartColor.Meaning(it) }
    val isFilled = meaning != null && column.coloring == Coloring.BACKGROUND
    val (container, onContainer) = colors.containerOf(meaning ?: ChartColor.Slot(0))
    val color =
        when {
            isFilled -> onContainer
            severity != null -> colors.colorOf(severity)
            else -> colors.text
        }
    val filled =
        Modifier
            .padding(1.dp)
            .clip(MaterialTheme.shapes.small)
            .background(container)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp, if (column.isNumeric) Alignment.End else Alignment.Start),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.then(if (isFilled) filled else Modifier).padding(CELL_PADDING),
    ) {
        severity?.let { SeverityIcon(it, color = color) }
        Text(
            text = cell.text,
            color = color,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// All rows need the same widths, but a list only knows the rows that are visible.
@Composable
private fun rememberColumnWidths(columns: StableList<TableColumn>): List<Dp> {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val header = MaterialTheme.typography.labelLargeEmphasized
    val body = MaterialTheme.typography.bodyMedium
    return remember(columns, density, header, body) {
        columns.map { column ->
            val longest =
                column.cells
                    .take(MEASURED_ROWS)
                    .maxByOrNull { it.text.length }
                    ?.text
                    .orEmpty()
            val pixels =
                maxOf(
                    a = measurer.measure(column.name, header).size.width,
                    b = measurer.measure(longest, body).size.width,
                )
            val mark = if (column.coloring == Coloring.NONE) 0.dp else MARK_SPACE
            (
                with(density) {
                    pixels.toDp()
                } + CELL_PADDING * 2 + mark + 2.dp
            ).coerceIn(minimumValue = MIN_COLUMN, maximumValue = MAX_COLUMN)
        }
    }
}
