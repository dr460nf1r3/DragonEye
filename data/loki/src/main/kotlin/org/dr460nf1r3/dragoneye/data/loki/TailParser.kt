package org.dr460nf1r3.dragoneye.data.loki

import org.dr460nf1r3.dragoneye.core.auth.StreamEnd
import org.dr460nf1r3.dragoneye.core.auth.StreamEvent
import org.dr460nf1r3.dragoneye.core.logs.DroppedLines
import org.dr460nf1r3.dragoneye.core.logs.LogTail
import org.dr460nf1r3.dragoneye.core.logs.TailEnd
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.time.Instant

private const val BAD_REQUEST = 400
private const val INTERNAL_ERROR = 1011

// Loki answers so to a request without the header `Upgrade`, which a reverse proxy removes.
private const val WITHOUT_UPGRADE = "Bad Request"

/** Reads the messages of a live tail. */
internal object TailParser {
    fun read(event: StreamEvent): LogTail =
        when (event) {
            StreamEvent.Open -> LogTail.Open
            is StreamEvent.Message -> linesOf(event.text)
            is StreamEvent.Ended -> LogTail.Ended(endOf(event.reason))
        }

    // The exception quotes the message, which has log lines, so it must not get into the error.
    private fun linesOf(message: String): LogTail =
        try {
            val wire = tolerant.decodeFromString(WireTail.serializer(), message)
            LogTail.Lines(lines = LokiAnswerParser.linesIn(wire.streams), dropped = droppedOf(wire.dropped.orEmpty()))
        } catch (_: IllegalArgumentException) {
            LogTail.Ended(TailEnd.Failed(StackError.Malformed("The message is not the one of the Loki API")))
        }

    private fun droppedOf(entries: List<WireTail.Entry>): DroppedLines? =
        entries
            .minOfOrNull { Instant.ofEpochSecond(0, it.timestamp.toLong()) }
            ?.let { DroppedLines(count = entries.size, since = it) }

    private fun endOf(end: StreamEnd): TailEnd =
        when (end) {
            is StreamEnd.Failed -> TailEnd.Failed(end.error)
            is StreamEnd.Closed -> closingOf(end)
            is StreamEnd.Refused -> refusalOf(end.response.status, end.response.body.trim())
        }

    // Each other status is an error of the server already.
    private fun refusalOf(
        status: Int,
        body: String,
    ): TailEnd =
        if (status != BAD_REQUEST || body == WITHOUT_UPGRADE) {
            TailEnd.NoWebSocket
        } else {
            TailEnd.Failed(LokiAnswerParser.refusalOf(body))
        }

    // Loki has the same code for each reason, so only the text tells them apart.
    private fun closingOf(end: StreamEnd.Closed): TailEnd =
        when {
            "reached tail max duration limit" in end.reason -> TailEnd.TimeIsUp
            "max concurrent tail requests limit exceeded" in end.reason -> TailEnd.TooManyTails
            "only log selector is supported" in end.reason -> TailEnd.Failed(StackError.QueryFailed(end.reason))
            end.code == INTERNAL_ERROR -> TailEnd.Failed(StackError.Server(end.code, end.reason.ifBlank { null }))
            else -> TailEnd.Failed(StackError.Unreachable)
        }
}
