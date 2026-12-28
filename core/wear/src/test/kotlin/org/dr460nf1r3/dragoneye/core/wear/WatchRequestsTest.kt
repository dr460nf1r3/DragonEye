package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.SilenceRules
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.core.notify.RefreshScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

@OptIn(ExperimentalCoroutinesApi::class)
class WatchRequestsTest {
    private val bench = WatchBench().apply { server.alerts += alert() }
    private val act =
        WatchRequest.Act(
            id = "1",
            profile = HOME.id,
            alert = DISK,
            action = NotificationAction.ACKNOWLEDGE,
            lock = WatchLock.UNLOCKED,
        )

    @Test
    fun `the phone writes only after the time for the undo`() =
        runTest {
            val reply = async { bench.send(act) }
            delay(UNDO_FOR)
            runCurrent()
            assertEquals(emptyList<Any>(), bench.silences.saved)

            assertEquals(PhoneReply.Answered(WatchAnswer.Silenced), reply.await())
            val saved = bench.silences.saved.single()
            assertTrue(saved.comment, saved.comment.startsWith("ACK!"))
        }

    @Test
    fun `an undo at the last moment changes nothing in Alertmanager`() =
        runTest {
            val reply = async { bench.send(act) }
            delay(UNDO_FOR)

            assertAnswer(WatchAnswer.TakenBack, bench.send(WatchRequest.Undo("1")))
            assertAnswer(WatchAnswer.TakenBack, reply.await())
            assertEquals(UNDO_FOR.inWholeMilliseconds, currentTime)
            assertEquals(emptyList<Any>(), bench.silences.saved)
            assertEquals(emptyList<Any>(), bench.queue.refreshes)
        }

    @Test
    fun `an undo after the change or of another action is too late`() =
        runTest {
            assertAnswer(WatchAnswer.TooLate, bench.send(WatchRequest.Undo("1")))

            val reply = async { bench.send(act) }
            runCurrent()
            assertAnswer(WatchAnswer.TooLate, bench.send(WatchRequest.Undo("2")))
            assertAnswer(WatchAnswer.Silenced, reply.await())
            assertAnswer(WatchAnswer.TooLate, bench.send(WatchRequest.Undo("1")))
        }

    @Test
    fun `a message that arrives two times writes one silence`() =
        runTest {
            val first = async { bench.send(act) }
            runCurrent()

            assertAnswer(WatchAnswer.Refused(Refusal.INVALID), bench.send(act))
            assertAnswer(WatchAnswer.Silenced, first.await())
            assertEquals(1, bench.silences.saved.size)
        }

    @Test
    fun `a change refreshes the notifications and the watch`() =
        runTest {
            bench.alerts.alerts(HOME)
            bench.whileReading = {
                if (bench.silences.saved.isNotEmpty()) bench.server.alerts[0] = alert(state = AlertState.SILENCED)
            }

            val request = act.copy(action = NotificationAction.SILENCE_ONE_HOUR)
            assertAnswer(WatchAnswer.Silenced, bench.send(request))

            assertEquals(
                Duration.ofHours(1),
                Duration.between(
                    NOW,
                    bench.silences.saved
                        .single()
                        .end,
                ),
            )
            assertEquals(listOf(HOME.id to RefreshScope.naming(emptySet())), bench.queue.refreshes)
            assertEquals(listOf(true), bench.details()?.run { alerts.map { it.isSilenced } })
        }

    @Test
    fun `the locks and the setting refuse an action at once`() =
        runTest {
            assertRefused(Refusal.WATCH_LOCKED, act.copy(lock = WatchLock.LOCKED))
            assertRefused(Refusal.WATCH_WITHOUT_LOCK, act.copy(lock = WatchLock.NOT_SET_UP))

            bench.notifications.updateRules { it.copy(areWatchActionsEnabled = false) }
            assertRefused(Refusal.TURNED_OFF, act)

            bench.lock.setEnabled(true)
            assertRefused(Refusal.APP_LOCKED, act)
            assertEquals(0, currentTime)
        }

