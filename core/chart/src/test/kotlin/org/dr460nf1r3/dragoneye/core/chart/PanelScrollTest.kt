package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneOffset

/** The gestures of a panel are only for the whole screen, so a finger on it moves the dashboard. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
internal class PanelScrollTest(
    private val type: String,
) {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a finger on the panel scrolls the dashboard`() {
        val (panel, data) = SCROLLED.getValue(type)
        val state = LazyListState()
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                LazyColumn(state = state) {
                    items(4) {
                        Box(Modifier.size(width = 400.dp, height = 300.dp)) {
                            PanelChart(panel = panel, data = data, range = SAMPLE_RANGE, zone = ZoneOffset.UTC)
                        }
                    }
                }
            }
        }
        compose
            .onAllNodesWithContentDescription(panel.title, substring = true)
            .onFirst()
            .performTouchInput { swipeUp() }

        compose.runOnIdle { assertTrue("$state", state.canScrollBackward) }
    }

    companion object {
        private val SCROLLED =
            mapOf("status history" to OUTAGE_HISTORY, "histogram" to FEW_VALUES, "heatmap" to FEW_BUCKETS)

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun types() = SCROLLED.keys.toList()
    }
}
