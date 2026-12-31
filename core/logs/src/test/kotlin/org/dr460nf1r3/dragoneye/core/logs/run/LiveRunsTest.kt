package org.dr460nf1r3.dragoneye.core.logs.run

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import org.dr460nf1r3.dragoneye.core.logs.DroppedLines
import org.dr460nf1r3.dragoneye.core.logs.LogCapacity
import org.dr460nf1r3.dragoneye.core.logs.LogGap
import org.dr460nf1r3.dragoneye.core.logs.LogTail
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState.Phase
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class LiveRunsTest : LiveScene() {
    @Test
    fun `the query comes first, and the tail starts at the time of its newest line`() =
        test {
            begin()
            assertEquals(LiveState(Phase.OPEN), state)
            assertEquals(listOf(start.minusSeconds(1)), source.tails.starts)

            source.receive(line("c", at = 1))
            runCurrent()

            assertEquals("The tail also sends the newest line again", listOf("c", "b", "a"), texts)
        }

    @Test
    fun `without lines, the tail starts at the end of the period`() =
        test {
            source.stored.clear()
            begin()

            assertEquals(listOf(start), source.tails.starts)
        }

    @Test
    fun `a query with an error opens no tail`() =
        test {
            source.failure = StackError.QueryFailed("parse error")
            begin()

            assertEquals(LiveState(), state)
            assertEquals(source.failure, runs.result.value.problem)
            assertEquals(emptyList<Instant>(), source.tails.starts)
        }

    @Test
    fun `a stop closes the tail and keeps the lines, also those that wait`() =
        test {
            begin()
            live.follow(false)
            source.receive(line("c", at = 1))
            runCurrent()

            live.stop()
            runCurrent()

            assertEquals(LiveState(), state)
            assertEquals(0, source.tails.openCount)
            assertEquals(listOf("c", "b", "a"), texts)
        }

    @Test
    fun `nothing stays of another profile`() =
        test {
            begin()
            live.forget()
            source.receive(line("c", at = 1))
            runCurrent()

            assertEquals(LiveState() to LogResult(), state to runs.result.value)
        }

    @Test
    fun `the list changes at most four times per second`() =
        test {
            begin()
            pass(1.seconds)
            var changes = 0
            var shown = texts
            repeat(999) { place ->
                source.receive(line("new $place", at = place))
                pass(1.milliseconds)
                if (texts != shown) changes++
                shown = texts
            }
            pass(1.seconds)

            assertEquals(4, changes)
            assertEquals(1_001, texts?.size)
        }

    @Test
    fun `lines wait while the user reads another place`() =
        test {
            begin()
            live.follow(false)
            source.receive(line("c", at = 1), line("d", at = 2))
            runCurrent()
            assertEquals(2 to listOf("b", "a"), state.waiting to texts)

            live.follow(true)
            runCurrent()

            assertEquals(0 to listOf("d", "c", "b", "a"), state.waiting to texts)
        }

    @Test
    fun `the oldest waiting lines go, and their place has a notice`() =
        test {
            begin()
            live.follow(false)
            repeat(LogCapacity.WHOLE.lines / 100 + 1) { message ->
                source.receive(*Array(100) { line("$message-$it", at = message * 100 + it) })
                pass(250.milliseconds)
            }
            assertEquals(LogCapacity.WHOLE.lines, state.waiting)

            live.follow(true)
            runCurrent()

            assertEquals(listOf(LogGap.Reason.Skipped), gaps())
        }

    @Test
    fun `dropped lines have a notice`() =
        test {
            begin()
            source.tails.send(LogTail.Lines(emptyList(), DroppedLines(count = 7, since = start)))
            runCurrent()

            assertEquals(listOf(LogGap.Reason.Dropped(7)), gaps())
        }

    @Test
    fun `the rate counts the lines of the last ten seconds, and not a repeated one`() =
        test {
            begin()
            pass(1.seconds)
            assertEquals(0.0, state.rate)
            source.receive(*Array(30) { line("$it", at = it) })
            pass(1.seconds)
            assertEquals(15.0, state.rate)
            pass(8.seconds)
            assertEquals(3.0, state.rate)
            pass(3.seconds)
            assertEquals(0.0, state.rate)
        }

    @Test
    fun `an older page and new lines can come at the same time`() =
        test {
            begin(limit = 1)
            runs.loadOlder(backgroundScope)
            source.receive(line("c", at = 1))
            runCurrent()

            assertEquals(listOf("c", "b", "a"), texts)
            assertEquals(false, runs.result.value.isLoadingOlder)
        }

    @Test
    fun `a new query continues the tail with its own lines`() =
        test {
            begin()
            begin()
            source.receive(line("c", at = 1))
            runCurrent()

            assertEquals(listOf("c", "b", "a"), texts)
            assertEquals(1, source.tails.openCount)
        }
}
