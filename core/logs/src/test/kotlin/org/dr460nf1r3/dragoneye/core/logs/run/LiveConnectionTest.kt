package org.dr460nf1r3.dragoneye.core.logs.run

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import org.dr460nf1r3.dragoneye.core.logs.TailEnd
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState.Phase
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class LiveConnectionTest : LiveScene() {
    @Test
    fun `a query fills the gap of a lost connection`() =
        test {
            source.tails.hasPast = false
            begin()
            source.tails.end(UNREACHABLE)
            runCurrent()
            assertEquals(Phase.CONNECTING, state.phase)
            source.stored += line("lost", at = 10)

            pass(1.seconds)

            assertEquals(listOf("lost", "b", "a"), texts)
            assertEquals(Phase.OPEN, state.phase)
        }

    /** The newest line does not prove that the list has all lines before it. */
    @Test
    fun `the gap stays open until a query filled it, also when newer lines came`() =
        test {
            source.tails.hasPast = false
            begin()
            source.tails.end(UNREACHABLE)
            source.stored += line("lost", at = 10)
            val answer = CompletableDeferred<Unit>().also { gate = it }
            pass(1.seconds)
            source.receive(line("after", at = 60_000))
            runCurrent()
            assertEquals(listOf("after", "b", "a"), texts)

            source.tails.end(UNREACHABLE)
            answer.complete(Unit)
            gate = null
            pass(2.seconds)

            assertEquals(listOf("after", "lost", "b", "a"), texts)
        }

    @Test
    fun `a late line of a slow sender is in the gap`() =
        test {
            source.tails.hasPast = false
            begin()
            source.tails.end(UNREACHABLE)
            runCurrent()
            source.stored += line("late", at = -5_000)
            pass(1.seconds)

            assertEquals(listOf("b", "a", "late"), texts)
        }

    @Test
    fun `the pauses become longer until thirty seconds, and after ten minutes the tail ends`() =
        test {
            source.tails.refusal = UNREACHABLE
            begin()
            pass(11.minutes)

            assertEquals(LiveState(end = UNREACHABLE), state)
            assertEquals("At 0, 1, 3, 7, 15 and 31 seconds, and then 19 times", 25, source.tails.starts.size)
        }

    @Test
    fun `a connection that holds starts with short pauses again, and one that closes at once does not`() =
        test {
            begin()
            repeat(4) { fail() }
            assertEquals("After 1, 2 and 4 seconds, the next pause has 8 seconds", 4, source.tails.starts.size)

            pass(8.seconds)
            pass(30.seconds)
            fail()
            assertEquals(6, source.tails.starts.size)
        }

    @Test
    fun `the end of the permitted time connects again at once and says nothing`() =
        test {
            begin()
            pass(1.minutes)
            source.tails.end(TailEnd.TimeIsUp)
            runCurrent()

            assertEquals(2, source.tails.starts.size)
            assertEquals(Phase.OPEN, state.phase)
        }

    @Test
    fun `a reason that another attempt cannot change ends the tail and keeps the lines`() =
        test {
            val reasons =
                listOf(TailEnd.TooManyTails, TailEnd.NoWebSocket) +
                    listOf(StackError.SignedOut, StackError.Forbidden(null), StackError.QueryFailed("no"))
                        .map { TailEnd.Failed(it) }
            reasons.forEach { reason ->
                begin()
                source.tails.end(reason)
                runCurrent()

                assertEquals(LiveState(end = reason), state)
                assertEquals(listOf("b", "a"), texts)
            }
        }

    @Test
    fun `without a network the tail waits for one and connects at once`() =
        test {
            begin()
            network.change(NetworkState.NONE)
            runCurrent()
            assertEquals(Phase.NO_NETWORK, state.phase)
            pass(5.minutes)
            assertEquals(1, source.tails.starts.size)

            network.change(NetworkState.CONNECTED)
            runCurrent()

            assertEquals(Phase.OPEN to 2, state.phase to source.tails.starts.size)
        }

    @Test
    fun `another network gets its own connection`() =
        test {
            begin()
            network.change(NetworkState.CONNECTED)
            pass(1.seconds)

            assertEquals(listOf(2, 1), listOf(source.tails.starts.size, source.tails.openCount))
        }

    @Test
    fun `the tail pauses five seconds after the screen is gone, and fills the gap on return`() =
        test {
            source.tails.hasPast = false
            begin()
            live.show(false)
            pass(4.seconds)
            live.show(true)
            pass(10.seconds)
            assertEquals("A short look at another app changes nothing", 1, source.tails.starts.size)

            live.show(false)
            pass(6.seconds)
            assertEquals(0, source.tails.openCount)
            source.receive(line("c", at = 16_000))
            pass(3.minutes)

            live.show(true)
            runCurrent()

            assertEquals(listOf("c", "b", "a"), texts)
            assertEquals(Phase.OPEN, state.phase)
        }
}
