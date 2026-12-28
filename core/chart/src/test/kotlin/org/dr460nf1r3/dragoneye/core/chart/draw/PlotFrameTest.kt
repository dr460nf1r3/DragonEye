package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Rect
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.chart.math.LogScale
import org.dr460nf1r3.dragoneye.core.chart.math.PlotPoint
import org.junit.Assert.assertEquals
import org.junit.Test

class PlotFrameTest {
    private val frame = PlotFrame(Rect(left = 0f, top = 0f, right = 100f, bottom = 100f), window = 0L..100L)
    private val scale = LogScale(Bounds(min = 1.0, max = 100.0))

    @Test
    fun `zero has no place on a logarithmic axis, and a bar still starts at its lower end`() {
        assertEquals(listOf(50f, Float.NaN, Float.NaN), listOf(10.0, 0.0, -1.0).map { frame.yOf(it, scale) })

        val point = PlotPoint(time = 50, base = 0.0, top = 10.0)
        val sizes = ShapeSizes(pointDiameter = 3f, maxBarWidth = 30f)
        val bar = barsOf(points = listOf(point), frame = frame, scale = scale, sizes = sizes).single()
        assertEquals(50f to 100f, bar.top to bar.bottom)
    }
}
