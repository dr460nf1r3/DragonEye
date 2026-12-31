package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import kotlin.time.toJavaDuration

private val LATEST_WRITE = NOW + Duration.ofSeconds(30)

/** The watch did not get the answer to its action, and asks for data from after the end of it. */
@OptIn(ExperimentalCoroutinesApi::class)
class WatchDoubtTest {
    private val bench = WatchBench().apply { server.alerts += alert() }
    private val refresh = WatchRequest.Refresh(HOME.id, after = ACT.id)

    /** The read before the write takes the first second. */
    @Test
    fun `the refresh waits for the action, and its time is from after the write`() =
        runTest {
            val server = CompletableDeferred<Unit>()
            bench.whileReading = {
                server.await()
                bench.pass(Duration.ofSeconds(1))
            }
            backgroundScope.launch { bench.send(ACT) }
            runCurrent()
            val answer = async { bench.send(refresh) }
            runCurrent()
            assertTrue("the action still runs", answer.isActive)

            server.complete(Unit)

            val readAt = ((answer.await() as PhoneReply.Answered).answer as WatchAnswer.Refreshed).validFrom
            assertTrue("after the write", readAt!! > NOW + Duration.ofSeconds(1))
            assertEquals(1, bench.silences.saved.size)
        }

    @Test
    fun `an action that comes after the refresh does nothing`() =
        runTest {
            assertAnswer(WatchAnswer.Refreshed(NOW), bench.send(refresh))

            assertAnswer(WatchAnswer.Refused(Refusal.INVALID), bench.send(ACT))
            assertEquals(emptyList<Any>(), bench.silences.saved)
        }

    @Test
    fun `an undo that comes after the refresh does nothing`() =
        runTest {
            bench.send(ACT)
            bench.send(refresh)

            assertAnswer(WatchAnswer.TooLate, bench.send(WatchRequest.Undo(ACT.id, WatchLock.UNLOCKED)))
        }

    /** Grafana can still give the write to Alertmanager after the phone stopped to wait. */
    @Test
    fun `data from soon after a write without an end proves nothing`() =
        runTest {
            bench.silences.error = StackError.AnswerLost
            assertAnswer(WatchAnswer.Unknown, bench.send(ACT))
            assertAnswer(WatchAnswer.Refreshed(LATEST_WRITE), bench.send(refresh))
        }

    @Test
    fun `data from soon after an undo without an end proves nothing`() =
        runTest {
            bench.send(ACT)
            bench.silences.error = StackError.AnswerLost
            assertAnswer(WatchAnswer.Unknown, bench.send(WatchRequest.Undo(ACT.id, WatchLock.UNLOCKED)))

            assertAnswer(WatchAnswer.Refreshed(LATEST_WRITE), bench.send(refresh))
        }

    @Test
    fun `data from long after a write without an end shows it`() =
        runTest {
            bench.silences.error = StackError.AnswerLost
            bench.send(ACT)
            bench.pass(Duration.ofSeconds(31))

            assertAnswer(WatchAnswer.Refreshed(NOW + Duration.ofSeconds(31)), bench.send(refresh))
        }

    /** The new process only knows that there was an action. */
    @Test
    fun `an action from before a new start of the phone can still be on its way`() =
        runTest {
            bench.silences.error = StackError.AnswerLost
            bench.send(ACT)
            bench.restart()

            assertAnswer(WatchAnswer.Refreshed(LATEST_WRITE), bench.send(refresh))
        }

    /** This is what the watch uses if the phone says nothing. */
    @Test
    fun `the time without an answer of the phone is not before the one of the phone`() =
        runTest {
            val sentAt = NOW - Duration.ofMinutes(1)
            bench.silences.error = StackError.AnswerLost
            assertAnswer(WatchAnswer.Unknown, bench.send(ACT.copy(sentAt = sentAt)))
            val latest = LATEST_WRITE + REQUEST_LIMIT.toJavaDuration()

            assertTrue("${sentAt + ENDS_WITHIN}", sentAt + ENDS_WITHIN >= latest)
        }

    @Test
    fun `the phone gives no time if it cannot stop the action`() =
        runTest {
            bench.log.isBroken = true

            assertAnswer(WatchAnswer.Refreshed(validFrom = null), bench.send(refresh))
        }
}
