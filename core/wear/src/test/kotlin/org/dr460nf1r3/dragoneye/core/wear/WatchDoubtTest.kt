package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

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

            val readAt = ((answer.await() as PhoneReply.Answered).answer as WatchAnswer.Refreshed).readAt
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

    @Test
    fun `the phone gives no time if it cannot stop the action`() =
        runTest {
            bench.log.isBroken = true

            assertAnswer(WatchAnswer.Refreshed(readAt = null), bench.send(refresh))
        }
}
