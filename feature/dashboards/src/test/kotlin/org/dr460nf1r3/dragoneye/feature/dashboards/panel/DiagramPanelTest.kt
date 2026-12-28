package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardRoute
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.ready
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val DESCRIPTION = "2 nodes, 0 edges"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class DiagramPanelTest {
    @get:Rule
    val compose = createComposeRule()

    private val graph = PanelKey("graph")
    private val screens = ScreenEnvironment()
    private val opened = mutableListOf<PanelKey>()

    @Before
    fun serve() {
        val texts = mapOf("id" to listOf("shop", "stock"), "icon" to listOf("cube", ""))
        val fields =
            texts.map { (name, values) ->
                Field(name = name, labels = emptyMap(), displayName = null, column = Column.Texts(values))
            }
        val data = PanelData(listOf(Frame("nodes", null, fields)), errors = emptyMap())
        val others = Array(8) { panel("panel $it") }
        screens.serve(dashboard(row(panel(key = graph.value, content = NodeGraphContent()), *others)))
        screens.viewer.panelStates.value = mapOf(graph to ready().copy(data = data))
    }

    @Test
    fun `a swipe on a diagram scrolls the dashboard`() {
        showDashboard()

        compose.onNodeWithContentDescription(DESCRIPTION).performTouchInput {
            swipeUp(startY = bottom, endY = top - 1_000)
        }
        compose.settle()

        compose.onNodeWithContentDescription(DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `a tap on a diagram opens it`() {
        showDashboard()

        compose.onNodeWithContentDescription(DESCRIPTION).performTouchInput {
            down(center)
            up()
        }

        assertEquals(listOf(graph), opened)
    }

    @Test
    fun `the whole screen has the list of the elements`() {
        val viewModel = screens.panel(graph.value)
        compose.setContent {
            Themed {
                FullScreenPanelRoute(
                    uid = UID,
                    panel = graph.value,
                    onBack = {},
                    onSignIn = {},
                    onOpenQuery = {},
                    onOpenDashboard = {},
                    onUseList = {},
                    viewModel = viewModel,
                )
            }
        }
        waitFor(hasText("List"))

        compose.onNodeWithText("List").performClick()
        compose.onNodeWithText("stock").assertIsDisplayed()
    }

    @Test
    fun `an icon comes from the Grafana of the profile`() {
        showDashboard()

        assertEquals(setOf(SAMPLE_PROFILE.id to "img/icons/unicons/cube.svg"), screens.files.requests.toSet())
    }

    private fun showDashboard() {
        val viewModel = screens.dashboard()
        compose.setContent {
            Themed {
                DashboardRoute(
                    key = DashboardKey(UID),
                    onBack = {},
                    onOpenPanel = { opened += it },
                    onOpenDashboard = {},
                    onSignIn = {},
                    onUseList = {},
                    viewModel = viewModel,
                )
            }
        }
        waitFor(hasContentDescription(DESCRIPTION))
    }

    // The picture is ready on another thread.
    private fun waitFor(matcher: SemanticsMatcher) {
        compose.settle()
        compose.waitUntil { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }
}
