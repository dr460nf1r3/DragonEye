package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Rect
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.chart.math.LinearScale
import org.dr460nf1r3.dragoneye.core.chart.math.PlotPoint
import org.junit.Assert.assertEquals
import org.junit.Test

private const val EXACT = 1e-3f

/** The bars as Grafana documents them: around their time, with a part of the distance as the width. */
class SeriesBarsTest {
    @Test
    fun `a bar has six tenths of the smallest distance`() {
        val bars = barsAt(20, 40, 100)

        assertEquals(listOf(14f, 34f, 94f), bars.map { it.left })
        assertEquals(listOf(12f, 12f, 12f), bars.map { it.width })
    }

    @Test
    fun `the width has limits`() {
        assertEquals(30f, barsAt(50).single().width, EXACT)
        assertEquals(1f, barsAt(50, 51).first().width, EXACT)
    }

    @Test
    fun `a negative value goes down from its base`() {
        val point = PlotPoint(time = 50, base = 0.0, top = -5.0)

        val bar = barsOf(points = listOf(point), frame = FRAME, scale = SCALE, sizes = SIZES).single()
        assertEquals(50f to 75f, bar.top to bar.bottom)
    }

    private fun barsAt(vararg times: Long): List<Rect> =
        barsOf(
            points = times.map { PlotPoint(time = it, base = 0.0, top = 5.0) },
            frame = FRAME,
            scale = SCALE,
            sizes = SIZES,
        )

    private companion object {
        val FRAME = PlotFrame(Rect(left = 0f, top = 0f, right = 100f, bottom = 100f), window = 0L..100L)
        val SCALE = LinearScale(Bounds(min = -10.0, max = 10.0))
        val SIZES = ShapeSizes(pointDiameter = 3f, maxBarWidth = 30f)
    }
}
