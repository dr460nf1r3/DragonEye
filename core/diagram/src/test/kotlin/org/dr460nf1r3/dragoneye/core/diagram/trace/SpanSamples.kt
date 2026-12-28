package org.dr460nf1r3.dragoneye.core.diagram.trace

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf

internal fun spanOf(
    id: String,
    parent: String? = null,
    start: Int = 0,
    duration: Int = 10,
    service: String = "shop",
    operation: String = id,
) = Span(
    id = id,
    operation = operation,
    service = service,
    start = start.toDouble(),
    duration = duration.toDouble(),
    references = listOfNotNull(parent),
)

private val ERROR_TAGS =
    """
    [{"key": "http.method", "value": "POST"}, {"key": "error", "value": true},
     {"key": "http.url", "value": "https://pay.example.com/v1/charge?cart=8231"}, {"key": "http.status_code", "value": 502}]
    """.trimIndent()
private val EVENTS =
    """
    [{"name": "exception", "timestamp": 1767225600238, "fields": [{"key": "exception.message", "value": "Bad gateway"}]}]
    """.trimIndent()
private val SERVICE =
    """
    [{"key": "service.version", "value": "4.2.0"}, {"key": "host.name", "value": "node-3"}]
    """.trimIndent()

// ID, parent, service, operation, start and duration
private val PURCHASE =
    """
    a||gateway|POST /checkout|0|412
    b|a|shop|checkout|12|380
    c|b|shop|load cart|20|64
    d|c|database|SELECT items|24|51.2
    e|b|stock|reserve|92|130
    f|e|stock|lock rows|98|40
    g|f|stock|wait|100|30
    h|g|stock|retry|104|20
    i|h|database|UPDATE stock|106|0.84
    j|b|payment|charge|230|150
    k|a|gateway|write log|396|10
    """.trimIndent()

/** A purchase whose payment fails. */
internal fun purchase(): Frame {
    val rows = PURCHASE.lines().map { it.split("|") }

    fun texts(column: Int) = rows.map { it[column] }

    fun <T> payment(
        value: T,
        other: T,
    ) = texts(0).map { if (it == "j") value else other }

    val starts = texts(4).map { 1_767_225_600_000 + it.toInt() }
    return Frame(
        refId = "A",
        name = "Trace",
        fields =
            listOf(
                fieldOf("traceID", rows.map { "4bf92f3577b34da6" }),
                fieldOf("spanID", texts(0)),
                fieldOf("parentSpanID", texts(1)),
                fieldOf("serviceName", texts(2)),
                fieldOf("operationName", texts(3)),
                fieldOf("startTime", *starts.toTypedArray()),
                fieldOf("duration", *texts(5).map(String::toDouble).toTypedArray()),
                fieldOf("kind", payment(value = "client", other = "server")),
                fieldOf("statusCode", *payment(value = 2, other = 0).toTypedArray()),
                fieldOf("statusMessage", payment(value = "Bad gateway", other = null)),
                fieldOf("tags", payment(value = ERROR_TAGS, other = "[]")),
                fieldOf("logs", payment(value = EVENTS, other = null)),
                fieldOf("serviceTags", rows.map { SERVICE }),
            ),
    )
}
