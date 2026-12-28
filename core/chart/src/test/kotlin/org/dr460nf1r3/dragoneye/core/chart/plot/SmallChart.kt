package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.chart.PanelScene
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertTrue

private const val DASHBOARD = "dashboard"

/** The chart as a dashboard shows it. */
internal fun ComposeContentTestRule.showSmall(scene: PanelScene) {
    setContent { DragonEyeTheme(isMotionRemoved = true) { PanelChart(scene.panel, scene.data) } }
}

/** A chart that keeps the touch would stop the dashboard around it. */
internal fun ComposeContentTestRule.assertDashboardScrolls(scene: PanelScene) {
    val state = ScrollState(initial = 0)
    setContent {
        DragonEyeTheme(isMotionRemoved = true) {
            Column(Modifier.testTag(DASHBOARD).size(400.dp).verticalScroll(state)) {
                repeat(4) { PanelChart(scene.panel, scene.data) }
            }
        }
    }

    onNodeWithTag(DASHBOARD).performTouchInput { swipeUp(startY = 200f, endY = 20f) }

    runOnIdle { assertTrue("${state.value}", state.value > 0) }
}
