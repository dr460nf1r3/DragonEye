package org.dr460nf1r3.dragoneye.feature.dashboards.list

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.dashboard.kept.DASHBOARD_LIST
import org.dr460nf1r3.dragoneye.core.dashboard.kept.KEPT_DASHBOARD_LIST
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.SIGNED_IN
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.keptDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.RefusedStar
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.show
import org.dr460nf1r3.dragoneye.feature.dashboards.summary
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.signedInAs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Duration
import java.time.Instant

class DashboardListViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val screens =
        ScreenEnvironment().apply {
            catalog.summaries +=
                listOf(
                    summary(uid = "z", title = "Zookeeper", folder = "Databases"),
                    summary(uid = UID, title = NODE, folder = "Linux", isStarred = true, tags = listOf("os")),
                    summary(uid = "h", title = "home"),
                    summary(uid = "a", title = "arango", folder = "Databases", isStarred = true),
                )
        }

    @Test
    fun `sorts the stars and the folders`() =
        runTest {
            val content = open().content()

            assertEquals(listOf("arango", "Node overview"), content.starred.map { it.title })
            assertEquals(
                listOf(
                    null to listOf("home"),
                    "Databases" to listOf("arango", "Zookeeper"),
                    "Linux" to listOf(NODE),
                ),
                content.folders.map { folder -> folder.name to folder.dashboards.map { it.title } },
            )
        }

    @Test
    fun `finds words in the title, the folder and the tags`() =
        runTest {
            val viewModel = open()

            mapOf("NODE" to listOf(UID), " data zoo " to listOf("z"), "os" to listOf(UID), "nothing" to emptyList())
                .forEach { (text, expected) ->
                    viewModel.search(text)
                    settle()
                    assertEquals(
                        expected,
                        viewModel
                            .content()
                            .folders
                            .flatMap { it.dashboards }
                            .map { it.uid },
                    )
                }
        }

    @Test
    fun `a star that the server refuses goes back`() =
        runTest {
            val viewModel = open()
            viewModel.setStarred("h", isStarred = true)
            settle()
            assertTrue(viewModel.content().starred.any { it.uid == "h" })

            screens.catalog.error = StackError.Forbidden(null)
            viewModel.setStarred("h", isStarred = false)
            settle()
            assertTrue(viewModel.content().starred.any { it.uid == "h" })
            val refused = RefusedStar("h", isStarred = false, StackError.Forbidden(null))
            assertEquals(refused, viewModel.content().refusedStar)
            assertNull("The list itself is current", viewModel.content().problem)
        }

    @Test
    fun `a star of the dashboard screen is in the list`() =
        runTest {
            screens.serve(dashboard())
            val viewModel = open()
            val dashboard = screens.dashboard()
            show(dashboard.state)

            dashboard.setStarred(false)
            settle()

            assertEquals(listOf("arango"), viewModel.content().starred.map { it.title })
        }

    @Test
    fun `a start without a connection shows the kept list and what the phone has of each dashboard`() =
        runTest {
            val listTime = NOW - Duration.ofHours(2)
            val nodeTime = NOW - Duration.ofHours(3)
            keepList(screens.catalog.summaries, listTime)
            keepDashboard(UID, nodeTime)
            screens.catalog.error = StackError.Unreachable

            val viewModel = open()
            val content = viewModel.content()

            assertEquals(StackError.Unreachable, content.problem)
            assertEquals(DataTime(listTime, isOutdated = true), content.time)
            assertEquals(listOf("arango", NODE), content.starred.map { it.title })
            assertEquals(SavedState.At(nodeTime), content.savedStateOf(UID))
            assertEquals(SavedState.Missing, content.savedStateOf("a"))

            viewModel.search("zoo")
            settle()
            assertEquals(
                listOf("z"),
                viewModel
                    .content()
                    .folders
                    .flatMap { it.dashboards }
                    .map { it.uid },
            )
        }

    @Test
    fun `an answer of the server replaces the kept list`() =
        runTest {
            keepList(listOf(summary("old")), NOW - Duration.ofHours(2))
            val content = open().content()

            assertEquals(DataTime(NOW), content.time)
            assertNull(content.savedStateOf(UID))
            assertEquals(2, content.starred.size)
        }

    @Test
    fun `a user without the right sees no kept list`() =
        runTest {
            keepList(screens.catalog.summaries, NOW)
            screens.catalog.error = StackError.Forbidden(null)

            assertEquals(DashboardListState.Failed(StackError.Forbidden(null)), open().state.value)
        }

    @Test
    fun `another network gives the list again`() =
        runTest {
            keepList(listOf(summary("old")), NOW - Duration.ofHours(2))
            screens.network.change(NetworkState.NONE)
            screens.catalog.error = StackError.NoNetwork(NetworkState.NONE)
            val viewModel = open()
            assertEquals(StackError.NoNetwork(NetworkState.NONE), viewModel.content().problem)

            screens.catalog.error = null
            screens.network.change(NetworkState.CONNECTED)
            settle()
            assertNull(viewModel.content().problem)
        }

    @Test
    fun `the list of another profile stays hidden`() =
        runTest {
            val work = SAMPLE_PROFILE.copy(id = ProfileId("work"))
            val viewModel = open()
            screens.catalog.error = StackError.Unreachable
            screens.profiles.save(work)
            screens.profiles.activate(work.id)
            viewModel.setStarred(UID, isStarred = false)
            settle()

            assertEquals(DashboardListState.NoProfile, viewModel.state.value)
            assertTrue(
                screens.catalog.summaries
                    .single { it.uid == UID }
                    .isStarred,
            )
        }

    @Test
    fun `a failed refresh keeps the list`() =
        runTest {
            val viewModel = open()
            screens.catalog.error = StackError.Server(500, null)

            viewModel.refresh()
            settle()

            assertEquals(StackError.Server(500, null), viewModel.content().problem)
            assertEquals(2, viewModel.content().starred.size)
        }

    @Test
    fun `the end of the session asks for a login, and a login loads the list`() =
        runTest {
            val viewModel = open()
            screens.catalog.error = StackError.SignedOut
            screens.sessions.setState(SAMPLE_PROFILE.id, SessionState.SignedOut)
            settle()
            assertEquals(DashboardListState.Failed(StackError.SignedOut), viewModel.state.value)

            screens.catalog.error = null
            screens.sessions.setState(SAMPLE_PROFILE.id, SIGNED_IN)
            settle()
            assertEquals(2, viewModel.content().starred.size)
        }

    @Test
    fun `without a profile there is nothing to load`() =
        runTest {
            val viewModel = ScreenEnvironment(FakeProfileStore()).list()
            show(viewModel.state)

            assertEquals(DashboardListState.NoProfile, viewModel.state.value)
        }

    @Test
    fun `the next user sees no dashboard and no star of the user before`() =
        runTest {
            val viewModel = open()
            screens.catalog.error = StackError.Unreachable
            screens.sessions.setState(SAMPLE_PROFILE.id, signedInAs("other"))
            settle()

            assertEquals(DashboardListState.NoProfile, viewModel.state.value)
        }

    private fun TestScope.open(): DashboardListViewModel = screens.list().also { show(it.state) }

    private suspend fun keepList(
        dashboards: List<DashboardSummary>,
        readAt: Instant,
    ) {
        val entry = KeptEntry(KEPT_DASHBOARD_LIST, DASHBOARD_LIST, Dated(dashboards.toList(), readAt))
        screens.kept.write(SAMPLE_PROFILE, entry)
    }

    private suspend fun keepDashboard(
        uid: String,
        readAt: Instant,
    ) {
        screens.kept.write(SAMPLE_PROFILE, keptDashboard(uid, readAt))
    }

    private fun DashboardListViewModel.content() = state.value as DashboardListState.Content

    private companion object {
        const val NODE = "Node overview"
    }
}
