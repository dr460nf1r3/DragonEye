package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.logs.LogPaging
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogQuery.Direction
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.logs.LogTail
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.allPages
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import java.time.Duration
import java.util.UUID

private const val AGE = 60L
private const val LIMIT = 10

/** The lines of one test. They are in streams of their own, because Loki can have other lines too. */
internal class LogRun(
    private val server: LogServer,
) {
    private val id = "${UUID.randomUUID()}"
    private val start = server.now.minusSeconds(AGE)
    private val selector = """{run="$id"}"""

    /** Stores one line for each pair of a text and its nanoseconds after the start. */
    suspend fun store(
        vararg lines: Pair<String, Long>,
        app: String = "api",
    ) {
        val stream = LogStream(mapOf("run" to id, "app" to app))
        server.store(lines.map { (text, at) -> LogLine(time = start.plusNanos(at), text = text, stream = stream) })
    }

    fun range(
        from: Long = 0,
        until: Long = Duration.ofSeconds(AGE).toNanos(),
    ): TimeRange = TimeRange(start = start.plusNanos(from), end = start.plusNanos(until))

    fun lines(
        range: TimeRange = range(),
        limit: Int = LIMIT,
        direction: Direction = Direction.BACKWARD,
    ): Flow<Outcome<LogPage>> = server.source.lines(server.profile, query(range, limit, direction))

    /** Reads a tail from the [from] nanoseconds after the start of the run. */
    fun tail(from: Long): Flow<LogTail> =
        server.source.tail(
            profile = server.profile,
            source = server.uid,
            expression = selector,
            since = start.plusNanos(from),
        )

    suspend fun allPages(
        limit: Int,
        direction: Direction = Direction.BACKWARD,
    ): LogPaging = server.source.allPages(server.profile, query(range(), limit, direction))

    suspend fun labelNames(): List<String> =
        server.source.labelNames(server.profile, source = server.uid, range = range()).expectSuccess()

    suspend fun labelValues(label: String): List<String> {
        val values =
            server.source.labelValues(
                profile = server.profile,
                source = server.uid,
                label = label,
                range = range(),
                selector = selector,
            )
        return values.expectSuccess()
    }

    private fun query(
        range: TimeRange,
        limit: Int,
        direction: Direction,
    ) = LogQuery(
        source = server.uid,
        expression = selector,
        range = range,
        limit = limit,
        direction = direction,
    )

    fun placeOf(line: LogLine): Long = Duration.between(start, line.time).toNanos()
}
