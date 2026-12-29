package org.dr460nf1r3.dragoneye.core.chart.plot

import org.dr460nf1r3.dragoneye.core.chart.data.DERIVED_NAMES
import org.dr460nf1r3.dragoneye.core.chart.data.NO_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.data.TrendData
import org.dr460nf1r3.dragoneye.core.chart.data.candlestickOf
import org.dr460nf1r3.dragoneye.core.chart.data.columnOf
import org.dr460nf1r3.dragoneye.core.chart.data.cursorStops
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.frameOf
import org.dr460nf1r3.dragoneye.core.chart.data.seenIn
import org.dr460nf1r3.dragoneye.core.chart.data.timesOf
import org.dr460nf1r3.dragoneye.core.chart.data.trendOf
import org.dr460nf1r3.dragoneye.core.chart.data.xyChartOf
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent.Series
import org.dr460nf1r3.dragoneye.testing.fakes.cpuTimeOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin
import kotlin.time.Duration.Companion.seconds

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

    @Test
    fun `an XY chart with the most rows is ready soon, and has a limit for its points`() {
        val columns =
            Array(5) { index -> columnOf("y$index", Numbers(List(ROWS) { sin(it * 0.7) * index + it % 1_000 })) }
        val series = Series(size = Matcher.ByName("y3"), color = Matcher.ByName("y4"))
        val content = XyChartContent(NO_LEGEND, series = listOf(series))
        val fields = fieldsOf(frameOf(*columns))

        val chart = within(seconds = 6) { checkNotNull(xyChartOf(fields, content, ENGLISH_UTC)) }

        assertEquals(400_000, chart.total)
        assertEquals(20_000, chart.ordered.size)
    }

    @Test
    fun `a candlestick panel with the most rows is ready soon, and draws groups of candles`() {
        val names = listOf("open", "high", "low", "close", "volume")
        val columns = names.map { name -> columnOf(name, Numbers(List(ROWS) { it % 1_000.0 })) }
        val fields = fieldsOf(frameOf(timesOf(ROWS, step = 1_000), *columns.toTypedArray()))

        val chart =
            within(seconds = 6) {
                checkNotNull(candlestickOf(fields, CandlestickContent(NO_LEGEND), DERIVED_NAMES))
            }
        val seen = within(seconds = 3) { chart.seenIn(0L..ROWS * 1_000L).apply { model.cursorStops() } }

        assertEquals(1_000, seen.candles.size)
    }

    private fun <T> within(
        seconds: Int,
        calculate: () -> T,
    ): T {
        val result: T
        val needed = cpuTimeOf { result = calculate() }
        assertTrue("The calculation needed $needed", needed < seconds.seconds)
        return result
    }

    private companion object {
        const val ROWS = 200_000
    }
}
