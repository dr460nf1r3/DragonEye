package org.dr460nf1r3.dragoneye.core.logs.run

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogPage
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.logs.TailEnd
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceNetwork
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogSource
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import java.time.Clock
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal val UNREACHABLE = TailEnd.Failed(StackError.Unreachable)

/** The steps of the log screen with a fake Loki. All times are virtual. */
@OptIn(ExperimentalCoroutinesApi::class)
open class LiveScene {
    val start: Instant = Instant.parse("2026-12-01T12:00:00Z")
    val source = FakeLogSource().apply { stored += listOf(line("a", at = -2_000), line("b", at = -1_000)) }
    var gate: CompletableDeferred<Unit>? = null
    val network = FakeDeviceNetwork()
    val threads = StandardTestDispatcher()
    val clock: Clock = TestTimeClock(threads.scheduler, start)
    val runs = LogRuns(SlowSource(), threads)
    val live = LiveRuns(source = SlowSource(), runs = runs, network = network, clock = clock, threads = threads)
    val state get() = live.state.value
    val texts
        get() =
            runs.result.value.answer
                ?.run { lines.map { it.line.text } }

    fun test(steps: suspend TestScope.() -> Unit) {
        runTest(threads, testBody = steps)
    }

    /** The list then has the answer to the first gap, and the next change needs no pause. */
    fun TestScope.begin(limit: Int = LogQuery.DEFAULT_LIMIT) {
        val range = TimeRange(start = start.minusSeconds(3_600), end = start)
        live.start(backgroundScope, SAMPLE_PROFILE) {
            LogQuery(source = "loki", expression = """{job="node"}""", range = range, limit = limit)
        }
        pass(250.milliseconds)
    }

    /** The connection of this moment ends, and all pauses up to 4 seconds pass. */
    fun TestScope.fail() {
        source.tails.end(UNREACHABLE)
        pass(5.seconds)
    }

    fun TestScope.pass(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    fun gaps() =
        runs.result.value.answer
            ?.run { paging.gaps.map { it.reason } }

    /** A line [at] milliseconds after the start of the test. */
    fun line(
        text: String,
        at: Int,
    ) = LogLine(time = start.plusMillis(at.toLong()), text = text, stream = LogStream(mapOf("job" to "node")))

    /** Answers no query while the [gate] is closed. */
    private inner class SlowSource : LogSource by source {
        override fun lines(
            profile: Profile,
            query: LogQuery,
        ): Flow<Outcome<LogPage>> =
            flow {
                gate?.await()
                emitAll(source.lines(profile, query))
            }
    }
}
