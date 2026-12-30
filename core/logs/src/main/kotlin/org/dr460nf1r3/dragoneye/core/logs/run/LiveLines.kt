package org.dr460nf1r3.dragoneye.core.logs.run

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.logs.LogPaging
import org.dr460nf1r3.dragoneye.core.logs.LogTail
import java.time.Clock
import java.time.Duration
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds

// Each change draws the list again, and a fast log has hundreds of messages per second.
private val SHORTEST_PAUSE = 250.milliseconds

// More of them wait at the server, which counts what it drops.
private const val MAX_NEWS = 2_000_000

/** Brings the lines of a tail into the list of a run. They wait while the user does not [follow] the newest line. */
internal class LiveLines(
    private val runs: LogRuns,
    answer: LogResult.Answer,
    private val clock: Clock,
    private val threads: CoroutineDispatcher,
    private val follow: StateFlow<Boolean>,
    private val onWaiting: (Int) -> Unit,
) {
    private val number = answer.number
    private val nothing = LogPaging.forTail(answer.query)
    private val news = MutableStateFlow(News())
    private val turn = Mutex()
    private var waiting = nothing
    private val received = ArrayDeque<Pair<Instant, Int>>()

    /** The time of the newest line. Without one, the lines start at the end of the period. */
    var newest: Instant = answer.run { paging.lines.firstOrNull()?.time ?: query.range.end }
        private set

    /** Waits while the list has too many lines to show. */
    suspend fun add(tail: LogTail.Lines) {
        val new = withContext(threads) { shown()?.run { missing(tail.lines).size } ?: 0 }
        received += clock.instant() to new
        news.first { it.size < MAX_NEWS }
        news.update { it + tail }
        tail.lines.maxOfOrNull { it.time }?.let(::reach)
    }

    fun add(gap: LogPaging) {
        news.update { it + gap }
        gap.lines.firstOrNull()?.let { reach(it.time) }
    }

    /** Never returns. */
    suspend fun show(): Nothing {
        while (true) {
            news.first { !it.isEmpty }
            turn.withLock { if (follow.value) bring() else keep() }
            delay(SHORTEST_PAUSE)
        }
    }

    suspend fun release() {
        turn.withLock { bring() }
    }

    /** The lines per second since the tail opened, but at most for the last seconds. */
    fun rate(openedAt: Instant): Double {
        val now = clock.instant()
        val from = (now - RATE_PERIOD).coerceAtLeast(openedAt)
        while (received.firstOrNull()?.let { it.first < from } == true) received.removeFirst()
        val millis = Duration.between(from, now).toMillis().coerceAtLeast(1)
        return received.sumOf { it.second } * MILLIS_PER_SECOND / millis
    }

    private fun reach(time: Instant) {
        newest = newest.coerceAtLeast(time)
    }

    private fun shown(): LogPaging? =
        runs.result.value.answer
            ?.takeIf { it.number == number }
            ?.paging

    private suspend fun keep() {
        val shown = shown() ?: return
        val new = news.getAndUpdate { News() }
        waiting = withContext(threads) { new.addTo(waiting) }
        onWaiting(withContext(threads) { shown.missing(waiting.lines).size })
    }

    private suspend fun bring() {
        val new = news.getAndUpdate { News() }
        val before = waiting
        if (new.isEmpty && before === nothing) return
        runs.amend(number) { shown -> new.addTo(if (before === nothing) shown else shown.withNewer(before)) }
        waiting = nothing
        onWaiting(0)
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000.0
        val RATE_PERIOD: Duration = Duration.ofSeconds(10)
    }
}
