package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.junit.Assert.assertEquals
import org.junit.Test

private val OF_LAST_PROCESS =
    PublishedShortcuts(dynamic = listOf(DashboardShortcut(HOME.id, uid = "nodes", title = "Nodes")))

@OptIn(ExperimentalCoroutinesApi::class)
class SurfaceFollowerTest {
    @Test
    fun `the refresh repeats only while a surface exists`() =
        runTest(UnconfinedTestDispatcher()) {
            with(following()) {
                assertEquals(false, work.isRepeated)

                store.update { it.choose(1, HOME_ALERTS) }
                assertEquals(true, work.isRepeated)

                store.update { it.remove(1).copy(hasTile = true) }
                assertEquals(true, work.isRepeated)

                store.update { it.copy(hasTile = false, hasWatch = true) }
                assertEquals(true, work.isRepeated)

                store.update { it.copy(hasWatch = false) }
                assertEquals(false, work.isRepeated)
            }
        }

    @Test
    fun `the app lock deletes the values of the panels and draws the widgets`() =
        runTest(UnconfinedTestDispatcher()) {
            with(following(SurfaceState(widgets = mapOf(1 to HOME_CPU), stats = mapOf(1 to readAt(CPU))))) {
                assertEquals(1, state.stats.size)
                val redraws = display.redraws

                lock.setEnabled(true)

                assertEquals(0, state.stats.size)
                assertEquals(true, display.redraws > redraws)
            }
        }

    @Test
    fun `a new name of a profile draws the widgets`() =
        runTest(UnconfinedTestDispatcher()) {
            with(following()) {
                val redraws = display.redraws

                profiles.save(HOME.copy(name = "Attic"))

                assertEquals(redraws + 1, display.redraws)
            }
        }

    @Test
    fun `the shortcuts follow the list, each star and the active profile`() =
        runTest(UnconfinedTestDispatcher()) {
            with(following()) {
                dashboards
                    .onDashboards(HOME, listOf(summary("Nodes"), summary("Mail", isStarred = false)))
                assertEquals(listOf("Nodes"), titles())

                dashboards.onStar(HOME, "mail", isStarred = true)
                assertEquals(listOf("Mail", "Nodes"), titles())

                dashboards.onStar(HOME, "nodes", isStarred = false)
                assertEquals(listOf("Mail"), titles())

                profiles.activate(OFFICE.id)
                assertEquals(emptyList<String>(), titles())
            }
        }

    @Test
    fun `a star of a profile whose list is unknown changes nothing`() =
        runTest(UnconfinedTestDispatcher()) {
            with(following()) {
                shelf.shortcuts = OF_LAST_PROCESS

                dashboards.onStar(HOME, "mail", isStarred = true)

                assertEquals(listOf("Nodes"), titles())
            }
        }

    @Test
    fun `a sign-out removes the shortcuts, because they have the titles of the dashboards`() =
        runTest(UnconfinedTestDispatcher()) {
            with(following()) {
                shelf.shortcuts = OF_LAST_PROCESS

                dashboards.forget(HOME.id, ProfileEnd.SIGNED_OUT)

                assertEquals(emptyList<String>(), titles())
            }
        }

    private fun SurfaceBench.titles() = shelf.shortcuts.dynamic.map { it.title }

    private fun TestScope.following(state: SurfaceState = SurfaceState()): SurfaceBench =
        SurfaceBench(state).follow(backgroundScope)
}
