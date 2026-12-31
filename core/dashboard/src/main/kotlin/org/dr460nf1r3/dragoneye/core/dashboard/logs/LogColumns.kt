package org.dr460nf1r3.dragoneye.core.dashboard.logs

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort
import org.dr460nf1r3.dragoneye.core.logs.line.label
import org.dr460nf1r3.dragoneye.core.model.visibleStart

// The options have this name for the text of a line, because each data source has another name for its column.
private const val BODY = "___LOG_LINE_BODY___"
private val LEVELS = listOf("detected_level", "level")
private val LINE_BREAK = Regex("\r\n|\n|\r")

/**
 * The columns of a frame with log lines, and a column for each label that the panel shows.
 * Ported from public/app/plugins/panel/logstable/hooks/useOrganizeFields.tsx, options/getDisplayedFields.ts and
 * fields/logs.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class LogColumns(
    private val frame: Frame,
    private val time: Field,
    private val body: Field,
    private val defaults: FieldOptions,
) {
    private val lines = frame.linesByRow()
    private val level = LEVELS.find { name -> lines.any { !it?.label(name).isNullOrEmpty() } }

    /** The time is always there for the order of the rows. It is hidden if the panel does not show it. */
    fun tableOf(content: LogsTableContent): LogsTable {
        val names = content.columns.ifEmpty { listOfNotNull(time.name, level, BODY) }
        val shown = names.mapTo(mutableSetOf()) { if (it == BODY) body.name else it }.mapNotNull(::fieldOf)
        val hidden = time.copy(options = time.options.copy(visibility = FieldVisibility(isHidden = true)))
        val isTimeShown = shown.any { it.name == time.name }
        return LogsTable(
            frame = frame.copy(fields = if (isTimeShown) shown else shown + hidden),
            sort = content.table.sort.ifEmpty { listOf(Sort(time.name, isDescending = content.isNewestFirst)) },
            lines = lines,
        )
    }

    private fun fieldOf(name: String): Field? {
        val field = if (name == body.name) startOfLines() else frame.fields.find { it.name == name } ?: labelOf(name)
        return if (name == level) field?.withLevelColors(defaults) else field
    }

    private fun startOfLines(): Field {
        val isWrapped = defaults.cell?.isWrapped == true
        val texts =
            (body.column as Column.Texts).values.map { text ->
                val start = visibleStart(text.orEmpty())
                if (isWrapped) start else start.replace(LINE_BREAK, " ")
            }
        return body.copy(column = Column.Texts(texts))
    }

    private fun labelOf(name: String): Field? {
        val values = lines.map { it?.label(name) }
        return if (values.all { it == null }) {
            null
        } else {
            Field(name = name, labels = emptyMap(), displayName = null, column = Column.Texts(values))
        }
    }
}
