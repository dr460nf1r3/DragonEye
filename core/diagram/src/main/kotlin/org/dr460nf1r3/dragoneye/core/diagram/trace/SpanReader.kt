package org.dr460nf1r3.dragoneye.core.diagram.trace

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

internal const val ID_FIELD = "spanID"
internal const val START_FIELD = "startTime"

/**
 * Null if a row has no ID of a span.
 * Ported from public/app/features/explore/TraceView/utils/transform.ts of Grafana 13.4.0 (AGPL-3.0-only) and ported
 * from public/app/features/explore/TraceView/components/utils/service-name.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun spansOf(frame: Frame): List<Span>? {
    val columns = frame.fields.associate { it.name to it.column }
    val rows = List(columns.values.firstOrNull()?.size ?: 0) { SpanRow(columns, it) }
    return rows.map(SpanRow::span).takeUnless { spans -> spans.any { it.id.isEmpty() } }
}

private class SpanRow(
    private val columns: Map<String, Column>,
    private val row: Int,
) {
    fun span() =
        Span(
            id = text(ID_FIELD),
            operation = text("operationName"),
            service =
                listOf("serviceNamespace", "serviceName")
                    .map(::text)
                    .filter(String::isNotEmpty)
                    .joinToString("/"),
            start = number(START_FIELD) ?: 0.0,
            duration = number("duration")?.coerceAtLeast(0.0) ?: 0.0,
            references =
                listOf(text("parentSpanID")).filter(String::isNotEmpty) +
                    objects("references").map { it.text(ID_FIELD) },
            kind = text("kind"),
            statusCode = number("statusCode")?.toInt(),
            statusMessage = text("statusMessage"),
            library =
                listOf("instrumentationLibraryName", "instrumentationLibraryVersion")
                    .map(::text)
                    .filter(String::isNotEmpty)
                    .joinToString(" "),
            state = text("traceState"),
            attributes = objects("tags").attributes().distinct().sortedBy { it.name.lowercase() },
            serviceAttributes = objects("serviceTags").attributes().sortedBy { it.name.lowercase() },
            events = objects("logs").map(::eventOf),
            warnings = texts("warnings"),
            stackTraces = texts("stackTraces"),
        )

    private fun text(name: String) = columns[name]?.run { cellAt(row).plainText() }.orEmpty()

    private fun number(name: String): Double? =
        when (val column = columns[name]) {
            is Column.Times -> column.epochMilliseconds[row]?.toDouble()
            is Column.Numbers -> column.values[row]?.takeIf(Double::isFinite)
            is Column.Texts, is Column.Booleans, is Column.Nested, null -> null
        }

    private fun list(name: String): List<JsonElement> = elementsOf(text(name))

    private fun texts(name: String) = list(name).map { it.asText() }

    private fun objects(name: String) = list(name).filterIsInstance<JsonObject>()
}

private fun eventOf(log: JsonObject) =
    SpanEvent(
        name = log.text("name"),
        time = log.text("timestamp").toDoubleOrNull() ?: 0.0,
        attributes = (log["fields"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>().attributes(),
    )
