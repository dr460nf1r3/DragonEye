package org.dr460nf1r3.dragoneye.core.diagram.trace

private const val ERROR = 2
private const val ERROR_NAME = "error"
private val STATUS_NAMES = listOf("UNSET", "OK", "ERROR")

/** One step of a trace. The first of its [references] is the span that it belongs to. */
internal data class Span(
    val id: String,
    val operation: String,
    val service: String,
    val start: Double,
    val duration: Double,
    val references: List<String> = emptyList(),
    val kind: String = "",
    val statusCode: Int? = null,
    val statusMessage: String = "",
    val library: String = "",
    val state: String = "",
    val attributes: List<Attribute> = emptyList(),
    val serviceAttributes: List<Attribute> = emptyList(),
    val events: List<SpanEvent> = emptyList(),
    val warnings: List<String> = emptyList(),
    val stackTraces: List<String> = emptyList(),
) {
    /** A span without a service only has its operation. */
    val title: String get() = if (service.isEmpty()) operation else "$service: $operation"
    val end: Double get() = start + duration

    /** The name that OpenTelemetry gives the status. */
    val statusName: String? get() = statusCode?.let(STATUS_NAMES::getOrNull)

    /**
     * Ported from public/app/features/explore/TraceView/components/TraceTimelineViewer/utils.tsx of Grafana 13.4.0
     * (Apache-2.0).
     */
    val isError: Boolean
        get() = statusCode == ERROR || attributes.any { it.name == ERROR_NAME && it.value == true.toString() }
}
