package org.dr460nf1r3.dragoneye.core.dashboard.logs

import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.logs.LogLine

/** The [lines] belong to the rows of the [frame]. A row without a time has no line. */
public data class LogsTable(
    val frame: Frame,
    val sort: List<Sort>,
    val lines: List<LogLine?>,
)

/**
 * The columns that a logs table shows, or null for a result without log lines. The [defaults] are the options of the
 * panel for all fields.
 * Ported from public/app/plugins/panel/logstable/LogsTable.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
public fun PanelData.logsTable(
    content: LogsTableContent,
    defaults: FieldOptions,
): LogsTable? {
    val frame = frames.getOrNull(content.frame) ?: frames.firstOrNull()
    val time = frame?.timeField()
    val body = frame?.lineField()
    return if (time == null || body == null) {
        null
    } else {
        LogColumns(frame = frame, time = time, body = body, defaults = defaults).tableOf(content)
    }
}