    @Test
    fun `a lock that comes while the action waits still refuses it`() =
        runTest {
            val reply = async { bench.send(act) }
            runCurrent()

            bench.lock.setEnabled(true)

            assertAnswer(WatchAnswer.Refused(Refusal.APP_LOCKED), reply.await())
            assertEquals(emptyList<Any>(), bench.silences.saved)
        }

    @Test
    fun `input that the phone does not know is refused at once`() =
        runTest {
            assertRefused(Refusal.NO_PROFILE, act.copy(profile = ProfileId("gone")))
            assertRefused(Refusal.NO_PROFILE, WatchRequest.Refresh(ProfileId("gone")))
            assertRefused(Refusal.INVALID, act.copy(alert = Fingerprint("../silences")))
            val bytes = listOf("", "{}", """{"version":1,"content":{"type":"later"}}""", """{"version":2}""")
            bytes.forEach { text ->
                assertAnswer(WatchAnswer.Refused(Refusal.INVALID), bench.send(text.encodeToByteArray()))
            }
            assertEquals(0, currentTime)
        }

    @Test
    fun `a silence of many alerts needs the phone`() =
        runTest {
            bench.profiles.save(HOME.copy(silenceRules = SilenceRules(confirmationLimit = 0)))

            assertAnswer(WatchAnswer.ConfirmOnPhone, bench.send(act))

            assertEquals(emptyList<Any>(), bench.silences.saved)
            assertEquals(emptyList<Any>(), bench.queue.refreshes)
        }

    @Test
    fun `an alert that ended or is silenced needs no action`() =
        runTest {
            bench.server.alerts[0] = alert(state = AlertState.SILENCED)
            assertAnswer(WatchAnswer.NothingToDo, bench.send(act))

            bench.server.alerts.clear()
            assertAnswer(WatchAnswer.NothingToDo, bench.send(act))
        }

    @Test
    fun `a failure has a reason and no text of the server`() =
        runTest {
            mapOf(
                StackError.Forbidden("db-1") to WatchAnswer.Refused(Refusal.NOT_PERMITTED),
                StackError.Server(status = 502, message = "db-1") to WatchAnswer.Failed(ReadProblem.FAILED),
                StackError.SignedOut to WatchAnswer.Failed(ReadProblem.SIGNED_OUT),
            ).forEach { (error, answer) ->
                bench.silences.error = error
                assertAnswer(answer, bench.send(act))
            }
        }

    @Test
    fun `nobody knows the end of an action that is too slow`() =
        runTest {
            bench.whileReading = { CompletableDeferred<Unit>().await() }

            assertAnswer(WatchAnswer.Unknown, bench.send(act))

            assertTrue("$currentTime ms", currentTime < 60_000)
            assertEquals(1, bench.queue.refreshes.size)
        }

    @Test
    fun `a refresh writes the same alerts again, because the watch shows their age`() =
        runTest {
            bench.alerts.alerts(HOME)
            bench.pass(Duration.ofMinutes(1))

            assertAnswer(WatchAnswer.Refreshed, bench.send(WatchRequest.Refresh(HOME.id)))

            val readAt =
                bench.item()?.run { reading.last?.readAt }
            assertEquals(NOW + Duration.ofMinutes(1), readAt)
        }

    @Test
    fun `a refresh that fails says why, and the app lock permits it`() =
        runTest {
            bench.lock.setEnabled(true)
            assertAnswer(WatchAnswer.Refreshed, bench.send(WatchRequest.Refresh(HOME.id)))

            bench.server.error = StackError.SignedOut
            assertAnswer(WatchAnswer.Failed(ReadProblem.SIGNED_OUT), bench.send(WatchRequest.Refresh(HOME.id)))
        }

    private suspend fun assertRefused(
        refusal: Refusal,
        request: WatchRequest,
    ) {
        assertAnswer(WatchAnswer.Refused(refusal), bench.send(request))
    }

    private fun assertAnswer(
        answer: WatchAnswer,
        reply: PhoneReply,
    ) = assertEquals(PhoneReply.Answered(answer), reply)
}
