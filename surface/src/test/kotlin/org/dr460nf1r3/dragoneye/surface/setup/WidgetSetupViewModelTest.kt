package org.dr460nf1r3.dragoneye.surface.setup

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel.Refusal
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.surface.HOME
import org.dr460nf1r3.dragoneye.surface.HOME_CPU
import org.dr460nf1r3.dragoneye.surface.OFFICE
import org.dr460nf1r3.dragoneye.surface.panelOf
import org.dr460nf1r3.dragoneye.surface.readingOf
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Content
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Step
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakePanelReader
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceWork
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private val ALERTS = SetupRequest(widget = 1, kind = SetupRequest.Kind.ALERTS)
private val STAT = SetupRequest(widget = 1, kind = SetupRequest.Kind.STAT)

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetSetupViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val catalog = FakeDashboardCatalog()
    private val panels = FakePanelReader()
    private val store = FakeSurfaceStore()
    private val display = FakeSurfaceDisplay()
    private val work = FakeSurfaceWork()

    @Test
    fun `the tap on a profile sets up the widget for alerts`() =
        runTest {
            val setup = open(ALERTS, HOME, OFFICE)
            assertEquals(listOf("Home", "Office"), setup.titles())

            setup.tap(OFFICE.id.value)

            assertEquals(Content.Done, setup.state.value.content)
            assertEquals(WidgetChoice.Alerts(OFFICE.id), store.state.value.widgets[1])
            assertEquals(1, display.redraws)
            assertEquals(1, work.refreshes)
        }

    @Test
    fun `the only profile with an Alertmanager needs no tap`() =
        runTest {
            open(ALERTS, HOME, OFFICE.copy(alertmanagerUid = null))

            assertEquals(WidgetChoice.Alerts(HOME.id), store.state.value.widgets[1])
        }

    @Test
    fun `no profile is an empty list`() =
        runTest { assertEquals(emptyList<String>(), open(ALERTS, HOME.copy(alertmanagerUid = null)).titles()) }

    @Test
    fun `a stat widget asks for the dashboard and then for one of its stat panels`() =
        runTest {
            addDashboards()
            val setup = open(STAT, HOME)
            assertEquals(listOf("Traefik", "Databases", "Nodes"), setup.titles())
            assertFalse(setup.state.value.isBackPossible)

            setup.tap("nodes")
            assertEquals(listOf("CPU"), setup.titles())
            assertTrue(setup.state.value.isBackPossible)
            setup.tap("7")

            assertEquals(HOME_CPU, store.state.value.widgets[1])
        }

    @Test
    fun `a panel without a value for a widget says why and cannot be chosen`() =
        Refusal.entries.forEach { refusal ->
            runTest {
                addDashboards()
                panels.refused += PanelKey("7") to refusal
                val setup = open(STAT, HOME)
                setup.tap("nodes")
                val list = setup.state.value.content
                assertEquals(listOf(refusal), (list as Content.Choices).all.map { it.refusal })

                setup.tap("7")

                assertEquals(list, setup.state.value.content)
                assertEquals(emptyMap<Int, WidgetChoice>(), store.state.value.widgets)
            }
        }

    @Test
    fun `back returns to the list before`() =
        runTest {
            addDashboards()
            val setup = open(STAT, HOME, OFFICE)
            setup.tap(OFFICE.id.value)
            setup.tap("nodes")

            setup.goBack()
            advanceUntilIdle()
            assertEquals(Step.DASHBOARD to 3, setup.state.value.step to setup.titles().size)

            setup.goBack()
            advanceUntilIdle()
            assertEquals(listOf("Home", "Office"), setup.titles())
            assertFalse(setup.state.value.isBackPossible)
        }

    @Test
    fun `a failed step can be tried again`() =
        runTest {
            addDashboards()
            catalog.error = StackError.Unreachable
            val setup = open(STAT, HOME)
            assertEquals(Content.Failed(StackError.Unreachable), setup.state.value.content)

            catalog.error = null
            setup.retry()
            advanceUntilIdle()
            assertEquals(3, setup.titles().size)

            panels.error = StackError.Unreachable
            setup.tap("nodes")
            assertEquals(Content.Failed(StackError.Unreachable), setup.state.value.content)

            panels.error = null
            setup.retry()
            advanceUntilIdle()
            assertEquals(listOf("CPU"), setup.titles())
        }

    @Test
    fun `says before the choice that the app lock hides the value of a stat widget`() =
        runTest {
            assertTrue(open(STAT, HOME, OFFICE, isLocked = true).state.value.isValueHidden)
            assertFalse(open(ALERTS, HOME, OFFICE, isLocked = true).state.value.isValueHidden)
            assertFalse(open(STAT, HOME, OFFICE).state.value.isValueHidden)
        }

    @Test
    fun `a rotation keeps the step`() =
        runTest {
            addDashboards()
            val setup = open(STAT, HOME)
            setup.tap("nodes")

            setup.start(STAT)
            advanceUntilIdle()

            assertEquals(Step.PANEL, setup.state.value.step)
        }

    private fun addDashboards() {
        catalog.summaries +=
            listOf(
                dashboardOf("Nodes", folder = "Linux"),
                dashboardOf("Databases"),
                dashboardOf("Traefik", isStarred = true),
            )
        val map =
            panelOf(
                "8",
                title = "Map",
                PanelContent.Unsupported("acme-map", PanelContent.Unsupported.Reason.EXTERNAL_PLUGIN),
            )
        panels.dashboards["nodes"] = listOf(map, panelOf("7", title = "CPU")).map { readingOf(it) }
    }

    private fun dashboardOf(
        title: String,
        isStarred: Boolean = false,
        folder: String? = null,
    ) = DashboardSummary(
        uid = title.lowercase(),
        title = title,
        folder = folder,
        tags = emptyList(),
        isStarred = isStarred,
    )

    private fun TestScope.open(
        request: SetupRequest,
        vararg profiles: Profile,
        isLocked: Boolean = false,
    ): WidgetSetupViewModel {
        val chosen = ChosenWidgets(store, display, work)
        val lock = FakeAppLockSettings(isLocked)
        val setup =
            WidgetSetupViewModel(
                profiles = FakeProfileStore(*profiles),
                lock = lock,
                catalog = catalog,
                panels = panels,
                widgets = chosen,
            )
        setup.start(request)
        advanceUntilIdle()
        return setup
    }

    private fun WidgetSetupViewModel.titles() = (state.value.content as Content.Choices).all.map { it.title }

    context(scope: TestScope)
    private fun WidgetSetupViewModel.tap(id: String) {
        choose(id)
        scope.advanceUntilIdle()
    }
}
