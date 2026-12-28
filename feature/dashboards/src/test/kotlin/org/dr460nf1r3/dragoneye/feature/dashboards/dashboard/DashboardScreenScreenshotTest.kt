package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.CONTENT
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.OFFLINE
import org.dr460nf1r3.dragoneye.feature.dashboards.SMALL_TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.WORKING
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedChoice
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedDashboards
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.option
import org.dr460nf1r3.dragoneye.feature.dashboards.summary
import org.dr460nf1r3.dragoneye.feature.dashboards.variable.VariableChoice
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class DashboardScreenScreenshotTest {
    @Test
    fun phone() = screen("Dashboard_phone", CONTENT)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = screen("Dashboard_dark", CONTENT)

    @Test
    @Config(qualifiers = SMALL_TABLET)
    fun twoColumns() = screen("Dashboard_two_columns", CONTENT)

    @Test
    @Config(qualifiers = TABLET)
    fun grid() = screen("Dashboard_grid", CONTENT)

    @Test
    fun working() = screen("Dashboard_working", WORKING)

    @Test
    @Config(qualifiers = TABLET)
    fun workingGrid() = screen("Dashboard_working_grid", WORKING)

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = screen("Dashboard_large_font", CONTENT)

    @Test
    fun empty() =
        screen("Dashboard_empty", CONTENT.copy(rows = emptyList(), variables = emptyList(), links = emptyList()))

    @Test
    fun error() = screen("Dashboard_error", DashboardState.Failed(StackError.Unreachable))

    @Test
    fun signedOut() {
        val hidden = CONTENT.results.mapValues { PanelResult(error = StackError.SignedOut) }
        screen("Dashboard_signed_out", CONTENT.copy(results = hidden, time = null, problem = StackError.SignedOut))
    }

    @Test
    fun snapshot() = screen("Dashboard_snapshot", OFFLINE)

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun snapshotGermanDark() = screen("Dashboard_snapshot_german_dark", OFFLINE)

    @Test
    @Config(fontScale = 2f)
    fun snapshotLargeFont() = screen("Dashboard_snapshot_large_font", OFFLINE)

    @Test
    @Config(qualifiers = TABLET)
    fun snapshotGrid() = screen("Dashboard_snapshot_grid", OFFLINE)

    @Test
    fun severalValues() = picture("Variable_several") { VariableChoice(CONTENT.variables.first(), onChoose = {}) }

    @Test
    fun typedValue() =
        picture("Variable_typed") {
            val variable = Variable.Textbox(name = "filter", label = "Filter", isHidden = false, saved = null)
            VariableChoice(ResolvedVariable(variable, emptyList(), VariableValue.Chosen(listOf(option("web-.*")))), {})
        }

    @Test
    fun variableProblem() = screen("Dashboard_variable_problem", CONTENT.copy(variables = listOf(REFUSED)))

    @Test
    fun missingOptions() = picture("Variable_missing_options") { VariableChoice(REFUSED, onChoose = {}) }

    @Test
    fun linkedDashboards() =
        picture("Link_several") {
            val dashboards =
                listOf(summary("disks", title = "Disks", folder = "Linux"), summary("network", title = "Network"))
            LinkedChoice(LinkedDashboards.Found("Linux", dashboards, DashboardStart()), onOpen = {})
        }

    private fun screen(
        name: String,
        state: DashboardState,
    ) = picture(name) { AtTime(NOW) { DashboardScreen(state, onBack = {}, onAction = {}) } }

    private companion object {
        val REFUSED =
            CONTENT.variables.last().copy(
                problem = VariableProblem.Failed(StackError.RegexRefused("/(web+)+$/", isSlow = true)),
            )
    }
}
