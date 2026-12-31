package org.dr460nf1r3.dragoneye.core.dashboard.logs

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import java.time.Instant

private const val NANOSECONDS = "tsNs"
private const val LABELS = "labels"
private const val LABEL_TYPES = "labelTypes"
private val NOT_THE_LINE = setOf(NANOSECONDS, LABELS, LABEL_TYPES, "id")

/**
 * The log lines of all frames, the newest first. A frame without a time or without a text has none.
 * Ported from public/app/features/logs/legacyLogsFrame.ts and logsFrame.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
public fun PanelData.logLines(): List<LogLine> =
    frames.flatMap { it.linesByRow().filterNotNull() }.sortedByDescending { it.time }

/**
 * The data source of the query that gave the [line]. A panel can have [queries] for more than one Loki. Null if it has
 * no query for lines.
 */
public fun PanelData.sourceOf(
    line: LogLine,
    queries: List<PanelLogs.Lines>,
): String? {
    val sources = queries.mapTo(mutableSetOf()) { it.source }
    val refId = if (sources.size > 1) frames.find { line in it.linesByRow(at = line.time) }?.refId else null
    return queries.find { it.refId == refId }?.source ?: sources.firstOrNull()
}

/** The plugin of Loki adds the column to each frame with lines. Another data source can say it in the type. */
internal fun Frame.hasLogLines(): Boolean = type == Frame.Type.LOG_LINES || fields.any { it.name == NANOSECONDS }

internal fun Frame.timeField(): Field? = fields.find { it.column is Column.Times }

/** The text of the lines. */
internal fun Frame.lineField(): Field? = fields.find { it.column is Column.Texts && it.name !in NOT_THE_LINE }

/** The line of each row, or null for a row without a time or with another one than [at]. */
internal fun Frame.linesByRow(at: Instant? = null): List<LogLine?> {
    val times = (timeField()?.column as? Column.Times)?.epochMilliseconds
    val line = lineField()
    return if (times == null || line == null) emptyList() else linesOf(times, line, at)
}

private fun Frame.linesOf(
    times: List<Long?>,
    line: Field,
    at: Instant?,
): List<LogLine?> {
    val nanoseconds = textsOf(NANOSECONDS)
    val labels = textsOf(LABELS)
    val types = textsOf(LABEL_TYPES)
    val reader = LineLabelsReader(line.labels)
    return times.mapIndexed { row, milliseconds ->
        val exact = nanoseconds.getOrNull(row)?.toLongOrNull()?.let { Instant.ofEpochSecond(0, it) }
        (exact ?: milliseconds?.let(Instant::ofEpochMilli))?.takeIf { at == null || it == at }?.let { time ->
            val groups = reader.read(labels = labels.getOrNull(row), types = types.getOrNull(row))
            LogLine(
                time = time,
                text = (line.column as Column.Texts).values[row].orEmpty(),
                stream = groups.stream,
                metadata = groups.metadata,
                parsed = groups.parsed,
            )
        }
    }
}

private fun Frame.textsOf(name: String): List<String?> =
    fields
        .firstNotNullOfOrNull { field -> (field.column as? Column.Texts)?.takeIf { field.name == name } }
        ?.values
        .orEmpty()
