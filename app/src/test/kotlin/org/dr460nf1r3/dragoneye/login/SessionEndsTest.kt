package org.dr460nf1r3.dragoneye.login

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications
import org.dr460nf1r3.dragoneye.core.notify.SilencePlan
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.withRun
import org.dr460nf1r3.dragoneye.push.DISK
import org.dr460nf1r3.dragoneye.push.DRAGON
import org.dr460nf1r3.dragoneye.push.HOME
import org.dr460nf1r3.dragoneye.push.KeptBench
import org.dr460nf1r3.dragoneye.push.PushBench
import org.dr460nf1r3.dragoneye.testing.fakes.snapshot
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/** The server can end a session, and then nobody touches _Sign out_. */
@OptIn(ExperimentalCoroutinesApi::class)
class SessionEndsTest {
    private val kept = KeptBench()

    /** The user must still see why an alert is missing. */
    @Test
    fun `the end of a session deletes what names an alert and keeps the note that the app cannot read it`() =
        runTest {
            val bench = PushBench(backgroundScope)
            bench.login.setState(HOME.id, DRAGON)
            kept.snapshots.write(HOME.id, snapshot(uid = "node", title = "Node"))
            bench.store.updateState(HOME.id) { it.copy(shown = DISK) }
            follow(bench)
            assertEquals(ProfileNotifications(shown = DISK), bench.store.state(HOME.id).first())
            bench.display.showUnreadable(HOME, StackError.SignedOut, Delivery.SOUND)

            bench.login.setState(HOME.id, SessionState.SignedOut)
            runCurrent()

            assertEquals(ProfileNotifications(), bench.store.state(HOME.id).first())
            assertEquals(StackError.SignedOut to Delivery.SOUND, bench.display.unreadable)
            assertEquals("the same user usually signs in again", 1, kept.snapshots.list(HOME.id).size)
        }

    @Test
    fun `the end of a session takes the history of its profile only`() =
        runTest {
            val bench = PushBench(backgroundScope)
            val work = HOME.copy(id = ProfileId("work"))
            bench.profiles.save(work)
            listOf(HOME, work).forEach { bench.login.setState(it.id, DRAGON) }
            follow(bench)
            listOf(HOME, work).forEach { runQuery(it.id) }
            assertEquals(listOf(1, 1), listOf(HOME, work).map { historyOf(it.id) })

            bench.login.setState(HOME.id, SessionState.SignedOut)
            runCurrent()

            assertEquals(listOf(0, 1), listOf(HOME, work).map { historyOf(it.id) })
        }

    /** The last process ended after the session and before the deletion. */
    @Test
    fun `the start of the process deletes what a session left`() =
        runTest {
            val bench = PushBench(backgroundScope)
            runQuery(HOME.id)
            bench.store.updateState(HOME.id) { it.copy(shown = DISK) }
            bench.display
                .showSilences(
                    HOME,
                    SilencePlan(show = emptyList(), cancel = emptySet(), shown = emptyMap(), next = null),
                )

            follow(bench)

            assertEquals(0, historyOf(HOME.id))
            assertEquals(ProfileNotifications(), bench.store.state(HOME.id).first())
            assertEquals(emptyList<SilencePlan>(), bench.display.silencePlans)
        }

    private fun TestScope.follow(bench: PushBench) {
        val ends = SessionEnds(bench.profiles, bench.login, kept.keptData(bench))
        backgroundScope.launch { ends.follow() }
        runCurrent()
    }

    private suspend fun runQuery(profile: ProfileId) {
        kept.queries.update(profile) { it.withRun(ConsoleQuery("up"), Instant.EPOCH) }
    }

    private suspend fun historyOf(profile: ProfileId): Int {
        val log = kept.queries.log(profile).first()
        return log.past.size
    }
}
