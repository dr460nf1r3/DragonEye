package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import java.time.Duration
import java.time.Instant

private const val NANOSECONDS_PER_MILLISECOND = 1_000_000
private const val FIRST_AGE = 2_123L
private const val AGE_STEP = 7_412L

/** The answer of the Loki plugin for [lines], which are texts with their time in nanoseconds. */
public fun logFrame(
    vararg lines: Pair<String, Long>,
    refId: String = "A",
    labels: String = """{"job": "node"}""",
    types: String = """{"job": "I"}""",
): Frame {
    val columns =
        mapOf(
            "labels" to Column.Texts(lines.map { labels }),
            "Time" to Column.Times(lines.map { (_, time) -> time / NANOSECONDS_PER_MILLISECOND }),
            "Line" to Column.Texts(lines.map { (text, _) -> text }),
            "tsNs" to Column.Texts(lines.map { (_, time) -> "$time" }),
            "labelTypes" to Column.Texts(lines.map { types }),
            "id" to Column.Texts(lines.map { (_, time) -> "${time}_1" }),
        )
    val fields =
        columns.map { (name, column) -> Field(name = name, labels = emptyMap(), displayName = null, column = column) }
    return Frame(refId = refId, name = null, fields = fields)
}

/** The log of a server with one line of each level and a long line, the last one two seconds before the [end]. */
public fun sampleLogs(end: Instant): PanelData {
    val lines =
        listOf(
            "info" to """msg="request completed" method=GET path=/api/dashboards/home status=200 duration=12ms""",
            "warning" to """msg="disk almost full" device=/dev/sda1 used=91%""",
            "info" to """msg="request completed" method=GET path=/api/search status=200 duration=8ms""",
            "error" to """msg="cannot write the snapshot" error="no space left on device"""",
            "critical" to """msg="shutting down" reason="storage is read-only"""",
            "debug" to """msg="cache hit" key=dashboards:42""",
            "info" to """msg="server started" address=0.0.0.0:3000 version=13.4.0""",
        )
    val frames =
        lines.mapIndexed { index, (level, text) ->
            val time = end - Duration.ofMillis(FIRST_AGE + index * AGE_STEP)
            val nanoseconds = time.toEpochMilli() * NANOSECONDS_PER_MILLISECOND
            logFrame(
                text to nanoseconds,
                labels = """{"job": "grafana", "instance": "web-1:3000", "detected_level": "$level"}""",
                types = """{"job": "I", "instance": "I", "detected_level": "S"}""",
            )
        }
    return PanelData(frames, errors = emptyMap())
}

/** The same lines in one frame, as Loki answers one query. */
public fun sampleLogFrame(end: Instant): PanelData {
    val answer = sampleLogs(end)
    val first = answer.frames.first()
    val fields =
        first.fields.mapIndexed { index, field ->
            val columns = answer.frames.map { it.fields[index].column }
            val texts = columns.filterIsInstance<Column.Texts>().flatMap { it.values }
            val times = columns.filterIsInstance<Column.Times>().flatMap { it.epochMilliseconds }
            field.copy(column = if (times.isEmpty()) Column.Texts(texts) else Column.Times(times))
        }
    return answer.copy(frames = listOf(first.copy(fields = fields)))
}
