package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.ui.geometry.Rect
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.math.ViewReach
import org.junit.Assert.assertEquals
import org.junit.Test

class ChartGripTest {
    private val area = Rect(left = 0f, top = 0f, right = 100f, bottom = 10f)
    private val reach = ViewReach(lengths = 100L..1_000, bounds = 0L..1_000)

    @Test
    fun `fingers that come back from beyond an end of the axis have the same place below them`() {
        val grip = ChartGrip(PlotFrame(area, 0L..500), focus = 0.5, spread = 0f)

        assertEquals(0L..500, grip.windowFor(focus = 0.9, spread = 0f, reach = reach))
        assertEquals(0L..500, grip.windowFor(focus = 0.5, spread = 0f, reach = reach))
        assertEquals(50L..550, grip.windowFor(focus = 0.4, spread = 0f, reach = reach))
    }

    @Test
    fun `at the shortest window the fingers still move the chart`() {
        val grip = ChartGrip(PlotFrame(area, 200L..600), focus = 0.5, spread = 10f)

        assertEquals(350L..450, grip.windowFor(focus = 0.5, spread = 1_000f, reach = reach))
        assertEquals(330L..430, grip.windowFor(focus = 0.7, spread = 1_000f, reach = reach))
    }

    @Test
    fun `the space for half of a sample beside the window keeps the place below the fingers`() {
        val frame = PlotFrame(area, 100L..500, margin = 50)
        val grip = ChartGrip(frame, focus = 0.25, spread = 10f)

        val shown = frame.movedTo(grip.windowFor(focus = 0.75, spread = 20f, reach = reach))

        assertEquals(200L, shown.window.last - shown.window.first)
        assertEquals(200L, shown.time(75f))
    }
}
