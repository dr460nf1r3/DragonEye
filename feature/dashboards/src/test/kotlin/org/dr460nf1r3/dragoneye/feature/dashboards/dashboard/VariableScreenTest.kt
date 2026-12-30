package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Suggestions
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.keptValues
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.feature.dashboards.snapshot
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.fakes.filterVariable
import org.dr460nf1r3.dragoneye.testing.fakes.option
import org.dr460nf1r3.dragoneye.testing.fakes.switchVariable
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.dr460nf1r3.dragoneye.testing.screens.tap
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard as sampleDashboard

private const val REASON = "You can change the values when the server answers again."

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class VariableScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val screens = ScreenEnvironment()

    @Test
    fun `the app asks and shows the panels again with the value of the user`() {
        compose.open(screens, customVariable("job", listOf("node", "mysql")))
        val opened = screens.viewer.earlierResolutions.size
        compose.tap("job: node")
        compose.tap("mysql")

        val chosen = VariableValue.Chosen(listOf(option("mysql")))
        assertEquals(mapOf("job" to chosen), screens.keptValues())
        assertEquals(opened + 1, screens.viewer.earlierResolutions.size)
    }

    @Test
    fun `the user can load the values again`() {
        val failed = VariableProblem.Failed(StackError.Unreachable)
        compose.open(screens, customVariable("job", listOf("node")).copy(problem = failed))
        val opened = screens.viewer.earlierResolutions.size
        compose.tap("job: node")
        compose.tap("Try again")

        assertEquals(opened + 1, screens.viewer.earlierResolutions.size)
    }

    @Test
    fun `the data source of the dashboard has the labels of a filter`() {
        screens.variableEditor.labels = Outcome.Success(Suggestions(listOf("zone")))
        compose.open(screens, filterVariable())
        compose.tap("filters: None")
        compose.tap("Add filter")

        compose.onNodeWithText("zone").assertIsDisplayed()
    }

    @Test
    fun `the values of a snapshot are readable and cannot change`() {
        openSaved(switchVariable("debug"), customVariable("job", listOf("node", "mysql")))
        compose.tap("node")

        compose.onNodeWithText(REASON).assertIsDisplayed()
        compose.onNode(hasText("debug") and hasText("Off")).assertIsDisplayed().assertIsNotEnabled()
        compose.onNodeWithText("job").assertIsNotEnabled().performClick()
        compose.settle()
        compose.onAllNodesWithText("mysql").assertCountEquals(0)
    }

    @Test
    fun `the only variable of a snapshot does not open its options`() {
        openSaved(customVariable("job", listOf("node", "mysql")))
        compose.tap("job: node")

        compose.onNodeWithText(REASON).assertIsDisplayed()
        compose.onAllNodesWithText("mysql").assertCountEquals(0)
    }

    @Test
    fun `a button above the panels has the main value and opens the list of all variables`() {
        compose.open(screens, switchVariable("debug"), customVariable("job", listOf("node", "mysql")))
        compose.onNodeWithContentDescription("job: node, 1 more variable").assertIsDisplayed()

        compose.tap("node")
        compose.tap("debug")
        compose.tap("job")
        compose.tap("mysql")

        assertEquals(setOf("debug", "job"), screens.keptValues().keys)
        compose.onNodeWithText("Variables").assertIsDisplayed()
        compose.tap("Reset")
        assertEquals(emptyMap<String, VariableValue>(), screens.keptValues())
    }

    private fun openSaved(vararg variables: ResolvedVariable) {
        val saved = snapshot(sampleDashboard(row(panel("cpu"))))
        val old = saved.copy(resolved = saved.resolved.copy(variables = variables.toList()))
        screens.viewer.opened = Outcome.Success(OpenDashboard.Snapshot(old))
        compose.openServed(screens)
    }
}
