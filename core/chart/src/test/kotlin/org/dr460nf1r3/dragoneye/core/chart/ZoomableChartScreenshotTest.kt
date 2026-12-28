package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.captureRoboImage
import org.dr460nf1r3.dragoneye.core.chart.event.SAMPLE_EVENTS
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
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

    @Test
    @Config(qualifiers = "w400dp-h700dp-notnight")
    fun events() {
        captureCursor("events", events = SAMPLE_EVENTS)
    }

    @Test
    @Config(qualifiers = "w400dp-h700dp-night")
    fun eventsOnTimeline() {
        captureCursor("timeline_events", scene = "state_timeline", events = SAMPLE_EVENTS)
    }

    @Test
    @Config(qualifiers = "w400dp-h700dp-notnight", fontScale = 2f)
    fun rangeWithLargeText() {
        captureCursor("events_range_large_text", events = SAMPLE_EVENTS) {
            down(Offset(x = width * 0.4f, y = height * 0.3f))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveTo(Offset(x = width * 0.65f, y = height * 0.3f))
            up()
        }
    }

    private fun captureCursor(
        name: String,
        scene: String = "time_series_gaps",
        hasFocus: Boolean = false,
        events: List<ChartEvent> = emptyList(),
        touch: TouchInjectionScope.() -> Unit = { click() },
    ) {
        val content = (SCENES + TIMELINE_SCENES + HISTOGRAM_SCENES + HEATMAP_SCENES).getValue(scene)
        val chart =
            ShownChart(
                compose = compose,
                scene = content.copy(panel = content.panel.copy(title = "Chart")),
                canAdd = events.isNotEmpty(),
                events = events,
            ).node
        chart.performTouchInput(touch)
        if (hasFocus) chart.performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onRoot().captureRoboImage("src/test/screenshots/zoomable_$name.png")
    }
}
