package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Browser
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Dashboards
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.OneDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Refused
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.PERCENT
import org.dr460nf1r3.dragoneye.feature.dashboards.STAT
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.link.RUNBOOK
import org.dr460nf1r3.dragoneye.feature.dashboards.link.assertAsksForRunbook
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.ready
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.feature.dashboards.summary
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.dr460nf1r3.dragoneye.testing.screens.tap
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val YESTERDAY = DashboardStart(TimeWindow(from = "now-1d/d", to = "now-1d/d"))
private val AUTHORED = listOf(DataLink(title = "Any", url = "/d/any"))

/** The links of a panel and of a value in it. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class PanelLinkTest {
    @get:Rule
    val compose = createComposeRule()

    private val key = PanelKey("load")
    private val opened = mutableListOf<Any>()
    private val screens =
        ScreenEnvironment().apply {
            val load = panel(key = key.value, title = "Load", content = STAT, options = PERCENT.copy(links = AUTHORED))
            serve(dashboard(row(load)))
            viewer.panelStates.value = mapOf(key to ready())
            viewer.panelLinks = listOf(ResolvedLink("Runbook", Browser(RUNBOOK)))
            viewer.pointLinks =
                listOf(
                    ResolvedLink("Page", Browser(RUNBOOK)),
                    ResolvedLink("Host", OneDashboard("host", YESTERDAY)),
                    ResolvedLink("This one", OneDashboard(UID, YESTERDAY)),
                    ResolvedLink("Several", Dashboards(listOf("os"), YESTERDAY)),
                    ResolvedLink("Scan", Refused("intent://scan")),
                )
        }

    @Before
    fun open() {
        val viewModel = screens.panel(key.value)
        val browser =
            object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                }
            }
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides browser) {
                DragonEyeTheme(isMotionRemoved = true) {
                    FullScreenPanelRoute(
                        uid = UID,
                        panel = key.value,
                        onBack = { opened += "back" },
                        onSignIn = {},
                        onOpenQuery = {},
                        onOpenDashboard = { opened += it },
                        viewModel = viewModel,
                    )
                }
            }
        }
        compose.settle()
    }

    @Test
    fun `a page of the panel only opens after the user saw its address`() {
        compose.assertAsksForRunbook(opened)
    }

    @Test
    fun `a value shows its links, and one of them opens another dashboard`() {
        tapValue()
        compose.onNodeWithText("node-1", substring = true).assertIsDisplayed()
        compose.tap("Host")

        assertEquals(
            AUTHORED to null,
            screens.viewer.points
                .single()
                .run { links to row },
        )
        assertEquals(listOf(OneDashboard("host", YESTERDAY)), opened)
        compose.onAllNodesWithText("This one").assertCountEquals(0)
    }

    @Test
    fun `a value shows a link that the app does not open, with the reason`() {
        tapValue()

        compose.onNodeWithText("Scan", substring = true).performClick().assertIsNotEnabled()
        compose.onNodeWithText("and not this address: intent://scan", substring = true).assertIsDisplayed()
        assertEquals(emptyList<Any>(), opened)
    }

    @Test
    fun `a page of a value only opens after the user saw its address`() {
        tapValue()
        compose.tap("Page")

        compose.onNodeWithText(RUNBOOK).assertIsDisplayed()
        assertEquals(emptyList<Any>(), opened)
    }

    @Test
    fun `a link to the same dashboard changes it and goes back to it`() {
        tapValue()
        compose.tap("This one")

        assertEquals(listOf("back"), opened)
        assertEquals(YESTERDAY.window, screens.viewer.windows.last())
    }

    @Test
    fun `a link to several dashboards lets the user choose`() {
        screens.catalog.summaries += summary("network", title = "Network", tags = listOf("os"))
        tapValue()
        compose.tap("Several")
        compose.tap("Network")

        assertEquals(listOf(OneDashboard("network", YESTERDAY)), opened)
    }

    private fun tapValue() {
        compose.onNode(hasText("%", substring = true) and hasClickAction()).performClick()
        compose.settle()
    }
}
