package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.event.AlertMark
import org.dr460nf1r3.dragoneye.core.chart.event.AnnotationMark
import org.dr460nf1r3.dragoneye.core.chart.event.EventMarks
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private const val WIDTH = 300
private const val TIMES = 30_000L

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EventSceneTest {
    private val colors = ChartColors(lightColorScheme())
    private val frame = PlotFrame(Rect(left = 0f, top = 0f, right = WIDTH.toFloat(), bottom = 100f), 0L..TIMES)

    @Test
    fun `thousands of annotations have one line for each pixel`() {
        val marks = EventMarks(annotations = List(6_000) { AnnotationMark(start = it * 5L, end = null, color = BLUE) })

        val drawn = drawn(marks)

        assertTrue("${drawn.lines.size} lines", drawn.lines.size in WIDTH - 1..WIDTH + 1)
    }

    @Test
    fun `thousands of ranges have one area for each pixel`() {
        val marks = EventMarks(annotations = List(6_000) { AnnotationMark(it * 5L, end = it * 5L + 1, color = BLUE) })

        assertTrue(drawn(marks).rects.size <= WIDTH * 4 + 4)
    }

    @Test
    fun `of the alerts at one pixel the worst one is there, and it is above its neighbours`() {
        val alerts =
            List(60) { index ->
                val severity = if (index == 1) Severity.CRITICAL else Severity.INFO
                AlertMark(start = index * 20L, end = index * 20L + 10, isFiring = true, severity = severity)
            }

        val scene = Density(1f).eventScene(EventMarks(alerts = alerts), frame, colors)

        assertTrue("${scene.alerts.size} alerts", scene.alerts.size <= 13)
        assertEquals(Severity.CRITICAL, scene.alerts.last().severity)
    }

    private fun drawn(marks: EventMarks): DrawnShapes {
        val scene = Density(1f).eventScene(marks, frame, colors)
        return DrawnShapes.drawn(Size(width = WIDTH.toFloat(), height = 120f)) {
            drawEvents(scene, frame.area)
            drawEventStrip(scene, top = 100f, surface = colors.surface)
        }
    }

    private companion object {
        val BLUE = ChartColor.Hue(200.0)
    }
}
