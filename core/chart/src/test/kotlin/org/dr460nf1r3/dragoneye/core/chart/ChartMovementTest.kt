package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTouchInput
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration
import kotlin.math.abs

private const val STEPS = 10

/** The time below a finger stays below it. A hold adds an annotation, so it says which time is below the finger. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
internal class ChartMovementTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var shown: ShownChart

    @Before
    fun show() {
        shown = ShownChart(compose, HOURLY, canAdd = true)
    }

    @Test
    fun `several movements between two frames move the chart by their sum`() = assertFollows(frameMillis = 0)

    @Test
    fun `a movement in each frame moves the chart with the finger`() = assertFollows(frameMillis = 16)

    @Test
    fun `several movements of two fingers between two frames zoom by all of them`() = assertZooms(frameMillis = 0)

    @Test
    fun `a movement of two fingers in each frame keeps the time below each of them`() = assertZooms(frameMillis = 16)

    @Test
    fun `a zoom beside the plot keeps the time below the fingers`() {
        val before = timeAt(0.3f)
        shown.node.performTouchInput {
            fingers(first = 0.02f, second = 0.3f)
            move(from = 0.02f to 0.3f, to = 0.02f to 0.8f, frameMillis = 0)
            lift()
        }

        assertSameTime(expected = before, actual = timeAt(0.8f))
    }

    @Test
    fun `fingers that go beyond the longest time and back have their times below them again`() {
        val year = Duration.ofDays(3_000)
        shown.viewport = TimeRange(start = SAMPLE_RANGE.end - year, end = SAMPLE_RANGE.end)
        val before = timeAt(0.3f) to timeAt(0.8f)

        shown.node.performTouchInput {
            fingers(first = 0.3f, second = 0.8f)
            move(from = 0.3f to 0.8f, to = 0.5f to 0.6f, frameMillis = 16)
        }
        assertEquals(Duration.ofDays(3_660), shown.length)
        shown.node.performTouchInput {
            move(from = 0.5f to 0.6f, to = 0.3f to 0.8f, frameMillis = 16)
            lift()
        }

        assertSameTime(expected = before.first, actual = timeAt(0.3f))
        assertSameTime(expected = before.second, actual = timeAt(0.8f))
    }

    @Test
    fun `a finger that lifts does not move the time below the other one`() {
        val before = timeAt(0.3f)
        shown.node.performTouchInput {
            fingers(first = 0.3f, second = 0.6f)
            move(from = 0.3f to 0.6f, to = 0.4f to 0.9f, frameMillis = 0)
            up(1)
            moveTo(0, Offset(x = width * 0.7f, y = centerY), delayMillis = 0)
            up(0)
        }

        assertSameTime(expected = before, actual = timeAt(0.7f))
    }

    private fun assertFollows(frameMillis: Long) {
        val before = timeAt(0.8f)
        shown.node.performTouchInput {
            down(Offset(x = width * 0.8f, y = centerY))
            repeat(STEPS) { moveBy(Offset(x = -width * 0.5f / STEPS, y = 0f), frameMillis) }
            up()
        }

        assertSameTime(expected = before, actual = timeAt(0.3f))
        assertEquals(Duration.ofHours(3), shown.length)
    }

    private fun assertZooms(frameMillis: Long) {
        val before = timeAt(0.4f) to timeAt(0.6f)
        shown.node.performTouchInput {
            fingers(first = 0.4f, second = 0.6f)
            move(from = 0.4f to 0.6f, to = 0.2f to 0.9f, frameMillis = frameMillis)
            lift()
        }

        assertSameTime(expected = before.first, actual = timeAt(0.2f))
        assertSameTime(expected = before.second, actual = timeAt(0.9f))
    }

    private fun timeAt(share: Float): Long {
        shown.added.clear()
        shown.node.performTouchInput {
            down(Offset(x = width * share, y = centerY))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            up()
        }
        compose.waitForIdle()
        return shown.added
            .single()
            .first
            .toEpochMilli()
    }

    private fun assertSameTime(
        expected: Long,
        actual: Long,
    ) {
        val pixels = abs(actual - expected).toDouble() / shown.length.toMillis() * CHART_WIDTH
        assertTrue("the time is $pixels pixels beside the finger", pixels < 1)
    }

    private fun TouchInjectionScope.fingers(
        first: Float,
        second: Float,
    ) {
        down(0, Offset(x = width * first, y = centerY))
        down(1, Offset(x = width * second, y = centerY))
    }

    private fun TouchInjectionScope.move(
        from: Pair<Float, Float>,
        to: Pair<Float, Float>,
        frameMillis: Long,
    ) = repeat(STEPS) { step ->
        val share = (step + 1f) / STEPS
        updatePointerTo(0, Offset(x = width * (from.first + (to.first - from.first) * share), y = centerY))
        updatePointerTo(1, Offset(x = width * (from.second + (to.second - from.second) * share), y = centerY))
        move(frameMillis)
    }

    private fun TouchInjectionScope.lift() {
        up(0)
        up(1)
    }

    private companion object {
        const val CHART_WIDTH = 376
    }
}
