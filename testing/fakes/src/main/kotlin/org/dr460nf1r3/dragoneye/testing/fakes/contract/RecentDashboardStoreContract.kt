package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.RecentDashboardStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.RecentDashboard
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.sessionsOf
import org.dr460nf1r3.dragoneye.testing.fakes.signedInAs
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

private val START = Instant.parse("2026-12-26T12:00:00Z")

/** What each [RecentDashboardStore] does. The fake and the file both run these tests. */
abstract class RecentDashboardStoreContract {
    protected val home: Profile = SAMPLE_PROFILE
    private val work = SAMPLE_PROFILE.copy(id = ProfileId("work"))
    private val sessions = sessionsOf(home, work)
    protected val owners: FakeProfileOwners = FakeProfileOwners(sessions)
    protected abstract val store: RecentDashboardStore

    @Test
    fun `the newest one is first, and each dashboard is there one time with its last opening`() =
        runTest {
            listOf("node", "disk", "node").forEachIndexed { minute, uid -> open(uid, minute) }

            assertEquals(listOf(opening("node", minute = 2), opening("disk", minute = 1)), store.recent(home).first())
        }

    @Test
    fun `the oldest one leaves a full list`() =
        runTest {
            repeat(RecentDashboardStore.LIMIT + 1) { open("$it", minute = it) }

            assertEquals((RecentDashboardStore.LIMIT downTo 1).map { "$it" }, uids())
        }

    @Test
    fun `each profile has its own list, also when one is cleared`() =
        runTest {
            open("node")
            store.add(work, opening("disk"))

            store.clear(home)

            assertEquals(emptyList<String>() to listOf("disk"), uids() to uids(work))
        }

    @Test
    fun `no user gets the list of another one`() =
        runTest {
            open("node")

            sessions.setState(home.id, signedInAs("other"))

            assertEquals(emptyList<String>(), uids())
        }

    @Test
    fun `two dashboards that open at the same time are both there`() =
        runTest {
            listOf("node", "disk").map { uid -> launch { open(uid) } }.joinAll()

            assertEquals(setOf("node", "disk"), uids().toSet())
        }

    protected suspend fun open(
        uid: String,
        minute: Int = 0,
    ) {
        store.add(home, opening(uid, minute))
    }

    protected suspend fun uids(profile: Profile = home): List<String> = store.recent(profile).first().map { it.uid }

    private fun opening(
        uid: String,
        minute: Int = 0,
    ) = RecentDashboard(uid, START.plusSeconds(minute * 60L))
}
