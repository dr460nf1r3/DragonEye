package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import org.dr460nf1r3.dragoneye.core.chart.event.SAMPLE_EVENTS
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration

/** Each chart with a time axis has the same gestures, so each test runs for each of them. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
internal class ZoomableChartTest(
    private val type: ChartType,
) {
    @get:Rule
    val compose = createComposeRule()

    private val shown by lazy { ShownChart(compose, type.scene) }
    private val chart get() = shown.node

    @Test
    fun `two fingers apart show a shorter time`() {
        chart.performTouchInput { pinch(from = -40f, to = -160f) }

        val viewport = shown.viewport
        assertTrue("$viewport", shown.length < Duration.ofMinutes(90))
        assertTrue("$viewport", viewport.start > SAMPLE_RANGE.start && viewport.end < SAMPLE_RANGE.end)
    }

    @Test
    fun `two fingers together show a longer time`() {
        chart.performTouchInput { pinch(from = -160f, to = -40f) }

        assertTrue("${shown.viewport}", shown.length > Duration.ofHours(5))
    }

    @Test
    fun `one finger moves the time and keeps its length`() {
        chart.performTouchInput { swipeRight() }
        assertTrue("${shown.viewport}", shown.viewport.end < SAMPLE_RANGE.end)

        chart.performTouchInput { swipeLeft() }
        chart.performTouchInput { swipeLeft() }
        assertTrue("${shown.viewport}", shown.viewport.start > SAMPLE_RANGE.start)
        assertEquals(Duration.ofHours(3), shown.length)
    }

    @Test
    fun `a tap shows the values at that time`() {
        chart.performTouchInput { click(Offset(x = width * 0.5f, y = centerY)) }

        compose.onAllNodesWithText(type.second).onLast().assertIsDisplayed()
        val place = compose.onNodeWithText("2026-03-10 10:", substring = true).assertIsDisplayed()
        place.assert(hasContentDescription(": ${type.second}", substring = true))
        assertEquals(listOf(type.tick), shown.haptics.felt)
    }

    @Test
    fun `a finger that stays takes the cursor with it, and only feels another value`() {
        chart.performTouchInput {
            down(Offset(x = width * 0.5f, y = centerY))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveTo(Offset(x = width * 0.72f, y = centerY))
            moveTo(Offset(x = width * 0.73f, y = centerY))
            up()
        }

        compose.onNodeWithText("2026-03-10 11:", substring = true).assertIsDisplayed()
        assertEquals(List(2) { type.tick }, shown.haptics.felt)
        assertEquals(SAMPLE_RANGE, shown.viewport)
    }

    @Test
    fun `a mouse shows the values under it without a haptic until it leaves`() {
        chart.performMouseInput { moveTo(Offset(x = width * 0.5f, y = centerY)) }
        compose.onNodeWithText("2026-03-10 10:", substring = true).assertIsDisplayed()

        chart.performMouseInput { exit() }
        compose.onNodeWithText("Last").assertIsDisplayed()
        assertEquals(emptyList<HapticFeedbackType>(), shown.haptics.felt)
    }

    @Test
    fun `a screen reader has the gestures as actions`() {
        shown.perform("Zoom in")
        assertEquals(minutes(from = 45, to = 135), shown.viewport)

        shown.perform("Show later time")
        assertEquals(minutes(from = 90, to = 180), shown.viewport)

        shown.perform("Show earlier time")
        shown.perform("Zoom out")
        assertEquals(SAMPLE_RANGE, shown.viewport)

        repeat(2) { shown.perform("Next value") }
        compose.onNodeWithText("2026-03-10 10:00:00").assertIsDisplayed()
        shown.perform("Hide the cursor")
        compose.onNodeWithText("Last").assertIsDisplayed()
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

    @Test
    fun `only the types with events of Grafana name and show them`() {
        val shown = ShownChart(compose = compose, scene = type.scene, canAdd = true, events = SAMPLE_EVENTS)
        val hasEvents = type != ChartType.STATUS_HISTORY

        repeat(2) { shown.perform("Next value") }

        assertEquals(hasEvents, "Show annotations and alerts" in shown.actions())
        assertEquals(hasEvents, "Add annotation" in shown.actions())
        assertEquals(hasEvents, "QueueFull" in shown.description())
        assertEquals(hasEvents, compose.onAllNodesWithText("QueueFull is firing").fetchSemanticsNodes().isNotEmpty())
    }

    /** The [second] value is the one from 10:00 to 11:00. */
    enum class ChartType(
        val scene: PanelScene,
        val second: String,
        val tick: HapticFeedbackType,
    ) {
        TIME_SERIES(HOURLY, "20", HapticFeedbackType.SegmentFrequentTick),
        STATE_TIMELINE(OUTAGE, "Down", HapticFeedbackType.SegmentTick),
        STATUS_HISTORY(OUTAGE_HISTORY, "Down", HapticFeedbackType.SegmentFrequentTick),
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun types() = ChartType.entries
    }
}
