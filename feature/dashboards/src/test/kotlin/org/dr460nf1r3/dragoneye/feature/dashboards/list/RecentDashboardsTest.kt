package org.dr460nf1r3.dragoneye.feature.dashboards.list

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.RecentDashboardStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.RecentDashboard
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.keptDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.RecentDashboards
import org.dr460nf1r3.dragoneye.feature.dashboards.open.toReady
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.feature.dashboards.serveOnlyKept
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.show
import org.dr460nf1r3.dragoneye.feature.dashboards.summary
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.ZoneOffset

/** From a dashboard that opens to the section of the list. */
class RecentDashboardsTest {
    @get:Rule
    val main = MainDispatcher()

    private val source = dashboard(row(panel("cpu")))
    private val screens =
        ScreenEnvironment().apply {
            catalog.summaries += (1..6).map { summary(uid = "$it", title = "Dashboard $it") }
            catalog.summaries += summary(uid = UID, title = "Node overview")
            serve(source)
        }

    @Test
    fun `a dashboard is in the section after it was open`() =
        runTest {
            val list = open()
            assertEquals(emptyList<RecentItem>(), list.content().recent)

            show(screens.dashboard().state)

            val node = summary(uid = UID, title = "Node overview")
            assertEquals(listOf(RecentItem(node, NOW)), list.content().recent)
        }

    /** A link can lead to one panel, without the screen of its dashboard. */
    @Test
    fun `a panel in full screen counts as its dashboard`() =
        runTest {
            show(screens.panel("cpu").state)

            assertEquals(listOf(UID), noted())
        }

    @Test
    fun `the saved data of a dashboard counts, and a dashboard that Grafana refuses does not`() =
        runTest {
            screens.viewer.opened = Outcome.Failure(StackError.Forbidden(null))
            show(screens.dashboard().state)
            assertEquals(emptyList<String>(), noted())

            screens.endProcess()
            screens.viewer.serveOnlyKept(keptDashboard(UID, NOW).value.value)
            show(screens.dashboard().state)
            assertEquals(listOf(UID), noted())
        }

    /** The Keystore can be busy, and the panels must not wait for it. */
    @Test
    fun `a slow storage does not hold up the dashboard`() =
        runTest {
            val slow =
                object : RecentDashboardStore by screens.recent {
                    override suspend fun add(
                        profile: Profile,
                        dashboard: RecentDashboard,
                    ) = awaitCancellation()
                }
            val ready = keptDashboard(UID, NOW).value.value.toReady(SAMPLE_PROFILE, opening = 1)
            val states = listOf(ready.copy(isLoading = true), ready)

            val shown =
                withTimeoutOrNull(1_000) {
                    RecentDashboards(slow, Clock.fixed(NOW, ZoneOffset.UTC))
                        .noting(SAMPLE_PROFILE, UID, states.asFlow())
                        .take(states.size)
                        .toList()
                }

            assertEquals(states, shown)
        }

    @Test
    fun `the section has the four newest ones that Grafana still lists`() =
        runTest {
            openInThePast("1", "2", "3", "deleted", "4", "5")

            assertEquals(listOf("1", "2", "3", "4"), open().uids())
        }

    @Test
    fun `a star moves a dashboard to the top of the list, and back`() =
        runTest {
            openInThePast("1", "2")
            val list = open()

            list.setStarred("1", isStarred = true)
            settle()
            assertEquals(listOf("2"), list.uids())

            list.setStarred("1", isStarred = false)
            settle()
            assertEquals(listOf("1", "2"), list.uids())
        }

    @Test
    fun `a search hides the section`() =
        runTest {
            openInThePast("1")
            val list = open()

            list.search("Dashboard")
            settle()
            assertEquals(emptyList<String>(), list.uids())

            list.search("")
            settle()
            assertEquals(listOf("1"), list.uids())
        }

    private suspend fun openInThePast(vararg newestFirst: String) {
        newestFirst.withIndex().reversed().forEach { (hours, uid) ->
            screens.recent.add(SAMPLE_PROFILE, RecentDashboard(uid, NOW - Duration.ofHours(hours + 1L)))
        }
    }

    private suspend fun noted() =
        screens.recent
            .recent(SAMPLE_PROFILE)
            .first()
            .map { it.uid }

    private fun TestScope.open(): DashboardListViewModel = screens.list().also { show(it.state) }

    private fun DashboardListViewModel.uids() = content().recent.map { it.dashboard.uid }

    private fun DashboardListViewModel.content() = state.value as DashboardListState.Content
}
