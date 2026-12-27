package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_START
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class ZoomableTimeSeriesTest {
    @get:Rule
    val compose = createComposeRule()

    private var viewport by mutableStateOf(SAMPLE_RANGE)
    private val length get() = Duration.between(viewport.start, viewport.end)
    private val chart get() = compose.onNodeWithContentDescription("queue", substring = true)

    @Before
    fun showChart() {
        val values = List(4) { 10.0 * (it + 1) }
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                ZoomableTimeSeries(
                    panel = samplePanel(PanelContent.TimeSeries(SAMPLE_LEGEND)),
                    data = sampleData(sampleSeries("queue", values, step = Duration.ofHours(1))),
                    viewport = viewport,
                    onViewportChange = { viewport = it },
                    zone = ZoneOffset.UTC,
                )
            }
        }
    }

    @Test
    fun `two fingers apart show a shorter time`() {
        chart.performTouchInput { pinch(from = -40f, to = -160f) }

        assertTrue(viewport.toString(), length < Duration.ofMinutes(90))
        assertTrue(viewport.toString(), viewport.start > SAMPLE_RANGE.start && viewport.end < SAMPLE_RANGE.end)
    }

    @Test
    fun `two fingers together show a longer time`() {
        chart.performTouchInput { pinch(from = -160f, to = -40f) }

        assertTrue(viewport.toString(), length > Duration.ofHours(5))
    }

    @Test
    fun `one finger moves the time and keeps its length`() {
        chart.performTouchInput { swipeRight() }
        assertTrue(viewport.toString(), viewport.end < SAMPLE_RANGE.end)

        chart.performTouchInput { swipeLeft() }
        chart.performTouchInput { swipeLeft() }
        assertTrue(viewport.toString(), viewport.start > SAMPLE_RANGE.start)
        assertEquals(Duration.ofHours(3), length)
    }

    @Test
    fun `a tap shows the values of the nearest sample`() {
        compose.onNodeWithText("40").assertIsDisplayed()

        chart.performTouchInput { click(Offset(x = width * 0.4f, y = centerY)) }

        compose.onNodeWithText("20").assertIsDisplayed()
        compose.onNodeWithText("2026-03-10 10:00:00").assertIsDisplayed()
    }

    @Test
    fun `a finger that stays takes the cursor with it`() {
        chart.performTouchInput {
            longPressAt(Offset(x = width * 0.4f, y = centerY))
            moveTo(Offset(x = width * 0.7f, y = centerY))
            moveTo(Offset(x = width * 0.72f, y = centerY))
            up()
        }

        compose.onNodeWithText("30").assertIsDisplayed()
        assertEquals(SAMPLE_RANGE, viewport)
    }

    @Test
    fun `a screen reader has the gestures as actions`() {
        perform("Zoom in")
        assertEquals(range(minutes = 45L to 135L), viewport)

        perform("Show later time")
        assertEquals(range(minutes = 90L to 180L), viewport)

        perform("Show earlier time")
        perform("Zoom out")
        assertEquals(SAMPLE_RANGE, viewport)
    }

    private fun perform(label: String) {
        val actions = chart.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        compose.runOnIdle { actions.single { it.label == label }.action() }
        compose.waitForIdle()
    }

    private fun range(minutes: Pair<Long, Long>) =
        TimeRange(
            start = SAMPLE_START + Duration.ofMinutes(minutes.first),
            end = SAMPLE_START + Duration.ofMinutes(minutes.second),
        )

    private fun TouchInjectionScope.longPressAt(position: Offset) {
        down(position)
        advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
    }

    private fun TouchInjectionScope.pinch(
        from: Float,
        to: Float,
    ) {
        pinch(
            start0 = center + Offset(x = from, y = 0f),
            end0 = center + Offset(x = to, y = 0f),
            start1 = center - Offset(x = from, y = 0f),
            end1 = center - Offset(x = to, y = 0f),
        )
    }
}
