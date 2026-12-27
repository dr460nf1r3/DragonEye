package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DownsamplingTest {
    private val flatWithSpikes =
        List(10_000) { index ->
            val value = mapOf(4321 to 99.0, 4322 to -99.0)[index] ?: 1.0
            PlotPoint(time = index.toLong(), base = 0.0, top = value)
        }

    @Test
    fun `keeps the extremes`() {
        val result = flatWithSpikes.downsample(0L..9999, columns = 100)

        assertTrue("${result.size} points", result.size <= 400)
        assertEquals(99.0, result.maxOf { it.top }, 0.0)
        assertEquals(-99.0, result.minOf { it.top }, 0.0)
        assertEquals(result.sortedBy { it.time }, result)
    }

    @Test
    fun `keeps the ends of the line`() {
        val result = flatWithSpikes.downsample(0L..9999, columns = 100)

        assertEquals(0L, result.first().time)
        assertEquals(9999L, result.last().time)
    }

    @Test
    fun `keeps one point on each side of the window`() {
        val result = pointsOf(1.0, 2.0, 3.0, 4.0, 5.0, 6.0).downsample(2L..3, columns = 100)

        assertEquals(listOf(1L, 2L, 3L, 4L), result.map { it.time })
    }

    @Test
    fun `keeps the line that crosses a window without a sample`() {
        val points = listOf(0L, 100L).map { PlotPoint(time = it, base = 0.0, top = 1.0) }

        assertEquals(points, points.downsample(40L..60, columns = 100))
    }

    @Test
    fun `has nothing outside the window`() {
        assertEquals(emptyList<PlotPoint>(), emptyList<PlotPoint>().downsample(0L..10, columns = 5))
        assertEquals(1, pointsOf(1.0, 2.0, 3.0).downsample(50L..60, columns = 5).size)
    }

    @Test
    fun `does not change a short line`() {
        val points = pointsOf(1.0, 5.0, 2.0)

        assertEquals(points, points.downsample(0L..2, columns = 100))
        assertEquals(points, points.downsample(0L..2, columns = 0))
    }
}
