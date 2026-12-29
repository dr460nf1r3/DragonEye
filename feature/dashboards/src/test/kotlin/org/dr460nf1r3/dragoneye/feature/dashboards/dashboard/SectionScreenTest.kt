package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Condition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Conditions
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.RANGE
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.kept
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.ready
import org.dr460nf1r3.dragoneye.feature.dashboards.resolved
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.fakes.option
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.dr460nf1r3.dragoneye.testing.screens.tap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val NO_DATA =
    PanelState.Ready(data = PanelData(frames = emptyList(), errors = emptyMap()), range = RANGE, readAt = NOW)

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class SectionScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val screens = ScreenEnvironment()
    private val viewer = screens.viewer
    private val errors = PanelKey("errors")

    @Test
    fun `a tab shows its panels and queries only them`() {
        open(tab(title = "Hosts", panel = "load"), tab(title = "Logs", panel = "lines"))
        compose.onNodeWithText("Hosts").assertIsSelected()
        compose.onAllNodesWithText("lines").assertCountEquals(0)

        compose.tap("Logs")

        compose.onNodeWithText("lines").assertIsDisplayed()
        assertEquals(
            setOf(PanelKey("lines")),
            viewer.views
                .last()
                .widths
                .keys,
        )
    }

    @Test
    fun `the variable of a row counts only there`() {
        val host = customVariable("host", listOf("web-1", "web-2"))
        val hosts = row(panel("cpu"), title = "Hosts").copy(variables = listOf(host.variable))
        open(hosts, sections = mapOf(hosts.key to listOf(host)))

        compose.tap("host: web-1")
        compose.tap("web-2")

        val expected = mapOf(hosts.key to mapOf("host" to VariableValue.Chosen(listOf(option("web-2")))))
        assertEquals(expected, screens.kept()?.sections)
    }

    @Test
    fun `a panel that its data hides comes back with the data`() {
        val hasData =
            Conditions(listOf(Condition.OnData(isExpected = true)), isEachNeeded = true, isShownWhenMet = true)
        open(row(panel("cpu"), panel(errors.value).copy(conditions = hasData)))
        viewer.panelStates.value = mapOf(errors to NO_DATA)
        compose.settle()
        compose.onAllNodesWithText("errors").assertCountEquals(0)
        assertTrue("The query must go on", errors in viewer.views.last().widths)

        viewer.panelStates.value = mapOf(errors to ready())
        compose.settle()

        compose.onNodeWithText("errors").assertExists()
    }

    @Test
    fun `a panel says that a filter is missing in its query`() {
        open(row(panel(errors.value)))
        viewer.panelStates.value = mapOf(errors to ready().copy(unfiltered = listOf("A")))
        compose.settle()

        compose.onNodeWithText("A filter is missing").assertExists()
    }

    @Test
    fun `the screen names what the app could not read`() {
        screens.serve(dashboard(row(panel("cpu"))).copy(notices = DashboardNotice.entries.toSet()))
        compose.openServed(screens)

        compose.onNodeWithText("Simplified layout").assertIsDisplayed()
        compose.onNodeWithText("Shared variables are missing").assertIsDisplayed()
    }

    @Test
    fun `the screen says that a repeat has too many values`() {
        viewer.resolution = { dashboard, _ -> Outcome.Success(resolved(dashboard).copy(hasTooManyCopies = true)) }
        screens.serve(dashboard(row(panel("cpu"))))
        compose.openServed(screens)

        compose.onNodeWithText("Not all copies are shown").assertIsDisplayed()
        compose.onNodeWithText("Shared variables are missing").assertDoesNotExist()
    }

    private fun open(
        vararg rows: Row,
        sections: Map<SectionKey, List<ResolvedVariable>> = emptyMap(),
    ) {
        viewer.resolution = { dashboard, _ -> Outcome.Success(resolved(dashboard).copy(sections = sections)) }
        screens.serve(dashboard(*rows))
        compose.openServed(screens)
    }

    private fun tab(
        title: String,
        panel: String,
    ) = row(panel(panel), title = title).copy(isTab = true)
}
