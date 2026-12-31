package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.RefusedExpressions
import org.dr460nf1r3.dragoneye.core.chart.data.isHidden
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.dashboard.logs.logsTable
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/** The [fields] of the result with the line of each row. It is only equal to itself, as its result. */
@Immutable
internal class LogRows(
    val fields: StableList<PanelField>,
    val sort: List<Sort>,
    val lines: List<LogLine?>,
) {
    val isEmpty: Boolean get() = lines.isEmpty() || fields.all { it.isHidden }
}

internal fun logRowsOf(
    panel: Panel,
    content: LogsTableContent,
    data: PanelData,
    refused: RefusedExpressions,
    region: Region,
): LogRows {
    val table = data.logsTable(content, panel.fields.defaults)
    val shown = data.copy(frames = listOfNotNull(table?.frame))
    val fields = panelFields(panel = panel, data = shown, region = region, refused = refused)
    return LogRows(fields = StableList(fields), sort = table?.sort.orEmpty(), lines = table?.lines.orEmpty())
}
