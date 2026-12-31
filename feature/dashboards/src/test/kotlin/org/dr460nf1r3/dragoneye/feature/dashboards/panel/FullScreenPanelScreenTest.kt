package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.lifecycle.SavedStateHandle
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.address.AddressOpener
import org.dr460nf1r3.dragoneye.feature.dashboards.LAST_3_HOURS
import org.dr460nf1r3.dragoneye.feature.dashboards.LEGEND
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.RANGE
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.TIMELINE
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.UNSUPPORTED
import org.dr460nf1r3.dragoneye.feature.dashboards.assertRefreshIsFelt
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingAction
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.NOTE_WINDOW
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.QUIET
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.alerts
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.annotationOf
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.answer
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.starred
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.ready
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.testing.fakes.sampleLogs
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val CPU_QUERY = PanelExpression(refId = "A", expression = "up", isGraph = true, window = LAST_3_HOURS)

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class FullScreenPanelScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val key = PanelKey("cpu")
    private val saved = SavedStateHandle()
    private val screens =
        ScreenEnvironment().apply {
            serve(dashboard(row(panel(key = "cpu", title = "CPU").copy(description = "Busy time"))))
            viewer.panelStates.value = mapOf(key to ready())
        }
    private val opened = mutableListOf<PanelExpression>()
    private val logs = mutableListOf<PanelLogs>()
    private val haptics = FeltHaptics()
    private val used = mutableListOf<ListingAction>()
    private val dashboards = mutableListOf<String>()
    private val panels = mutableListOf<PanelKey>()
    private var backs = 0
    private val browsed = mutableListOf<String>()

    @Test
    fun `two fingers zoom, and the dashboard takes the time`() {
        show()
        pinchOpen()
        val zoomed =
            screens.viewer.views
                .last()
                .window
        assertNotEquals(LAST_3_HOURS, zoomed)

        compose.onNodeWithText("Use for dashboard").performClick()
        compose.settle()

        assertEquals(1, backs)
        assertEquals(
            zoomed,
            screens.viewer.views
                .last()
                .window,
        )
        compose.onAllNodesWithText("Reset zoom").assertCountEquals(0)
    }

    @Test
    fun `two fingers zoom a state timeline too`() {
        screens.serve(dashboard(row(panel(key = "cpu", title = "CPU", content = TIMELINE))))
        show()
        pinchOpen()

        assertNotEquals(
            LAST_3_HOURS,
            screens.viewer.views
                .last()
                .window,
        )
    }

    @Test
    fun `a touch on a log line opens its labels`() {
        screens.serve(dashboard(row(panel(key = "cpu", title = "Log", content = PanelContent.Logs()))))
        screens.viewer.panelStates.value = mapOf(key to PanelState.Ready(sampleLogs(RANGE.end), RANGE, RANGE.end))
        show()
        compose.onNodeWithText("disk almost full", substring = true).performClick()
        compose.settle()

        compose.onNode(hasText("job") and hasText("grafana")).assertIsDisplayed()
    }

    @Test
    fun `a panel with a column for each sample asks for as many as fit`() {
        screens.serve(dashboard(row(panel(key = "cpu", content = StatusHistoryContent(LEGEND)))))
        show()
        val columns =
            screens.viewer.views
                .last()
                .widths
                .getValue(key)

        assertTrue("$columns", columns in 40..50)
    }

    @Test
    fun `the user feels a refresh`() {
        show()

        compose.assertRefreshIsFelt(haptics)
    }

    @Test
    fun `the buttons below the chart have the same size and fill the line`() {
        show()
        pinchOpen()
        val (reset, apply) =
            listOf("Reset zoom", "Use for dashboard").map { text ->
                compose.onNodeWithText(text).getUnclippedBoundsInRoot()
            }

        assertEquals(reset.width.value, apply.width.value, 1f)
        assertEquals(reset.height, apply.height)
        assertEquals(16f to 384f, reset.left.value to apply.right.value)
    }

    @Test
    fun `reset shows the time of the dashboard`() {
        show()
        pinchOpen()
        compose.onNodeWithText("Reset zoom").performClick()
        compose.settle()

        assertEquals(
            LAST_3_HOURS,
            screens.viewer.views
                .last()
                .window,
        )
        compose.onAllNodesWithText("Use for dashboard").assertCountEquals(0)
    }

    @Test
    fun `a tap shows the value at the cursor`() {
        show()
        val before = compose.onAllNodesWithText("10:", substring = true).fetchSemanticsNodes().size
        chart().performTouchInput {
            down(center)
            up()
        }
        compose.settle()

        assertNotEquals(before, compose.onAllNodesWithText("10:", substring = true).fetchSemanticsNodes().size)
    }

    @Test
    fun `a failed refresh keeps the chart and says so`() {
        show()
        screens.viewer.panelStates.value = mapOf(key to PanelState.Failed(StackError.Unreachable))
        compose.settle()

        chart().assertIsDisplayed()
        compose.onNodeWithText("Server not reachable. Data from", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the panel names the queries without the filter of the user`() {
        screens.viewer.panelStates.value = mapOf(key to ready().copy(unfiltered = listOf("A", "C")))
        show()

        compose.onNodeWithText("A filter is missing").assertIsDisplayed()
        compose.onNodeWithText("these queries: A, C.", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the browser opens a panel that the app cannot draw`() {
        screens.serve(dashboard(row(panel(key = "cpu", title = "Map", content = UNSUPPORTED))))
        show()
        compose.onNodeWithText("Open in Grafana").performClick()

        val address = browsed.single()
        assertTrue(address, "/d/" in address && "viewPanel=panel-cpu&from=now-3h&to=now" in address)
    }

    @Test
    fun `the description opens on a tap`() {
        show()
        compose.onNodeWithContentDescription("Description of the panel").performClick()
        compose.settle()

        compose.onNodeWithText("Busy time").assertIsDisplayed()
    }

    @Test
    fun `the only query of a panel opens at once`() {
        screens.viewer.queries = listOf(CPU_QUERY)
        show()
        compose.onNodeWithContentDescription("Open in the query console").performClick()

        assertEquals(listOf(CPU_QUERY), opened)
    }

    @Test
    fun `the user chooses one of several queries, and it has the time of the zoom`() {
        screens.viewer.queries = listOf(CPU_QUERY, CPU_QUERY.copy(refId = "B", expression = "node_load1"))
        show()
        pinchOpen()
        compose.onNodeWithContentDescription("Open in the query console").performClick()
        compose.onNodeWithText("B: node_load1").performClick()

        val zoomed =
            screens.viewer.views
                .last()
                .window
        assertNotEquals(LAST_3_HOURS, zoomed)
        assertEquals(listOf("node_load1" to zoomed), opened.map { it.expression to it.window })
    }

    @Test
    fun `a panel without a query for Prometheus has no way to the console`() {
        show()
        compose.onNodeWithContentDescription("Open in the query console").assertDoesNotExist()
    }

    @Test
    fun `a list has all of its rows, which can be used`() {
        screens.serve(dashboard(row(panel(key = "cpu", content = AlertListContent()))))
        screens.viewer.panelStates.value = mapOf(key to answer(alerts(QUIET)))
        show()

        compose.onAllNodesWithText("Mar 10", substring = true).assertCountEquals(0)
        compose.onNodeWithText("CertificateExpires").performClick()

        assertEquals(listOf(ListingAction.OpenRule("CertificateExpires")), used)
    }

    @Test
    fun `a link of a list opens another dashboard, or goes back to this one`() {
        screens.serve(dashboard(row(panel(key = "cpu", content = DashboardListContent()))))
        screens.viewer.panelStates.value = mapOf(key to answer(starred("disks", UID)))
        show()

        listOf("disks", UID).forEach { compose.onNodeWithText(it).performClick() }

        assertEquals(listOf("disks"), dashboards)
        assertEquals(1, backs)
    }

    @Test
    fun `an annotation of this dashboard opens its panel at its time`() {
        screens.serve(dashboard(row(panel(key = "cpu", content = AnnotationListContent()))))
        screens.viewer.panelStates.value =
            mapOf(key to answer(annotationOf(text = "Release", uid = UID, panel = PanelKey("disk"))))
        show()

        compose.onNodeWithText("Release").performClick()
        compose.settle()

        val window =
            screens.viewer.views
                .last()
                .window
        assertEquals(NOTE_WINDOW, window)
        assertEquals(listOf(PanelKey("disk")) to 0, panels to backs)
    }

    @Test
    fun `an error of the whole server is there only once`() {
        screens.viewer.panelStates.value = mapOf(key to PanelState.Failed(StackError.Unreachable))
        show()

        compose.onNodeWithText("Server not reachable").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertIsDisplayed()
    }

    @Test
    fun `the menu opens the logs with the time of the zoom`() {
        screens.viewer.logs = { listOf(PanelLogs.Related("up", it)) }
        show()
        pinchOpen()
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Show logs").performClick()

        val zoomed =
            screens.viewer.views
                .last()
                .window
        assertNotEquals(LAST_3_HOURS, zoomed)
        assertEquals(listOf<PanelLogs>(PanelLogs.Related("up", zoomed)), logs)
    }

    @Test
    fun `the user chooses one of several queries for lines`() {
        val lines =
            listOf("A", "B").map {
                PanelLogs.Lines(refId = it, expression = "{job=\"$it\"}", source = "loki", window = LAST_3_HOURS)
            }
        screens.viewer.logs = { lines }
        show()
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Show logs of query B").performClick()

        assertEquals(listOf<PanelLogs>(lines.last()), logs)
    }

    @Test
    fun `a panel that leads to no logs only has a way to share it`() {
        show()
        compose.onNodeWithContentDescription("More").performClick()

        compose.onNodeWithText("Show logs").assertDoesNotExist()
        compose.onNodeWithText("Share").assertIsDisplayed()
    }

    private fun chart() = compose.onNodeWithContentDescription("node-1", substring = true)

    private fun pinchOpen() {
        chart().performTouchInput {
            pinch(
                start0 = center - Offset(x = 50f, y = 0f),
                end0 = center - Offset(x = 150f, y = 0f),
                start1 = center + Offset(x = 50f, y = 0f),
                end1 = center + Offset(x = 150f, y = 0f),
            )
        }
        compose.settle()
    }

    private fun show() {
        val browser = AddressOpener { browsed += "$it" }
        val viewModel = screens.panel(key.value, saved)
        compose.setContent {
            Themed {
                AtTime(NOW) {
                    CompositionLocalProvider(LocalHapticFeedback provides haptics, LocalUriHandler provides browser) {
                        FullScreenPanelRoute(
                            uid = UID,
                            panel = key.value,
                            onBack = { backs++ },
                            onSignIn = {},
                            onOpenQuery = { opened += it },
                            onOpenDashboard = { dashboards += it.uid },
                            onOpenPanel = { panels += it },
                            onUseList = { used += it },
                            onOpenLogs = { logs += it },
                            onShowSurrounding = {},
                            viewModel = viewModel,
                        )
                    }
                }
            }
        }
        compose.settle()
    }
}
