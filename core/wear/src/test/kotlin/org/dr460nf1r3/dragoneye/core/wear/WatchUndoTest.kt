package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.RefreshScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import kotlin.time.toJavaDuration

/** The process of the phone can end at any time, so an action that waits for its undo could get lost. */
@OptIn(ExperimentalCoroutinesApi::class)
class WatchUndoTest {
    private val bench = WatchBench().apply { server.alerts += alert() }
    private val undo = WatchRequest.Undo(id = ACT.id, lock = WatchLock.UNLOCKED)
    private val state get() =
        bench.silences.silences
            .single()
            .state

    @Test
    fun `the phone writes at once, and the answer does not wait for the refresh`() =
        runTest {
            bench.whileReading = { if (bench.silences.saved.isNotEmpty()) CompletableDeferred<Unit>().await() }
            val replies = mutableListOf<PhoneReply>()

            backgroundScope.launch { bench.answer(ACT.toBytes(), replies::add) }
            runCurrent()

            assertEquals(listOf(PhoneReply.Answered(WatchAnswer.Silenced)), replies)
            val comment =
                bench.silences.saved
                    .single()
                    .comment
            assertTrue(comment, comment.startsWith("ACK!"))
            assertEquals(0, currentTime)
        }

    @Test
    fun `an undo at the last moment ends the silence and makes the alert new again`() =
        runTest {
            bench.send(ACT)
            bench.pass(UNDO_FOR.toJavaDuration())

            assertAnswer(WatchAnswer.TakenBack, bench.send(undo))

            assertEquals(SilenceState.EXPIRED, state)
            assertEquals(HOME.id to RefreshScope.naming(setOf(DISK)), bench.queue.refreshes.last())
        }

    @Test
    fun `an undo after its time or of another action leaves the silence`() =
        runTest {
            bench.send(ACT)
            assertAnswer(WatchAnswer.TooLate, bench.send(undo.copy(id = "2")))

            bench.pass(Duration.ofMinutes(1))
            assertAnswer(WatchAnswer.TooLate, bench.send(undo))

            assertEquals(SilenceState.ACTIVE, state)
        }

    @Test
    fun `an undo that overtakes the write waits for it`() =
        runTest {
            bench.whileReading = { delay(1_000) }
            val action = async { bench.send(ACT) }
            runCurrent()

            assertAnswer(WatchAnswer.TakenBack, bench.send(undo))

            assertAnswer(WatchAnswer.Silenced, action.await())
            assertEquals(SilenceState.EXPIRED, state)
        }

    @Test
    fun `a message that arrives two times changes nothing the second time`() =
        runTest {
            bench.send(ACT)
            assertAnswer(WatchAnswer.Refused(Refusal.INVALID), bench.send(ACT))
            bench.send(undo)

            assertAnswer(WatchAnswer.Refused(Refusal.INVALID), bench.send(ACT))
            assertAnswer(WatchAnswer.TooLate, bench.send(undo))

            assertEquals(1, bench.silences.saved.size)
        }

    /** After an undo the alert is active again, so the same bytes would silence it a second time. */
    @Test
    fun `a message that arrives again later changes nothing, also after a restart`() =
        runTest {
            bench.send(ACT)
            bench.send(undo)

            bench.pass(Duration.ofSeconds(16))
            assertAnswer(WatchAnswer.Refused(Refusal.INVALID), bench.send(ACT))
            bench.restart()
            assertAnswer(WatchAnswer.Refused(Refusal.INVALID), bench.send(ACT))

            bench.pass(Duration.ofSeconds(45))
            assertAnswer(WatchAnswer.Refused(Refusal.WRONG_TIME), bench.send(ACT))
            assertEquals(1, bench.silences.saved.size)
        }

    /** The request itself starts the process of the phone, so it is older than the process. */
    @Test
    fun `an action that starts the process works`() =
        runTest {
            bench.pass(Duration.ofSeconds(2))
            bench.restart()

            assertAnswer(WatchAnswer.Silenced, bench.send(ACT))
        }

    @Test
    fun `the locks and the setting also refuse an undo, which works after the unlock`() =
        runTest {
            bench.send(ACT)

            assertRefused(Refusal.WATCH_LOCKED, undo.copy(lock = WatchLock.LOCKED))
            assertRefused(Refusal.WATCH_WITHOUT_LOCK, undo.copy(lock = WatchLock.NOT_SET_UP))
            bench.notifications.updateRules { it.copy(areWatchActionsEnabled = false) }
            assertRefused(Refusal.TURNED_OFF, undo)
            bench.lock.setEnabled(true)
            assertRefused(Refusal.APP_LOCKED, undo)
            assertEquals(SilenceState.ACTIVE, state)

            bench.lock.setEnabled(false)
            bench.notifications.updateRules { it.copy(areWatchActionsEnabled = true) }
            assertAnswer(WatchAnswer.TakenBack, bench.send(undo))
        }

    @Test
    fun `an undo without its profile is refused`() =
        runTest {
            bench.send(ACT)
            bench.profiles.delete(HOME.id)

            assertRefused(Refusal.NO_PROFILE, undo)
        }

    /** The silence can exist. A second one would be wrong, and only a refresh shows the truth. */
    @Test
    fun `a lost answer has an answer of its own and repeats nothing`() =
        runTest {
            bench.silences.areAnswersLost = true

            assertAnswer(WatchAnswer.Unknown, bench.send(ACT))

            assertEquals(1, bench.silences.saved.size)
            assertEquals(1, bench.queue.refreshes.size)
            assertAnswer(WatchAnswer.TooLate, bench.send(undo))
        }

    @Test
    fun `an undo whose answer is lost is not known and does not run again`() =
        runTest {
            bench.send(ACT)
            bench.silences.areAnswersLost = true

            assertAnswer(WatchAnswer.Unknown, bench.send(undo))

            assertEquals(2, bench.queue.refreshes.size)
            assertAnswer(WatchAnswer.TooLate, bench.send(undo))
        }

    @Test
    fun `an undo that fails says why`() =
        runTest {
            bench.send(ACT)
            bench.silences.error = StackError.Unreachable

            assertAnswer(WatchAnswer.Failed(ReadProblem.UNREACHABLE), bench.send(undo))
        }

    private suspend fun assertRefused(
        refusal: Refusal,
        request: WatchRequest,
    ) = assertAnswer(WatchAnswer.Refused(refusal), bench.send(request))
}
