package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.CONTENT
import org.dr460nf1r3.dragoneye.feature.dashboards.LAST_3_HOURS
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.RANGE
import org.dr460nf1r3.dragoneye.feature.dashboards.SMALL_TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.UTC
import org.dr460nf1r3.dragoneye.feature.dashboards.WORKING
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedChoice
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedDashboards
import org.dr460nf1r3.dragoneye.feature.dashboards.open.SnapshotAge
import org.dr460nf1r3.dragoneye.feature.dashboards.option
import org.dr460nf1r3.dragoneye.feature.dashboards.summary
import org.dr460nf1r3.dragoneye.feature.dashboards.time.TimeChoice
import org.dr460nf1r3.dragoneye.feature.dashboards.variable.VariableChoice
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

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
    fun signedOut() = screen("Dashboard_signed_out", CONTENT.copy(problem = StackError.SignedOut))

    @Test
    fun snapshot() {
        val age = SnapshotAge(takenAt = NOW - Duration.ofMinutes(20), now = NOW)
        screen("Dashboard_snapshot", CONTENT.copy(snapshot = age, results = CONTENT.results - PanelKey("disk")))
    }

    @Test
    fun quickTime() =
        picture("Time_quick") { TimeChoice(window = LAST_3_HOURS, period = RANGE, zone = UTC, onChoose = {}) }

    @Test
    fun absoluteTime() =
        picture("Time_absolute") {
            TimeChoice(window = LAST_3_HOURS.copy(to = "now-1m"), period = RANGE, zone = UTC, onChoose = {})
        }

    @Test
    fun severalValues() = picture("Variable_several") { VariableChoice(CONTENT.variables.first(), onChoose = {}) }

    @Test
    fun typedValue() =
        picture("Variable_typed") {
            val variable = Variable.Textbox(name = "filter", label = "Filter", isHidden = false, saved = null)
            VariableChoice(ResolvedVariable(variable, emptyList(), VariableValue.Chosen(listOf(option("web-.*")))), {})
        }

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
    ) = picture(name) { DashboardScreen(state, onBack = {}, onAction = {}) }
}
