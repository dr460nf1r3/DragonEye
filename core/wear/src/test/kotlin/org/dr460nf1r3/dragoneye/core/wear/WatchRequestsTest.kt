package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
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

    @Test
    fun `a change refreshes the notifications and the watch`() =
        runTest {
            bench.alerts.alerts(HOME)
            bench.whileReading = {
                if (bench.silences.saved.isNotEmpty()) bench.server.alerts[0] = alert(state = AlertState.SILENCED)
            }

            val request = ACT.copy(action = NotificationAction.SILENCE_ONE_HOUR)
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
            assertRefused(Refusal.WATCH_LOCKED, ACT.copy(lock = WatchLock.LOCKED))
            assertRefused(Refusal.WATCH_WITHOUT_LOCK, ACT.copy(lock = WatchLock.NOT_SET_UP))

            bench.notifications.updateRules { it.copy(areWatchActionsEnabled = false) }
            assertRefused(Refusal.TURNED_OFF, ACT)

            bench.lock.setEnabled(true)
            assertRefused(Refusal.APP_LOCKED, ACT)
            assertEquals(0, currentTime)
        }

    @Test
    fun `input that the phone does not know is refused at once`() =
        runTest {
            assertRefused(Refusal.NO_PROFILE, ACT.copy(profile = ProfileId("gone")))
            assertRefused(Refusal.NO_PROFILE, WatchRequest.Refresh(ProfileId("gone")))
            assertRefused(Refusal.INVALID, ACT.copy(alert = Fingerprint("../silences")))
            val bytes = listOf("", "{}", """{"version":2,"content":{"type":"later"}}""", """{"version":3}""")
            bytes.forEach { text ->
                assertAnswer(WatchAnswer.Refused(Refusal.INVALID), bench.send(text.encodeToByteArray()))
            }
            assertEquals(0, currentTime)
        }

    @Test
    fun `a message only counts for a minute, by the clock of the phone`() =
        runTest {
            val limit = Duration.ofMinutes(1)
            listOf(NOW - limit, NOW + limit).forEachIndexed { index, sentAt ->
                assertAnswer(
                    WatchAnswer.NothingToDo(NoNeed.OVER),
                    bench.send(ACT.copy(alert = Fingerprint("00000000000000ff"), id = "$index", sentAt = sentAt)),
                )
            }

            listOf(NOW - limit, NOW + limit).forEach { edge ->
                val outside = edge + Duration.between(NOW, edge).dividedBy(60)
                assertRefused(Refusal.WRONG_TIME, ACT.copy(sentAt = outside))
            }
            assertRefused(Refusal.INVALID, ACT.copy(sentAt = null))
            assertEquals(emptyList<Any>(), bench.silences.saved)
        }

    @Test
    fun `a silence of many alerts needs the phone`() =
        runTest {
            bench.profiles.save(HOME.copy(silenceRules = SilenceRules(confirmationLimit = 0)))

            assertAnswer(WatchAnswer.ConfirmOnPhone, bench.send(ACT))

            assertEquals(emptyList<Any>(), bench.silences.saved)
            assertEquals(emptyList<Any>(), bench.queue.refreshes)
        }

    @Test
    fun `each state of an alert has its own answer`() =
        runTest {
            val answers =
                AlertState.entries.associateWith { state ->
                    bench.server.alerts[0] = alert(state = state)
                    bench.send(ACT.copy(id = state.name))
                }
            val expected =
                mapOf(
                    AlertState.ACTIVE to WatchAnswer.Silenced,
                    AlertState.UNPROCESSED to WatchAnswer.Silenced,
                    AlertState.SILENCED to WatchAnswer.NothingToDo(NoNeed.SILENCED),
                    AlertState.INHIBITED to WatchAnswer.NothingToDo(NoNeed.SUPPRESSED),
                    AlertState.MUTED to WatchAnswer.NothingToDo(NoNeed.SUPPRESSED),
                )
            assertEquals(expected.mapValues { PhoneReply.Answered(it.value) }, answers)

            bench.server.alerts.clear()
            assertAnswer(WatchAnswer.NothingToDo(NoNeed.OVER), bench.send(ACT.copy(id = "gone")))
        }

    /** Without the ID on the disk, a copy of the message could silence the alert a second time. */
    @Test
    fun `an action whose ID the phone cannot save is refused and does nothing`() =
        runTest {
            bench.log.isBroken = true
            assertRefused(Refusal.NOT_SAVED, ACT)
            assertEquals(emptyList<Any>(), bench.silences.saved)

            bench.log.isBroken = false
            assertAnswer(WatchAnswer.Silenced, bench.send(ACT))
        }

    @Test
    fun `a failure has a reason and no text of the server`() =
        runTest {
            mapOf(
                StackError.Forbidden("db-1") to WatchAnswer.Refused(Refusal.NOT_PERMITTED),
                StackError.Server(status = 500, message = "db-1") to WatchAnswer.Failed(ReadProblem.FAILED),
                StackError.SignedOut to WatchAnswer.Failed(ReadProblem.SIGNED_OUT),
            ).entries.forEachIndexed { index, (error, answer) ->
                bench.silences.error = error
                assertAnswer(answer, bench.send(ACT.copy(id = "$index")))
            }
        }

    @Test
    fun `nobody knows the end of an action that is too slow`() =
        runTest {
            bench.whileReading = { CompletableDeferred<Unit>().await() }

            assertAnswer(WatchAnswer.Unknown, bench.send(ACT))

            assertTrue("$currentTime ms", currentTime < 60_000)
            assertEquals(1, bench.queue.refreshes.size)
        }

    @Test
    fun `a refresh writes the same alerts again, because the watch shows their age`() =
        runTest {
            bench.alerts.alerts(HOME)
            bench.pass(Duration.ofMinutes(1))

            assertAnswer(WatchAnswer.Refreshed(NOW + Duration.ofMinutes(1)), bench.send(WatchRequest.Refresh(HOME.id)))

            val readAt =
                bench.item()?.run { reading.last?.readAt }
            assertEquals(NOW + Duration.ofMinutes(1), readAt)
        }

    @Test
    fun `a refresh that fails says why, and the app lock permits it`() =
        runTest {
            bench.lock.setEnabled(true)
            assertAnswer(WatchAnswer.Refreshed(NOW), bench.send(WatchRequest.Refresh(HOME.id)))

            bench.server.error = StackError.SignedOut
            assertAnswer(WatchAnswer.Failed(ReadProblem.SIGNED_OUT), bench.send(WatchRequest.Refresh(HOME.id)))
        }

    /** The watch would wait for an item that does not come. */
    @Test
    fun `a refresh whose alerts do not reach the watch is a failure`() =
        runTest {
            val failed = WatchAnswer.NotWritten
            bench.outlet.isBroken = true
            assertAnswer(failed, bench.send(WatchRequest.Refresh(HOME.id)))

            bench.outlet.isBroken = false
            bench.outlet.delay = CompletableDeferred()
            assertAnswer(failed, bench.send(WatchRequest.Refresh(HOME.id)))

            bench.outlet.delay = null
            assertAnswer(WatchAnswer.Refreshed(NOW), bench.send(WatchRequest.Refresh(HOME.id)))
        }

    @Test
    fun `a watch without any item gets the alerts of each profile`() =
        runTest {
            assertAnswer(WatchAnswer.Refreshed(), bench.send(WatchRequest.Refresh()))

            assertEquals(setOf(HOME.id, WORK.id), bench.written())
        }

    @Test
    fun `one profile that fails is the answer for all, and the others still get their alerts`() =
        runTest {
            var reads = 0
            bench.whileReading = { bench.server.error = if (++reads == 2) StackError.SignedOut else null }

            assertAnswer(WatchAnswer.Failed(ReadProblem.SIGNED_OUT), bench.send(WatchRequest.Refresh()))

            assertEquals(1, bench.details()?.run { alerts.size })
        }

    /** The item of the other profile has its reason, and nothing else tells the watch about this one. */
    @Test
    fun `alerts that do not reach the watch are the answer before the failure of another profile`() =
        runTest {
            var reads = 0
            bench.outlet.isBroken = true
            bench.whileReading = { bench.server.error = if (++reads == 1) StackError.SignedOut else null }

            assertAnswer(WatchAnswer.NotWritten, bench.send(WatchRequest.Refresh()))
        }

    @Test
    fun `a phone without any profile says so`() =
        runTest {
            val empty = WatchBench(profiles = emptyArray())

            assertAnswer(WatchAnswer.Refused(Refusal.NO_PROFILE), empty.send(WatchRequest.Refresh()))
        }

    private suspend fun assertRefused(
        refusal: Refusal,
        request: WatchRequest,
    ) {
        assertAnswer(WatchAnswer.Refused(refusal), bench.send(request))
    }
}
