package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange

/** Gives the [stored] lines of the range. It does not read LogQL, so each query and each selector finds all of them. */
class FakeLogSource(
    /** The largest limit that the server permits. */
    private val maximum: Int = 5_000,
) : LogSource {
    val stored = mutableListOf<LogLine>()

    /** Each query that was sent. */
    val queries = mutableListOf<LogQuery>()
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

    override suspend fun labelNames(
        profile: Profile,
        source: String,
        range: TimeRange,
        selector: String?,
    ): Outcome<List<String>> =
        failure.also { asked++ }.orElse {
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
        failure.also { asked++ }.orElse {
            labelsIn(range)
                .filter { it.key == label }
                .map { it.value }
                .distinct()
                .sorted()
                .toList()
        }

    private fun pageOf(query: LogQuery): LogPage {
        val limit = query.limit.coerceAtMost(maximum)
        return LogPage(linesIn(query.range).sortedByDescending { it.time }.take(limit), limit)
    }

    private fun labelsIn(range: TimeRange) = linesIn(range).asSequence().flatMap { it.stream.labels.entries }

    private fun linesIn(range: TimeRange): List<LogLine> =
        stored.filter { it.time >= range.start && it.time < range.end }
}
