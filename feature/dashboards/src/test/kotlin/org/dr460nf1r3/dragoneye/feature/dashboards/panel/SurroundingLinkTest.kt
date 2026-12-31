package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import org.dr460nf1r3.dragoneye.core.dashboard.logs.logLines
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace
import org.dr460nf1r3.dragoneye.feature.dashboards.LAST_3_HOURS
import org.dr460nf1r3.dragoneye.feature.dashboards.RANGE
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.testing.fakes.sampleLogs
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class SurroundingLinkTest {
    @get:Rule
    val compose = createComposeRule()

    private val key = PanelKey("log")
    private val lines = sampleLogs(RANGE.end)
    private val screens =
        ScreenEnvironment().apply {
            serve(dashboard(row(panel(key = "log", title = "Log", content = PanelContent.Logs()))))
            viewer.panelStates.value = mapOf(key to PanelState.Ready(lines, RANGE, RANGE.end))
        }

    /** The panel can use another Loki than the profile. */
    @Test
    fun `a line of a panel leads to the lines around it in the data source of the panel`() {
        screens.viewer.logs =
            { listOf(PanelLogs.Lines(refId = "A", expression = "{}", source = "panel-loki", window = LAST_3_HOURS)) }
        val opened = mutableListOf<LinePlace>()
        val viewModel = screens.panel(key.value, SavedStateHandle())
        val screen = panelScreen(key, viewModel, onShowSurrounding = { opened += it })
        compose.setContent { Themed { screen() } }
        compose.settle()

        compose.onNodeWithText("disk almost full", substring = true).performClick()
        compose.settle()
        compose.onNodeWithText("Show surrounding lines").performClick()
        compose.settle()

        val line = lines.logLines().single { "disk almost full" in it.text }
        assertEquals(listOf(LinePlace("panel-loki", line)), opened)
        compose.onNodeWithText("Copy the line").assertDoesNotExist()
    }
}
