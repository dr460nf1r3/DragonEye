package org.dr460nf1r3.dragoneye.feature.dashboards.list

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.SIGNED_IN
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.SnapshotAge
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.show
import org.dr460nf1r3.dragoneye.feature.dashboards.snapshot
import org.dr460nf1r3.dragoneye.feature.dashboards.summary
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Duration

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
            assertEquals(StackError.Forbidden(null), viewModel.content().problem)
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
    fun `without a connection the starred dashboards with a snapshot stay`() =
        runTest {
            val takenAt = NOW - Duration.ofHours(2)
            screens.snapshots.write(SAMPLE_PROFILE.id, snapshot(dashboard(), takenAt = takenAt))
            val viewModel = open()
            screens.catalog.error = StackError.Server(502, null)

            viewModel.refresh()
            settle()

            val kept =
                KeptDashboard(
                    uid = UID,
                    title = NODE,
                    age = SnapshotAge(takenAt = takenAt, now = NOW),
                )
            assertEquals(
                DashboardListState.Offline(StackError.Server(502, null), listOf(kept), isRefreshing = false),
                viewModel.state.value,
            )
        }

    @Test
    fun `a start without a connection shows the snapshots by their title`() =
        runTest {
            listOf("s" to "Stack", "n" to "node", "d" to "Databases").forEach { (uid, title) ->
                val source = dashboard().copy(uid = uid, title = title)
                screens.snapshots.write(SAMPLE_PROFILE.id, snapshot(source))
            }
            screens.catalog.error = StackError.Unreachable

            val offline = open().state.value as DashboardListState.Offline

            assertEquals(listOf("Databases", "node", "Stack"), offline.dashboards.map { it.title })
        }

    @Test
    fun `a dashboard without a star has no snapshot`() =
        runTest {
            listOf(UID, "a", "h", "deleted on the server").forEach { uid ->
                screens.snapshots.write(SAMPLE_PROFILE.id, snapshot(dashboard().copy(uid = uid)))
            }

            val viewModel = open()
            assertEquals(setOf(UID, "a"), screens.keptUids())

            viewModel.setStarred("a", isStarred = false)
            settle()
            assertEquals(setOf(UID), screens.keptUids())
        }

    @Test
    fun `a star that the server keeps also keeps the snapshot`() =
        runTest {
            screens.snapshots.write(SAMPLE_PROFILE.id, snapshot(dashboard()))
            val viewModel = open()
            screens.catalog.error = StackError.Unreachable

            viewModel.setStarred(UID, isStarred = false)
            settle()

            assertEquals(setOf(UID), screens.keptUids())
        }

    @Test
    fun `another profile gets neither the list nor a star`() =
        runTest {
            screens.snapshots.write(SAMPLE_PROFILE.id, snapshot(dashboard()))
            val work = SAMPLE_PROFILE.copy(id = ProfileId("work"))
            val viewModel = open()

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

    private fun TestScope.open(): DashboardListViewModel = screens.list().also { show(it.state) }

    private suspend fun ScreenEnvironment.keptUids() = snapshots.list(SAMPLE_PROFILE.id).map { it.uid }.toSet()

    private fun DashboardListViewModel.content() = state.value as DashboardListState.Content

    private companion object {
        const val NODE = "Node overview"
    }
}
