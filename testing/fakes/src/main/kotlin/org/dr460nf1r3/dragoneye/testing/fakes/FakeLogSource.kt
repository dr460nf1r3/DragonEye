package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.logs.LogTail
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Instant

/** Gives the [stored] lines of the range. It does not read LogQL, so each query and each selector finds all of them. */
class FakeLogSource(
    /** The largest limit that the server permits. */
    private val maximum: Int = 5_000,
) : LogSource {
    val stored = mutableListOf<LogLine>()
    val tails = FakeTails()

    /** Each query that was sent. */
    val queries = mutableListOf<LogQuery>()

    /** Each request for labels, with the data source and the selector. */
    val labelRequests = mutableListOf<String>()
    var failure: StackError? = null

    /** The number of all requests. */
    var asked = 0
        private set

    override fun lines(
        profile: Profile,
        query: LogQuery,
    ): Flow<Outcome<LogPage>> =
        flow {
            asked++
            queries += query
            emit(failure.orElse { pageOf(query) })
        }

    override fun tail(
        profile: Profile,
        source: String,
        expression: String,
        since: Instant,
    ): Flow<LogTail> = tails.open(since) { LogTail.Lines(stored.filter { it.time >= since }) }

    /** Stores the [lines] and gives them to each open tail. */
    fun receive(vararg lines: LogLine) {
        stored += lines
        tails.send(LogTail.Lines(lines.toList()))
    }

    override suspend fun labelNames(
        profile: Profile,
        source: String,
        range: TimeRange,
        selector: String?,
    ): Outcome<List<String>> =
        failureOf("names($source, ${selector ?: "all"})").orElse {
            labelsIn(range)
                .map { it.key }
                .distinct()
                .sorted()
                .toList()
        }

    override suspend fun labelValues(
        profile: Profile,
        source: String,
        label: String,
        range: TimeRange,
        selector: String?,
    ): Outcome<List<String>> =
        failureOf("values($label, $source, ${selector ?: "all"})").orElse {
            labelsIn(range)
                .filter { it.key == label }
                .map { it.value }
                .distinct()
                .sorted()
                .toList()
        }

    private fun failureOf(request: String): StackError? {
        asked++
        labelRequests += request
        return failure
    }

    private fun pageOf(query: LogQuery): LogPage {
        val limit = query.limit.coerceAtMost(maximum)
        val sorted = linesIn(query.range).sortedByDescending { it.time }
        val isForward = query.direction == LogQuery.Direction.FORWARD
        return LogPage(if (isForward) sorted.takeLast(limit) else sorted.take(limit), limit)
    }

    private fun labelsIn(range: TimeRange) = linesIn(range).asSequence().flatMap { it.stream.labels.entries }

    private fun linesIn(range: TimeRange): List<LogLine> =
        stored.filter { it.time >= range.start && it.time < range.end }
}
