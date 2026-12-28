package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot.Omission
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.LAST_3_HOURS
import org.dr460nf1r3.dragoneye.feature.dashboards.LEGEND
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.UNSUPPORTED
import org.dr460nf1r3.dragoneye.feature.dashboards.assertRefreshIsFelt
import org.dr460nf1r3.dragoneye.feature.dashboards.customVariable
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.data
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.FIRING
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingAction
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.alerts
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.answer
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.starred
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.ready
import org.dr460nf1r3.dragoneye.feature.dashboards.resolved
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.feature.dashboards.serveOnlyKept
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.snapshot
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration
import kotlin.time.Duration.Companion.seconds

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class DashboardScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val restoration = StateRestorationTester(compose)
    private val cpu = PanelKey("cpu")
    private val screens = ScreenEnvironment()
    private val viewer = screens.viewer
    private val opened = mutableListOf<PanelKey>()
    private val haptics = FeltHaptics()
    private val used = mutableListOf<ListingAction>()
    private val dashboards = mutableListOf<ResolvedLink.Target>()
    private var signIns = 0

    @Test
    fun `the user feels a refresh`() {
        show()

        compose.assertRefreshIsFelt(haptics)
    }

    @Test
    fun `a quick time asks for the data of that time`() {
        show()
        compose.onNodeWithContentDescription("Time range: Last 3 hours").performClick()
        compose.settle()
        compose.onNodeWithText("Last 24 hours").performClick()
        compose.settle()

        assertEquals(TimeWindow(from = "now-24h", to = "now"), viewer.views.last().window)
        compose.onNodeWithContentDescription("Time range: Last 24 hours").assertIsDisplayed()
    }

    @Test
    fun `an absolute time starts with the time on the screen`() {
        viewer.panelStates.value = mapOf(cpu to ready())
        show()
        compose.onNodeWithContentDescription("Time range: Last 3 hours").performClick()
        compose.settle()
        compose.onNodeWithText("Absolute").performClick()
        compose.settle()
        compose.onNodeWithText("9:00", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Apply").performScrollTo().performClick()
        compose.settle()

        val end = NOW.toEpochMilli()
        val start = (NOW - Duration.ofHours(3)).toEpochMilli()
        assertEquals(TimeWindow(from = "$start", to = "$end"), viewer.views.last().window)
    }

    @Test
    fun `a refresh button and an interval change the queries`() {
        show()
        val views = viewer.views.size
        compose.onNodeWithContentDescription("Refresh").performClick()
        compose.settle()
        assertEquals(views + 1, viewer.views.size)

        compose.onNodeWithContentDescription("Refresh interval").performClick()
        compose.settle()
        compose.onNodeWithText("30s").performClick()
        compose.settle()
        assertEquals(30.seconds, viewer.views.last().refresh)
    }

    @Test
    fun `a variable with several values applies them together`() {
        val job = customVariable("job", listOf("node", "mysql", "redis"), isMulti = true)
        val chosen = valuesAfterOpening(job)
        compose.onNodeWithText("node").performClick()
        compose.onNodeWithText("Apply").assertIsNotEnabled()
        compose.onNodeWithText("mysql").performClick()
        compose.onNodeWithText("redis").performClick()
        compose.onNodeWithText("Apply").assertIsEnabled().performClick()
        compose.settle()

        assertEquals(VariableValue.Chosen(job.options.drop(1)), chosen.last())
    }

    @Test
    fun `all values and one value exclude each other`() {
        val job = customVariable("job", listOf("node", "mysql"), isMulti = true)
        val chosen = valuesAfterOpening(job)
        compose.onNodeWithText("All").performClick()
        compose.onNodeWithText("Apply").performClick()
        compose.settle()

        assertEquals(VariableValue.All, chosen.last())
    }

    @Test
    fun `the user types the value of a text box`() {
        val old = VariableValue.Chosen(listOf(VariableOption(text = "node", value = "node")))
        val job = Variable.Textbox(name = "job", label = null, isHidden = false, saved = null)
        val chosen = valuesAfterOpening(ResolvedVariable(job, emptyList(), old))
        compose.onNode(hasSetTextAction()).performTextReplacement("api")
        compose.onNodeWithText("Apply").performClick()
        compose.settle()

        assertEquals(VariableValue.Chosen(listOf(VariableOption(text = "api", value = "api"))), chosen.last())
    }

    @Test
    fun `a variable without its options says why`() {
        val refused = VariableProblem.Failed(StackError.RegexRefused("/(/", isSlow = false))
        valuesAfterOpening(customVariable("job", listOf("node")).copy(problem = refused))

        compose.onNodeWithContentDescription("The options of this variable are missing").assertExists()
        compose.onNodeWithText("The app cannot read the regular expression /(/.").assertIsDisplayed()
    }

    @Test
    fun `a text box can be empty`() {
        val empty = VariableValue.Chosen(listOf(VariableOption(text = "", value = "")))
        val note = Variable.Textbox(name = "note", label = null, isHidden = false, saved = null)
        viewer.resolution = { dashboard, _ ->
            Outcome.Success(resolved(dashboard, ResolvedVariable(note, emptyList(), empty)))
        }
        show()

        compose.onNodeWithText("note: None").assertIsDisplayed()
    }

    @Test
    fun `a row hides and shows its panels`() {
        show(
            row(panel(key = "cpu", title = "CPU")),
            row(panel(key = "memory", title = "Used"), title = "Memory", isCollapsed = true),
        )
        compose.onAllNodesWithText("Used").assertCountEquals(0)

        compose.onNodeWithText("Memory").performClick()
        compose.settle()

        compose.onNodeWithText("Used").assertExists()
    }

    @Test
    fun `an ended session offers the login and hides the data of a user who is not known`() {
        viewer.panelStates.value = mapOf(cpu to ready())
        show()
        viewer.panelStates.value = mapOf(cpu to PanelState.Failed(StackError.SignedOut))
        compose.settle()

        compose.onAllNodesWithText("Saved just now", substring = true).assertCountEquals(0)
        compose.onNodeWithText("Sign in").performClick()
        assertEquals(1, signIns)
    }

    @Test
    fun `a snapshot shows its age and names the panels that it does not have`() {
        val source = dashboard(row(panel("cpu"), panel("memory"), panel("disk"), panel("journal")))
        val panels = listOf("cpu", "memory", "disk", "journal").map(::PanelKey)
        viewer.kept =
            snapshot(source, panels = mapOf(cpu to data()), takenAt = NOW - Duration.ofMinutes(20))
                .copy(omitted = mapOf(panels[2] to Omission.TOO_LARGE, panels[3] to Omission.CONFIDENTIAL))
        viewer.opened = Outcome.Failure(StackError.Unreachable)
        open()

        compose.onNodeWithText("Server not reachable").assertIsDisplayed()
        compose.onAllNodesWithText("Saved 20 minutes ago", substring = true).onFirst().assertIsDisplayed()
        listOf("Not in the saved data", "Too large to save", "Only metrics are saved").forEach { text ->
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text))
        }
    }

    @Test
    fun `without a connection the user cannot choose what the phone does not have`() {
        val job = customVariable("job", listOf("node", "mysql"))
        val saved = snapshot(dashboard(row(panel("cpu"))), panels = mapOf(cpu to data()))
        viewer.serveOnlyKept(saved.copy(resolved = saved.resolved.copy(variables = listOf(job))))
        open()

        val reason = "Not available until the server answers again"
        compose.onNodeWithText("job: node").assertIsNotEnabled().assert(hasStateDescription(reason))
        compose
            .onNodeWithContentDescription("Time range: Last 3 hours")
            .assertIsNotEnabled()
            .assert(hasStateDescription(reason))
        compose
            .onNodeWithContentDescription("Refresh interval")
            .assertIsNotEnabled()
            .assert(hasStateDescription("Off. $reason"))
        compose.onNodeWithContentDescription("Refresh").assertIsEnabled()
        compose.onNodeWithText("You can change the time", substring = true).assertExists()
    }

    @Test
    fun `an unsupported panel names its type`() {
        show(row(panel(key = "map", title = "Map", content = UNSUPPORTED)))

        compose.onNodeWithText("acme-map", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the scroll position and an open sheet survive a restart of the screen`() {
        show(row(*Array(10) { panel("panel $it") }))
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("panel 9"))
        compose.onNodeWithContentDescription("Time range: Last 3 hours").performClick()
        compose.settle()

        restoration.emulateSavedInstanceStateRestore()
        compose.settle()

        compose.onNodeWithText("Until now").assertIsDisplayed()
        compose.onNodeWithText("panel 9").assertIsDisplayed()
    }

    @Test
    fun `only the panels on the screen are queried, and a tap opens one`() {
        show(row(*Array(10) { panel("panel $it") }))

        assertTrue(PanelKey("panel 0") in viewer.views.last().widths)
        assertTrue(PanelKey("panel 9") !in viewer.views.last().widths)
        compose.onAllNodesWithText("panel 0").onFirst().performClick()
        assertEquals(listOf(PanelKey("panel 0")), opened)
    }

    @Test
    fun `a panel with a column for each sample asks for as many as fit`() {
        show(row(panel(key = "checks", content = StatusHistoryContent(LEGEND)), panel("cpu")))
        val widths = viewer.views.last().widths

        assertEquals(widths.getValue(PanelKey("cpu")) / 8, widths[PanelKey("checks")])
    }

    @Test
    fun `a panel that the user scrolls away is not queried again`() {
        show(row(*Array(10) { panel("panel $it") }))

        compose.onNode(hasScrollToIndexAction() and hasAnyDescendant(hasText("panel 0"))).performScrollToIndex(9)
        compose.settle()

        assertTrue(PanelKey("panel 9") in viewer.views.last().widths)
        assertTrue(PanelKey("panel 0") !in viewer.views.last().widths)
    }

    @Test
    fun `a tap on a row of a list does not open the panel`() {
        screens.viewer.panelStates.value = mapOf(PanelKey("alerts") to answer(alerts(FIRING)))
        show(row(panel(key = "alerts", content = AlertListContent())))

        compose.onNodeWithText("TargetDown").performClick()
        compose.settle()

        assertEquals(listOf(ListingAction.OpenAlerts(mapOf("alertname" to "TargetDown") + FIRING.labels)), used)
        assertEquals(emptyList<PanelKey>(), opened)
    }

    @Test
    fun `an entry of a dashboard list opens with the time of this dashboard`() {
        screens.viewer.panelStates.value = mapOf(PanelKey("list") to answer(starred("disks")))
        show(row(panel(key = "list", content = DashboardListContent())))

        compose.onNodeWithText("disks").performClick()
        compose.settle()

        assertEquals(listOf(ResolvedLink.Target.OneDashboard("disks", DashboardStart(LAST_3_HOURS))), dashboards)
    }

    private fun valuesAfterOpening(variable: ResolvedVariable): List<VariableValue?> {
        val chosen = mutableListOf<VariableValue?>()
        viewer.resolution = { dashboard, selection ->
            chosen += selection.values[variable.variable.name]
            Outcome.Success(resolved(dashboard, variable))
        }
        show()
        compose.onNodeWithText("job: node").performClick()
        compose.settle()
        return chosen
    }

    private fun show(vararg rows: Row = arrayOf(row(panel(key = "cpu", title = "CPU")))) {
        screens.serve(dashboard(*rows))
        open()
    }

    private fun open() {
        val viewModel = screens.dashboard()
        restoration.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                AtTime(NOW) {
                    CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                        DashboardRoute(
                            key = DashboardKey(UID),
                            onBack = {},
                            onOpenPanel = { opened += it },
                            onOpenDashboard = { dashboards += it },
                            onSignIn = { signIns++ },
                            onUseList = { used += it },
                            viewModel = viewModel,
                        )
                    }
                }
            }
        }
        compose.settle()
    }
}
