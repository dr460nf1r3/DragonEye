package org.dr460nf1r3.dragoneye.core.chart.plot

import org.dr460nf1r3.dragoneye.core.chart.data.TrendData
import org.dr460nf1r3.dragoneye.core.chart.data.columnOf
import org.dr460nf1r3.dragoneye.core.chart.data.cursorStops
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.frameOf
import org.dr460nf1r3.dragoneye.core.chart.data.seenIn
import org.dr460nf1r3.dragoneye.core.chart.data.trendOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

/** The largest results that a transformation can give. The limits have room for a slow machine. */
class PlotSpeedTest {
    @Test
    fun `a trend with the most rows is ready soon, and its picture has few points`() {
        val x = columnOf("x", Numbers(List(ROWS) { it.toDouble() }))
        val series = Array(5) { index -> columnOf("y$index", Numbers(List(ROWS) { sin(it / 500.0) + index })) }
        val fields = fieldsOf(frameOf(x, *series))

        val trend = within(seconds = 6) { trendOf(fields, null) } as TrendData.Chart
        val seen =
            within(seconds = 2) {
                trend.model.seenIn(trend.places.window).apply { cursorStops() }
            }

        assertTrue(seen.series.all { it.extents.size in 4096..4 * 4098 })
    }

    private fun <T> within(
        seconds: Int,
        calculate: () -> T,
    ): T {
        val start = System.nanoTime()
        val result = calculate()
        val needed = (System.nanoTime() - start) / 1e9
        assertTrue("The calculation needed $needed s", needed < seconds)
        return result
    }

    private companion object {
        const val ROWS = 200_000
    }
}
