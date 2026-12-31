package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.PanelTouch
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.RefusedExpressions
import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.rowOrder
import org.dr460nf1r3.dragoneye.core.chart.data.tableColumns
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.dashboard.logs.logsTable
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.logs.line.KeyedLine
import org.dr460nf1r3.dragoneye.core.logs.line.withKeys
import org.dr460nf1r3.dragoneye.core.logview.LogLineSheet
import org.dr460nf1r3.dragoneye.core.logview.rememberOpenLine
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import java.time.ZoneId

/** The columns with the line of each of their rows. It is only equal to itself, as the result that it comes from. */
@Immutable
private class LogRows(
    val columns: StableList<TableColumn>,
    private val lines: List<KeyedLine?>,
) {
    val isEmpty: Boolean get() = lines.isEmpty() || columns.isEmpty()

    val readable: List<KeyedLine> get() = lines.filterNotNull()

    fun lineOf(row: TableRow): KeyedLine? = lines[row.index]
}

/** A row opens the detail of its line, or else its values as in each other table. */
@Composable
internal fun LogsTablePanel(
    panel: Panel,
    content: LogsTableContent,
    data: PanelData,
    refused: RefusedExpressions,
    region: Region,
    touch: PanelTouch?,
    modifier: Modifier = Modifier,
) {
    Calculated(
        panel,
        SameObject(data),
        region,
        calculate = { logRowsOf(panel = panel, content = content, data = data, refused = refused, region = region) },
        modifier = modifier,
    ) { rows -> LogsTablePanel(rows = rows, content = content, zone = region.zone, touch = touch) }
}

@Composable
private fun LogsTablePanel(
    rows: LogRows,
    content: LogsTableContent,
    zone: ZoneId,
    touch: PanelTouch?,
    modifier: Modifier = Modifier,
) {
    val view = remember(touch) { TableView(window = null, touch = touch) { StableList(emptyList()) } }
    val line = rememberOpenLine(remember(rows) { StableList(rows.readable) })
    var row by remember { mutableStateOf<TableRow?>(null) }
    if (rows.isEmpty) {
        PanelMessage(stringResource(R.string.chart_no_lines), modifier)
    } else {
        val open = { opened: TableRow ->
            val opening = rows.lineOf(opened)
            if (!content.hasDetails) {
                row = opened
            } else if (opening != null) {
                line.show(opening)
            }
        }
        CellTable(
            columns = rows.columns,
            content = content.table,
            window = view.window,
            onOpen = open.takeIf { touch != null },
            modifier = modifier,
        )
    }
    line.line?.let {
        LogLineSheet(line = it, zone = zone, onDismiss = line::close, onShowSurrounding = touch?.onShowSurrounding)
    }
    row?.let { opened ->
        ChoiceSheet(onDismiss = { row = null }) { onClose ->
            RowDetails(row = opened, content = content.table, view = view, onClose = onClose)
        }
    }
}

private fun logRowsOf(
    panel: Panel,
    content: LogsTableContent,
    data: PanelData,
    refused: RefusedExpressions,
    region: Region,
): LogRows {
    val table = data.logsTable(content, panel.fields.defaults)
    val shown = data.copy(frames = listOfNotNull(table?.frame))
    val fields = panelFields(panel = panel, data = shown, region = region, refused = refused)
    val order = rowOrder(fields, table?.sort.orEmpty())
    val lines = order.map { row -> table?.run { lines[row] } }
    val keyed = lines.filterNotNull().withKeys().iterator()
    return LogRows(
        columns = StableList(tableColumns(fields, order)),
        lines = lines.map { line -> line?.let { keyed.next() } },
    )
}
