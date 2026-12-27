package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.lifecycle.SavedStateHandle
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.LAST_3_HOURS
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.ready
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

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
    private var backs = 0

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
    fun `the description opens on a tap`() {
        show()
        compose.onNodeWithContentDescription("Description of the panel").performClick()
        compose.settle()

        compose.onNodeWithText("Busy time").assertIsDisplayed()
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
        val viewModel = screens.panel(key.value, saved)
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                FullScreenPanelRoute(
                    uid = UID,
                    panel = key.value,
                    onBack = { backs++ },
                    onSignIn = {},
                    viewModel = viewModel,
                )
            }
        }
        compose.settle()
    }
}
