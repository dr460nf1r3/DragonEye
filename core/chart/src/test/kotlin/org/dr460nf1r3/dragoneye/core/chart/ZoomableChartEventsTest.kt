package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import org.dr460nf1r3.dragoneye.core.chart.event.SAMPLE_EVENTS
import org.dr460nf1r3.dragoneye.core.chart.event.alert
import org.dr460nf1r3.dragoneye.core.chart.event.annotation
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_START
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.Instant

/** The marks of the events and the hold, which are the same for each chart with a time axis. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
internal class ZoomableChartEventsTest(
    private val type: ZoomableChartTest.ChartType,
) {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a finger that lifts at the same place adds an annotation at its time and not at the next value`() {
        val shown = ShownChart(compose, type.scene, canAdd = true)

        shown.node.performTouchInput { hold(x = 0.6f) }

        val (start, end) = shown.added.single()
        assertTrue("$start", start in time(minutes = 85)..time(minutes = 115))
        assertEquals(null, end)
        assertEquals(listOf(HapticFeedbackType.LongPress), shown.haptics.felt)
    }

    @Test
    fun `a finger that trembles still holds`() {
        val shown = ShownChart(compose, type.scene, canAdd = true)

        shown.node.performTouchInput { hold(x = 0.6f) { moveBy(Offset(x = viewConfiguration.touchSlop / 2, y = 0f)) } }

        assertEquals(1, shown.added.size)
    }

    @Test
    fun `a finger that moves after a hold marks a range for the button`() {
        val shown = chartWithRange()

        assertEquals("The movement must not open the form", emptyList<Any>(), shown.added)
        compose.onNodeWithText("Add annotation").assertIsDisplayed().performClick()
        shown.assertRange()
        assertEquals(SAMPLE_RANGE, shown.viewport)
    }

    @Test
    fun `the button for a range disappears with the next cursor`() {
        val shown = chartWithRange()

        shown.node.performTouchInput { click(Offset(x = width * 0.95f, y = height * 0.3f)) }

        compose.onNodeWithText("Add annotation").assertDoesNotExist()
    }

    @Test
    fun `a hold only moves the cursor without the permission`() {
        val shown = ShownChart(compose, type.scene, events = SAMPLE_EVENTS)

        shown.node.performTouchInput { hold(x = 0.6f) }

        assertEquals(emptyList<Any>(), shown.added)
        assertEquals(listOf(type.tick), shown.haptics.felt)
        assertEquals(false, "Add annotation" in shown.actions())
    }

    @Test
    fun `one finger still moves the time with the permission`() {
        val shown = ShownChart(compose = compose, scene = type.scene, canAdd = true, events = SAMPLE_EVENTS)

        shown.node.performTouchInput { swipeRight() }

        assertNotEquals(SAMPLE_RANGE, shown.viewport)
        assertEquals(emptyList<Any>(), shown.added)
    }

    @Test
    fun `a tap on a mark shows all events at this place`() {
        val near = annotation(90, text = "First")
        val closer = annotation(95, text = "Second")
        val around = alert(start = 60, end = 120)
        val far = annotation(10)
        val shown = ShownChart(compose, type.scene, events = listOf(near, closer, around, far))

        shown.node.performTouchInput {
            click(Offset(x = xOf(shown, 92), y = height - MARKS_FROM_BOTTOM * density))
        }

        assertEquals(listOf(listOf(near, closer, around)), shown.shownEvents)
        assertEquals("The tap must not move the cursor", emptyList<Any>(), shown.haptics.felt)
    }

    @Test
    fun `a tap beside the marks moves the cursor`() {
        val shown = ShownChart(compose, type.scene, events = listOf(annotation(10)))

        shown.node.performTouchInput { click(Offset(x = width * 0.7f, y = height - MARKS_FROM_BOTTOM * density)) }
        shown.node.performTouchInput { click(Offset(x = xOf(shown, 10), y = height * 0.2f)) }

        assertEquals(emptyList<Any>(), shown.shownEvents)
        assertTrue("${shown.haptics.felt}", shown.haptics.felt.isNotEmpty())
    }

    @Test
    fun `a screen reader hears the events, shows them and adds one in the middle`() {
        val shown = ShownChart(compose = compose, scene = type.scene, canAdd = true, events = SAMPLE_EVENTS)

        assertTrue(shown.description(), "3 annotations. Firing alerts: QueueFull, SlowQueue" in shown.description())
        shown.perform("Show annotations and alerts")
        assertEquals(listOf(SAMPLE_EVENTS), shown.shownEvents)

        shown.perform("Add annotation")
        assertEquals(listOf(time(minutes = 90) to null), shown.added)
    }

    @Test
    fun `the events outside of the visible time have no command`() {
        val shown = ShownChart(compose, type.scene, events = listOf(annotation(10)))
        assertTrue("Show annotations and alerts" in shown.actions())

        shown.viewport = minutes(from = 60, to = 120)
        compose.waitForIdle()

        assertEquals(false, "Show annotations and alerts" in shown.actions())
    }

    @Test
    fun `a refresh during a hold does not move its time`() {
        val shown = ShownChart(compose, type.scene, canAdd = true)
        shown.node.performTouchInput { press(x = 0.6f) }
        shown.viewport = minutes(from = 60, to = 240)
        compose.waitForIdle()
        shown.node.performTouchInput { up() }

        val (start) = shown.added.single()
        assertTrue("$start", start in time(minutes = 85)..time(minutes = 115))
    }

    @Test
    fun `a refresh after a movement does not move its range`() {
        val shown = ShownChart(compose, type.scene, canAdd = true)
        shown.node.performTouchInput {
            press(x = 0.8f)
            moveTo(from = 0.7f, to = 0.5f)
        }
        shown.viewport = minutes(from = 60, to = 240)
        compose.waitForIdle()
        shown.node.performTouchInput { up() }

        compose.onNodeWithText("Add annotation").performClick()
        shown.assertRange()
    }

    @Test
    fun `the legend names what happened at the cursor`() {
        val shown = ShownChart(compose, type.scene, events = SAMPLE_EVENTS)

        repeat(2) { shown.perform("Next value") }
        compose.onNodeWithText("QueueFull is firing").assertIsDisplayed()
        compose.onNodeWithText("Restarted the queue").assertDoesNotExist()

        shown.perform("Next value")
        compose.onNodeWithText("Maintenance of the node").assertIsDisplayed()
    }

    // The finger went from 80 % to 50 % of the width.
    private fun ShownChart.assertRange() {
        val (start, end) = added.single()
        assertTrue("$added", start in time(minutes = 60)..time(minutes = 95))
        assertTrue("$added", checkNotNull(end) in time(minutes = 130)..time(minutes = 155))
    }

    private fun chartWithRange(): ShownChart =
        ShownChart(compose, type.scene, canAdd = true).also { shown ->
            shown.node.performTouchInput { hold(x = 0.8f) { moveTo(from = 0.7f, to = 0.5f) } }
        }

    private fun TouchInjectionScope.moveTo(
        from: Float,
        to: Float,
    ) {
        listOf(from, to).forEach { moveTo(Offset(x = width * it, y = height * 0.3f)) }
    }

    private fun TouchInjectionScope.hold(
        x: Float,
        movement: TouchInjectionScope.() -> Unit = {},
    ) {
        press(x)
        movement()
        up()
    }

    private fun TouchInjectionScope.press(x: Float) {
        down(Offset(x = width * x, y = height * 0.3f))
        advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
        move()
    }

    // The labels of the axis take a part of the width, and it is small enough for a target of 48 dp.
    private fun TouchInjectionScope.xOf(
        shown: ShownChart,
        minutes: Long,
    ): Float {
        val left = LABELS_WIDTH * density
        return left + (width - left) * minutes / shown.length.toMinutes()
    }

    private fun time(minutes: Long): Instant = SAMPLE_START + Duration.ofMinutes(minutes)

    private companion object {
        const val MARKS_FROM_BOTTOM = 50f
        const val LABELS_WIDTH = 36f

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun types() = listOf(ZoomableChartTest.ChartType.TIME_SERIES, ZoomableChartTest.ChartType.STATE_TIMELINE)
    }
}
