package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent

internal const val LOGS_TABLE = "logstable"

/** The options of a table are options of a logs table too. */
internal fun logsTableOf(options: JsonObject): LogsTableContent =
    LogsTableContent(
        columns = options.texts("displayedFields"),
        table = tableOf(options),
        isNewestFirst = options.isNewestFirst(),
        hasDetails = options.hasLogDetails(),
        frame = options.whole("frameIndex")?.takeIf { it >= 0 } ?: 0,
    )

/** A logs table has the switch for wrapped text in its own options, and the one of the fields wins over it. */
internal fun FieldOptions.withWrappedLines(panel: JsonObject): FieldOptions {
    val style = cell ?: CellStyle()
    val isWrapped = panel.text("type") == LOGS_TABLE && panel.group("options").flag("wrapText") == true
    return if (isWrapped && style.isWrapped == null) copy(cell = style.copy(isWrapped = true)) else this
}
