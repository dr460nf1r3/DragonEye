package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ZoomableChartScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = "w400dp-h700dp-notnight")
    fun light() {
        captureCursor("light")
    }

    @Test
    @Config(qualifiers = "w400dp-h700dp-night")
    fun dark() {
        captureCursor("dark")
    }

    @Test
    @Config(qualifiers = "ar-rXB-w400dp-h700dp-notnight", fontScale = 2f)
    fun largeTextFromRightToLeft() {
        captureCursor("large_text_rtl")
    }

    @Test
    @Config(qualifiers = "w400dp-h700dp-notnight")
    fun timelineLight() {
        captureCursor("timeline_light", scene = "state_timeline")
    }

    @Test
    @Config(qualifiers = "w400dp-h700dp-night")
    fun timelineDark() {
        captureCursor("timeline_dark", scene = "state_timeline_thresholds")
    }

    @Test
    @Config(qualifiers = "w400dp-h700dp-notnight")
    fun statusHistoryLight() {
        captureCursor("status_history_light", scene = "status_history")
    }

    @Test
    @Config(qualifiers = "w400dp-h700dp-notnight")
    fun histogramLight() {
        captureCursor("histogram_light", scene = "histogram")
    }

    @Test
    @Config(qualifiers = "w400dp-h700dp-notnight")
    fun heatmapLight() {
        captureCursor("heatmap_light", scene = "heatmap_native")
    }

    @Test
    @Config(qualifiers = "w400dp-h700dp-notnight")
    fun keyboardFocus() {
        captureCursor("focused", hasFocus = true)
    }

    private fun captureCursor(
        name: String,
        scene: String = "time_series_gaps",
        hasFocus: Boolean = false,
    ) {
        val content = (SCENES + TIMELINE_SCENES + HISTOGRAM_SCENES + HEATMAP_SCENES).getValue(scene)
        val chart = ShownChart(compose, content.copy(panel = content.panel.copy(title = "Chart"))).node
        chart.performTouchInput { click() }
        if (hasFocus) chart.performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onRoot().captureRoboImage("src/test/screenshots/zoomable_$name.png")
    }
}
