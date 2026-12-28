package org.dr460nf1r3.dragoneye.core.dashboard.kept

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.SchedulerClock
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.testing.fakes.FakeKeptStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.snapshot
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardKeeperTest {
    private val store = FakeKeptStore()

    @Test
    fun `keeps the list, and only the results of dashboards with a star`() =
        runTest {
            val list = listOf(summary("node", isStarred = true), summary("mail", isStarred = false))
            listOf("node", "mail", "gone").forEach { store.write(SAMPLE_PROFILE, entry(it)) }
            keeper().onDashboards(SAMPLE_PROFILE, list)
            runCurrent()

            assertEquals(Dated(list, START), store.read(SAMPLE_PROFILE, KEPT_DASHBOARD_LIST, DASHBOARD_LIST))
            assertEquals(setOf("node"), keptUids())
        }

    @Test
    fun `an accepted star changes the kept list, and its end deletes the results`() =
        runTest {
            val keeper = keeper()
            keeper.onDashboards(SAMPLE_PROFILE, listOf(summary("node", isStarred = true), summary("mail", false)))
            runCurrent()
            listOf("node", "mail").forEach { store.write(SAMPLE_PROFILE, entry(it)) }
            testScheduler.advanceTimeBy(61_000)
            keeper.onStar(SAMPLE_PROFILE, "mail", isStarred = true)
            keeper.onStar(SAMPLE_PROFILE, "node", isStarred = false)
            testScheduler.advanceTimeBy(61_000)

            val expected = listOf(summary("node", isStarred = false), summary("mail", isStarred = true))
            assertEquals(Dated(expected, START), store.read(SAMPLE_PROFILE, KEPT_DASHBOARD_LIST, DASHBOARD_LIST))
            assertEquals(setOf("mail"), keptUids())
        }

    /** The list loads two times, and the second one waits for its minute. */
    @Test
    fun `a star that is newer than the list keeps its results`() =
        runTest {
            val keeper = keeper()
            val list = listOf(summary("node", isStarred = true), summary("mail", isStarred = false))
            keeper.onDashboards(SAMPLE_PROFILE, list)
            testScheduler.advanceTimeBy(20_000)
            keeper.onDashboards(SAMPLE_PROFILE, list)
            testScheduler.advanceTimeBy(10_000)
            keeper.onStar(SAMPLE_PROFILE, "mail", isStarred = true)
            listOf("mail", "old").forEach { store.write(SAMPLE_PROFILE, entry(it)) }
            store.write(SAMPLE_PROFILE, entry("created", readAt = START.plusSeconds(30)))
            testScheduler.advanceTimeBy(61_000)

            assertEquals(setOf("mail", "created"), keptUids())
        }

    @Test
    fun `a refusal deletes the dashboard or the list at once`() =
        runTest {
            val keeper = keeper()
            keeper.onDashboards(SAMPLE_PROFILE, listOf(summary("node", isStarred = true), summary("disk", true)))
            runCurrent()
            listOf("node", "disk").forEach { store.write(SAMPLE_PROFILE, entry(it)) }

            keeper.onRefusal(SAMPLE_PROFILE, "node")
            assertEquals(setOf("disk"), keptUids())
            keeper.onRefusal(SAMPLE_PROFILE, uid = null)
            assertEquals(null, store.read(SAMPLE_PROFILE, KEPT_DASHBOARD_LIST, DASHBOARD_LIST))
            assertEquals(setOf("disk"), keptUids())
        }

    private fun TestScope.keeper() = DashboardKeeper(KeptWriter(store, backgroundScope), SchedulerClock(this))

    private suspend fun keptUids() = store.headers(SAMPLE_PROFILE, KEPT_DASHBOARD).map { it.id }.toSet()

    private fun entry(
        uid: String,
        readAt: Instant = START,
    ) = KeptEntry(kind = KEPT_DASHBOARD, id = uid, value = Dated(snapshot(uid, title = uid), readAt), title = uid)

    private fun summary(
        uid: String,
        isStarred: Boolean,
    ) = DashboardSummary(uid = uid, title = uid, folder = "Linux", tags = listOf("os"), isStarred = isStarred)
}
