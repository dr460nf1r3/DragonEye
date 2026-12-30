package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.data
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.ready
import org.dr460nf1r3.dragoneye.feature.dashboards.resolved
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.snapshot
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.fakes.option
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val CPU = PanelKey("cpu")
private val DISK = PanelKey("disk")

/** Stored answers stay on the cards until the new ones are there, as in a refresh of the user. */
@OptIn(ExperimentalCoroutinesApi::class)
class StoredAnswersTest {
    @get:Rule
    val main = MainDispatcher()

    private val source = dashboard(row(panel("cpu"), panel("disk")))
    private val screens = ScreenEnvironment().apply { serve(source) }
    private val viewer = screens.viewer

    // The server has one option more than the stored dashboard, so the two are not equal.
    private val job = customVariable("job", listOf("node", "mysql"))
    private val stored =
        snapshot(source, panels = mapOf(CPU to data(), DISK to data())).run {
            copy(resolved = resolved(source, customVariable("job", listOf("node"))))
        }

    init {
        viewer.kept = stored
        viewer.answerDelay = 2.seconds
        viewer.resolution = { dashboard, _ -> Outcome.Success(resolved(dashboard, job)) }
        viewer.panelStates.value = mapOf(CPU to stored.panels.getValue(CPU).toState())
    }

    @Test
    fun `the stored answers stay on all cards until the new ones are there`() = runTest { assertCalmOpening() }

    @Test
    fun `an answer of the server right after the store changes nothing`() =
        runTest {
            viewer.answerDelay = 1.milliseconds
            assertCalmOpening()
        }

    @Test
    fun `the screen waits for the variables with the stored dashboard`() =
        runTest {
            val copy = row(panel("cpu"), panel("not a copy yet"))
            viewer.steps =
                flow {
                    emit(resolved(source, job.copy(isLoading = true)).copy(rows = listOf(copy)))
                    delay(500.milliseconds)
                }
            assertCalmOpening()
        }

    @Test
    fun `a panel without a stored answer loads, and only the others are a refresh`() =
        runTest {
            viewer.kept = stored.copy(panels = stored.panels - CPU)
            viewer.panelStates.value = mapOf(CPU to PanelState.Loading)
            val viewModel = open()
            repeat(3) { settle() }

            assertNull(viewModel.content().results[CPU]?.answer)
            assertFalse(viewModel.content().isRefreshing)
        }

    @Test
    fun `a scroll to a panel with a stored answer is not a refresh`() =
        runTest {
            val viewModel = open()
            repeat(3) { settle() }
            viewer.panelStates.value = mapOf(CPU to ready())
            settle()

            viewer.panelStates.value += DISK to stored.panels.getValue(DISK).toState()
            viewModel.showPanel(DISK, width = 300)
            settle()

            val widths = viewer.views.last().widths
            assertEquals(setOf(CPU, DISK), widths.keys)
            assertFalse(viewModel.content().isRefreshing)
        }

    @Test
    fun `another value of a variable drops the stored answers`() =
        runTest {
            val viewModel = open()
            repeat(3) { settle() }
            viewer.panelStates.value = mapOf(CPU to PanelState.Loading)
            viewer.resolution = { dashboard, _ -> Outcome.Success(resolved(dashboard, job.withValue("mysql"))) }
            val seen = states(viewModel)

            viewModel.variables.choose(VariableKey("job"), VariableValue.Chosen(listOf(option("mysql"))))
            settle()

            val later = seen.filter { it.variables == listOf(job.withValue("mysql")) }
            assertTrue(later.isNotEmpty())
            assertEquals(emptySet<PanelKey>(), later.flatMapTo(mutableSetOf()) { it.answered() })
        }

    private fun TestScope.assertCalmOpening() {
        val viewModel = screens.dashboard()
        backgroundScope.launch { showCard(viewModel) }
        val seen = states(viewModel)
        repeat(4) { settle() }
        assertNull("The dashboard of the server is there", seen.last().snapshot)
        seen.forEachIndexed { index, content ->
            assertEquals("The answers of state $index", setOf(CPU, DISK), content.answered())
            assertEquals("The panels of state $index", source.rows.single().panels, content.rows.single().panels)
        }

        viewer.panelStates.value = mapOf(CPU to ready(middle = 80.0))
        settle()
        assertEquals(List(seen.size - 1) { true } + false, seen.map { it.isRefreshing })
        assertEquals(setOf(CPU, DISK), seen.last().answered())
    }

    // The cards are on the screen a moment after the dashboard.
    private suspend fun showCard(viewModel: DashboardViewModel) {
        delay(50.milliseconds)
        viewModel.showPanel(CPU, width = 300)
    }

    private fun TestScope.states(viewModel: DashboardViewModel): List<DashboardState.Content> {
        val seen = mutableListOf<DashboardState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.toList(seen) }
        settle()
        return object : AbstractList<DashboardState.Content>() {
            private val contents get() = seen.filterIsInstance<DashboardState.Content>()
            override val size get() = contents.size

            override fun get(index: Int) = contents[index]
        }
    }

    private fun TestScope.open(): DashboardViewModel {
        val viewModel = screens.dashboard()
        states(viewModel)
        viewModel.showPanel(CPU, width = 300)
        settle()
        return viewModel
    }

    private fun ResolvedVariable.withValue(value: String) = copy(value = VariableValue.Chosen(listOf(option(value))))

    private fun DashboardState.Content.answered() = results.filterValues { it.answer != null }.keys

    private fun DashboardViewModel.content() = state.value as DashboardState.Content
}
