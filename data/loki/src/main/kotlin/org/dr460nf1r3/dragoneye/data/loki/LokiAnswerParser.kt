package org.dr460nf1r3.dragoneye.data.loki

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.jsonIn
import java.time.Instant

/** Loki adds keys in new versions. */
internal val tolerant = Json { ignoreUnknownKeys = true }

/** Reads the answers of the HTTP API of Loki. */
internal object LokiAnswerParser {
    private const val BAD_REQUEST = 400
    private const val LINES = "streams"
    private const val TIME_AND_TEXT = 2

    /** The newest line is the first one. Loki sorts only the lines of one stream. */
    fun lines(response: ApiResponse): Outcome<List<LogLine>> =
        read(response, WireResult.serializer()) { (data) ->
            if (data.resultType == LINES) {
                Outcome.Success(linesIn(data.result))
            } else {
                Outcome.Failure(StackError.QueryFailed("The query gives samples and no log lines"))
            }
        }

    /** The lines of the [streams], the newest one first. */
    fun linesIn(streams: JsonArray): List<LogLine> = streams.flatMap(::linesOf).sortedByDescending { it.time }

    /** The names of labels or the values of a label, in the order of the alphabet. */
    fun names(response: ApiResponse): Outcome<List<String>> =
        read(response, WireNames.serializer()) { Outcome.Success(it.data.distinct().sorted()) }

    /** The values of a field in the lines, in the order of the alphabet. Loki leaves the list out if it is empty. */
    fun fieldValues(response: ApiResponse): Outcome<List<String>> =
        read(response, WireFieldValues.serializer()) { Outcome.Success(it.values.sorted()) }

    private fun linesOf(element: JsonElement): List<LogLine> {
        val wire = tolerant.decodeFromJsonElement(WireResult.Stream.serializer(), element)
        val stream = LogStream(wire.stream)
        return wire.values.map { lineOf(it, stream) }
    }

    private fun lineOf(
        values: JsonArray,
        stream: LogStream,
    ): LogLine {
        require(values.size >= TIME_AND_TEXT) { "A line has a time and a text" }
        val (time, text) = values
        val labels =
            values
                .getOrNull(TIME_AND_TEXT)
                ?.let { tolerant.decodeFromJsonElement(WireResult.Labels.serializer(), it) }
                ?: WireResult.Labels()
        return LogLine(
            time = Instant.ofEpochSecond(0, time.jsonPrimitive.content.toLong()),
            text = text.jsonPrimitive.content,
            stream = stream,
            metadata = labels.structuredMetadata,
            parsed = labels.parsed,
        )
    }

    // The exception quotes the answer, which has log lines, so it must not get into the error.
    private inline fun <W, T> read(
        response: ApiResponse,
        format: DeserializationStrategy<W>,
        convert: (W) -> Outcome<T>,
    ): Outcome<T> =
        try {
            if (response.status == BAD_REQUEST) {
                Outcome.Failure(refusalOf(response.body.trim()))
            } else {
                convert(tolerant.decodeFromString(format, response.body))
            }
        } catch (_: IllegalArgumentException) {
            Outcome.Failure(StackError.Malformed("The answer is not the one of the Loki API"))
        }

    /** Loki writes the problem of a query as plain text. Grafana writes JSON when it does not reach Loki. */
    fun refusalOf(body: String): StackError =
        when {
            body.isEmpty() -> StackError.Server(BAD_REQUEST, message = null)
            body.startsWith("{") -> StackError.Server(BAD_REQUEST, messageIn(body))
            else -> StackError.QueryFailed(body)
        }

    private fun messageIn(body: String): String? {
        val answer = jsonIn(body) as? JsonObject
        return (answer?.get("message") as? JsonPrimitive)?.contentOrNull
    }
}
