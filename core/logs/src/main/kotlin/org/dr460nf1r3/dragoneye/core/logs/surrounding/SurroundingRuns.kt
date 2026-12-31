package org.dr460nf1r3.dragoneye.core.logs.surrounding

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.logs.LogCapacity
import org.dr460nf1r3.dragoneye.core.logs.LogPaging
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogQuery.Direction
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.logs.related.selectorFor
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingResult.End
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.then
import java.time.Clock
import java.time.Duration

/** Loads the lines around one line of a stream. Call it from one thread. */
public class SurroundingRuns(
    private val source: LogSource,
    private val clock: Clock,
    /** For the work with all lines, as in `LogRuns`. */
    private val threads: CoroutineDispatcher = Dispatchers.Default,
) {
    private val current = MutableStateFlow(SurroundingResult())
    private val turn = Mutex()
    private var opened: Opened? = null
    public val result: StateFlow<SurroundingResult> = current.asStateFlow()

    /** Asks for the lines next to the [place]. The lines of another place go. */
    public fun open(
        scope: CoroutineScope,
        profile: Profile,
        place: LinePlace,
    ) {
        forget()
        val next = Opened(profile, place)
        opened = next
        next.jobs += scope.launch { current.value = next.firstLines() }
    }

    /** Continues the list at one of its ends, unless it has all lines there or a request runs. */
    public fun load(
        scope: CoroutineScope,
        direction: Direction,
    ) {
        val paging = current.value.lines?.pagingOf(direction)
        if (paging?.next == null || current.value.endOf(direction).isLoading) return
        current.update { it.with(direction, End(isLoading = true)) }
        opened?.run { jobs += scope.launch { load(paging, direction) } }
    }

    private suspend fun Opened.load(
        paging: LogPaging,
        direction: Direction,
    ) {
        when (val longer = nextOf(paging)) {
            is Outcome.Success -> show(direction, longer.value)
            is Outcome.Failure -> current.update { it.with(direction, End(problem = longer.error)) }
        }
    }

    public fun forget() {
        opened?.run { jobs.forEach(Job::cancel) }
        opened = null
        current.value = SurroundingResult()
    }

    // The two ends can have their answers at the same time.
    private suspend fun show(
        direction: Direction,
        paging: LogPaging,
    ) {
        turn.withLock {
            val lines = current.value.lines ?: return
            val longer = withContext(threads) { lines.with(direction, paging) }
            current.update { it.copy(lines = longer).with(direction, End()) }
        }
    }

    private suspend fun Opened.firstLines(): SurroundingResult {
        val matchers = place.labels.map { (name, value) -> LabelMatcher(name, value) }
        val nearby = TimeRange(start = place.time - NEARBY, end = place.time + NEARBY)
        return when (
            val selector =
                source.selectorFor(
                    matchers = matchers,
                    profile = profile,
                    source = place.source,
                    range = nearby,
                )
        ) {
            is Outcome.Failure -> SurroundingResult(problem = selector.error)
            is Outcome.Success -> selector.value?.let { firstLines(it) } ?: SurroundingResult(isWithoutStream = true)
        }
    }

    private suspend fun Opened.firstLines(selector: String): SurroundingResult =
        coroutineScope {
            val latest = place.time + REACH
            val now = clock.instant() + CLOCK_DIFFERENCE
            val seam = place.time.plusNanos(1)
            val end = now.coerceIn(minimumValue = seam.plusNanos(1), maximumValue = latest)
            val newerRange = TimeRange(start = seam, end = end)
            val empty = pagingOf(selector, newerRange, Direction.FORWARD)
            val newer = async { nextOf(empty) }
            val olderRange = TimeRange(start = place.time - REACH, end = seam)
            val older =
                nextOf(pagingOf(selector, olderRange, Direction.BACKWARD)).then { paging ->
                    withOpenLine(
                        SurroundingLines(
                            place = place,
                            selector = selector,
                            newer = empty,
                            older = paging,
                            isUntilNow = now < latest,
                        ),
                    )
                }
            when (older) {
                is Outcome.Success -> {
                    older.value.withFirst(newer.await())
                }

                is Outcome.Failure -> {
                    newer.cancel()
                    SurroundingResult(problem = older.error)
                }
            }
        }

    // The open line is there in both cases, so an error of the newer lines is only at their end.
    private suspend fun SurroundingLines.withFirst(newer: Outcome<LogPaging>): SurroundingResult =
        when (newer) {
            is Outcome.Success -> SurroundingResult(withContext(threads) { with(Direction.FORWARD, newer.value) })
            is Outcome.Failure -> SurroundingResult(lines = this, newer = End(problem = newer.error))
        }

    // One time can have more lines than a page, and the open line is then on a later one.
    private suspend fun Opened.withOpenLine(first: SurroundingLines): Outcome<SurroundingLines> {
        var lines = first
        while (lines.isOpenLineBehind) {
            when (val older = nextOf(lines.older)) {
                is Outcome.Success -> lines = withContext(threads) { lines.with(Direction.BACKWARD, older.value) }
                is Outcome.Failure -> return older
            }
        }
        return Outcome.Success(lines)
    }

    private fun Opened.pagingOf(
        selector: String,
        range: TimeRange,
        direction: Direction,
    ) = LogPaging(
        LogQuery(
            source = place.source,
            expression = selector,
            range = range,
            limit = PAGE,
            direction = direction,
        ),
        LogCapacity.HALF,
    )

    private suspend fun Opened.nextOf(paging: LogPaging): Outcome<LogPaging> {
        val next = paging.next ?: return Outcome.Success(paging)
        return source.lines(profile, next).first().then { page ->
            Outcome.Success(withContext(threads) { paging.with(page) })
        }
    }

    private data class Opened(
        val profile: Profile,
        val place: LinePlace,
    ) {
        val jobs = mutableListOf<Job>()
    }

    public companion object {
        /** How far the list can go in each direction. Loki refuses a range that is too long, by default 30 days. */
        public val REACH: Duration = Duration.ofDays(7)

        /** The lines of one request at each end. */
        public const val PAGE: Int = 100

        // Loki reads the names of its labels for a period.
        private val NEARBY: Duration = Duration.ofHours(1)

        // The clock of the phone can be behind the one of the server.
        private val CLOCK_DIFFERENCE: Duration = Duration.ofMinutes(5)
    }
}
