package org.dr460nf1r3.dragoneye.surface.setup

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel.Refusal
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.core.variableview.VariableEvent
import org.dr460nf1r3.dragoneye.surface.HOME
import org.dr460nf1r3.dragoneye.surface.HOME_CHART
import org.dr460nf1r3.dragoneye.surface.HOME_CPU
import org.dr460nf1r3.dragoneye.surface.OFFICE
import org.dr460nf1r3.dragoneye.surface.TIME_SERIES
import org.dr460nf1r3.dragoneye.surface.panelOf
import org.dr460nf1r3.dragoneye.surface.readingOf
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Content
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Step
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeChoiceStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakePanelReader
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceWork
import org.dr460nf1r3.dragoneye.testing.fakes.FakeVariableEditor
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

private val ALERTS = SetupRequest(widget = 1, kind = SetupRequest.Kind.ALERTS)
private val STAT = SetupRequest(widget = 1, kind = SetupRequest.Kind.STAT)
private val CHART = SetupRequest(widget = 1, kind = SetupRequest.Kind.CHART)

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetSetupViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val catalog = FakeDashboardCatalog()
    private val panels = FakePanelReader()
    private val choices = FakeChoiceStore()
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
    fun `a chart widget lists the time series panels, and the ones that it cannot show with the reason`() =
        runTest {
            addDashboards()
            val charts = listOf("8", "9", "10").map { readingOf(panelOf(it, title = "Chart $it", TIME_SERIES)) }
            panels.dashboards["nodes"] = charts + readingOf(panelOf("7", title = "CPU"))
            panels.refused += PanelKey("9") to Refusal.CONFIDENTIAL
            panels.refused += PanelKey("10") to Refusal.TRANSFORMATION

            val setup = open(CHART, HOME)
            setup.tap("nodes")

            val list = (setup.state.value.content as Content.Choices).all
            assertEquals(
                listOf("Chart 8" to null, "Chart 9" to Refusal.CONFIDENTIAL, "Chart 10" to Refusal.TRANSFORMATION),
                list.map { it.title to it.refusal },
            )
            setup.tap("9")
            assertEquals(null, store.state.value.widgets[1])
            setup.tap("8")
            assertEquals(HOME_CHART.copy(panel = PanelKey("8")), store.state.value.widgets[1])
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
            assertTrue(open(CHART, HOME, OFFICE, isLocked = true).state.value.isValueHidden)
            assertFalse(open(ALERTS, HOME, OFFICE, isLocked = true).state.value.isValueHidden)
            assertFalse(open(STAT, HOME, OFFICE).state.value.isValueHidden)
        }

    @Test
    fun `the values of a panel start with the ones that the user has in the app`() =
        runTest {
            addVariables()
            choices.write(HOME, "nodes", hostIs("web-2"))
            val setup = openPanel()

            assertEquals("web-2", setup.host())
            assertEquals("Nothing is stored before the user saves", null, store.state.value.widgets[1])
            setup.save()
            advanceUntilIdle()

            assertEquals(Content.Done, setup.state.value.content)
            assertEquals(HOME_CPU.copy(selection = hostIs("web-2")), store.state.value.widgets[1])
        }

    @Test
    fun `a value of the last visit that the variable has lost does not get into the widget`() =
        runTest {
            addVariables()
            choices.write(HOME, "nodes", hostIs("gone"))
            val setup = openPanel()

            assertEquals("web-1", setup.host())
            assertFalse(setup.variables().source.isChanged)
            setup.save()
            advanceUntilIdle()

            assertEquals(HOME_CPU, store.state.value.widgets[1])
        }

    @Test
    fun `the app asks again with the value of the user, and the user can go back to the ones of the dashboard`() =
        runTest {
            addVariables()
            val setup = openPanel()
            assertFalse(setup.variables().source.isChanged)
            panels.whileReading = { delay(1.seconds) }

            setup.change(VariableEvent.Choose(VariableKey("host"), chosen("web-2")))
            runCurrent()
            assertTrue(setup.variables().isBusy)
            advanceUntilIdle()
            assertEquals("web-2" to false, setup.host() to setup.variables().isBusy)
            assertEquals(hostIs("web-2"), panels.selections.last())
            assertTrue(setup.variables().source.isChanged)

            setup.change(VariableEvent.Reset)
            advanceUntilIdle()
            assertEquals("web-1", setup.host())
            setup.save()
            advanceUntilIdle()
            assertEquals(HOME_CPU, store.state.value.widgets[1])
        }

    @Test
    fun `the last value of the user wins, also if the answer for the one before comes later`() =
        runTest {
            addVariables()
            val setup = openPanel()
            panels.whileReading = { if (panels.selections.last() == hostIs("web-2")) delay(1.seconds) }

            setup.change(VariableEvent.Choose(VariableKey("host"), chosen("web-2")))
            runCurrent()
            setup.change(VariableEvent.Choose(VariableKey("host"), chosen("web-1")))
            advanceUntilIdle()

            assertEquals("web-1", setup.host())
        }

    @Test
    fun `values without the panel say so, and the user can choose other ones`() =
        runTest {
            addVariables()
            val all = panels.dashboards.getValue("nodes")
            val setup = openPanel()

            panels.dashboards["nodes"] = emptyList()
            setup.change(VariableEvent.Choose(VariableKey("host"), chosen("web-2")))
            advanceUntilIdle()
            assertEquals(true to "web-2", setup.variables().isPanelMissing to setup.host())

            panels.dashboards["nodes"] = all
            setup.change(VariableEvent.Choose(VariableKey("host"), chosen("web-1")))
            advanceUntilIdle()
            assertFalse(setup.variables().isPanelMissing)
        }

    @Test
    fun `an outage after a new value keeps the value for the next attempt`() =
        runTest {
            addVariables()
            val setup = openPanel()

            panels.error = StackError.Unreachable
            setup.change(VariableEvent.Choose(VariableKey("host"), chosen("web-2")))
            advanceUntilIdle()
            assertEquals(Content.Failed(StackError.Unreachable), setup.state.value.content)

            panels.error = null
            setup.retry()
            advanceUntilIdle()
            assertEquals("web-2", setup.host())
        }

    @Test
    fun `back leads from the values to the panels`() =
        runTest {
            addVariables()
            val setup = openPanel()
            assertEquals(Step.VARIABLES, setup.state.value.step)

            setup.goBack()
            advanceUntilIdle()

            assertEquals(Step.PANEL to listOf("CPU"), setup.state.value.step to setup.titles())
        }

    @Test
    fun `shows no variable that the dashboard hides or that a copy of the panel fixes`() =
        runTest {
            addVariables()
            val fixed = panelOf("7", title = "CPU").copy(scope = hostIs("web-1"))
            panels.dashboards["nodes"] = listOf(readingOf(fixed))
            openPanel()

            assertEquals(HOME_CPU.copy(selection = hostIs("web-1")), store.state.value.widgets[1])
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

    private fun addVariables() {
        addDashboards()
        panels.addVariables()
    }

    private fun WidgetSetupViewModel.variables() = state.value.content as Content.Variables

    private fun WidgetSetupViewModel.host(): String {
        val shown = variables().source.dashboard.single()
        assertEquals("host", shown.variable.name)
        return (shown.value as VariableValue.Chosen)
            .options
            .single()
            .value
    }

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
                panels = PanelSetup(reader = panels, choices = choices, editor = FakeVariableEditor()),
                widgets = chosen,
            )
        setup.start(request)
        advanceUntilIdle()
        return setup
    }

    private fun TestScope.openPanel(): WidgetSetupViewModel =
        open(STAT, HOME).apply {
            tap("nodes")
            tap("7")
        }

    private fun WidgetSetupViewModel.titles() = (state.value.content as Content.Choices).all.map { it.title }

    context(scope: TestScope)
    private fun WidgetSetupViewModel.tap(id: String) {
        choose(id)
        scope.advanceUntilIdle()
    }
}
