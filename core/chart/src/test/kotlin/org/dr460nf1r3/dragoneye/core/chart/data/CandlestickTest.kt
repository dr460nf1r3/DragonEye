package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.data.Candle.Direction
import org.dr460nf1r3.dragoneye.core.chart.data.Candle.Direction.DOWN
import org.dr460nf1r3.dragoneye.core.chart.data.Candle.Direction.FLAT
import org.dr460nf1r3.dragoneye.core.chart.data.Candle.Direction.UP
import org.dr460nf1r3.dragoneye.core.chart.math.AxisLength
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.chart.plot.twoCandles
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent.Value
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Times
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CandlestickTest {
    private val content = CandlestickContent(NO_LEGEND)

    @Test
    fun `a candle rises if it closes above its open value`() {
        val open = listOf(5.0, 5.0, 5.0, 5.0)
        val close = listOf(5.0, 6.0, 4.0, 5.0)

        assertEquals(listOf(FLAT, UP, DOWN, UP), directionsOf(open, close, content))
    }

    @Test
    fun `the other strategy compares with the close value before`() {
        val open = listOf(1.0, 9.0, 1.0, 1.0)
        val close = listOf(5.0, 6.0, 4.0, 4.0)
        val strategy = content.copy(direction = CandlestickContent.Direction.CLOSE_TO_CLOSE)

        assertEquals(listOf(FLAT, UP, DOWN, UP), directionsOf(open, close, strategy))
    }

    @Test
    fun `a candle without an open or a close value is left out`() {
        val chart = chartOf(rows(open = listOf(1.0, null, 3.0), close = listOf(1.0, 2.0, null)))

        assertEquals(listOf(0L), chart.candles.map { it.time })
    }

    @Test
    fun `the prices are candles, and only the other fields are lines`() {
        val all = chartOf(full(), content.copy(isShowingAllFields = true))

        assertEquals(listOf("extra"), all.lines.map { it.field.name })
        assertEquals(Candle.Price(open = 2.0, high = 9.0, low = 1.0, close = 3.0), all.candles.first().price)
        assertEquals(40.0, all.candles.first().volume)
        assertEquals(
            "short",
            all.fields.values[Value.VOLUME]?.run { options.unit },
        )
    }

    @Test
    fun `the volume alone keeps the open and the close value as lines`() {
        val chart = chartOf(full(), content.copy(hasPrice = false))

        assertEquals(listOf("open", "close"), chart.lines.map { it.field.name })
        assertEquals(listOf(null, null), chart.candles.map { it.price })
        assertNull(
            chart.volumeAxis(0L..1_000L)?.max,
        )
    }

    @Test
    fun `without a close value there are only lines`() {
        val wrong = content.copy(fields = mapOf(Value.CLOSE to "gone"))
        assertEquals(2, chartOf(full(), wrong).candles.size)

        val open = frameOf(timesOf(2), columnOf("open", Numbers(listOf(1.0, 2.0))))
        val broken = chartOf(open, wrong)
        assertEquals(0 to listOf("open"), broken.candles.size to broken.lines.map { it.field.name })
    }

    @Test
    fun `the volume has the lower part of the plot, and labels only there`() {
        val chart = chartOf(full())

        assertEquals(
            0.0 to 350.0,
            chart.volumeAxis(0L..1_000L)?.run { min to max },
        )
        assertEquals(
            50.0,
            chart.volumeAxis(0L..1_000L)?.lastLabel,
        )
        assertEquals(
            280.0,
            chart.volumeAxis(0L..999L)?.max,
        )
    }

    @Test
    fun `the axis of the prices has the highest and the lowest value`() {
        val seen = chartOf(full()).seenIn(0L..1_000L)
        val length = AxisLength(length = 100.0, minimumDistance = 30.0)
        val axis = seen.model.axes.first { it.key == seen.price?.axis }

        assertEquals(Bounds(min = 0.2, max = 9.8), axis.valueAxis(0L..1_000L, length).scale.bounds)
    }

    @Test
    fun `many candles become groups that stay the same when the chart moves`() {
        val count = 2_500
        val open = List(count) { it.toDouble() }
        val chart = chartOf(rows(open, open.map { it + 2 }))

        val seen = chart.seenIn(0L..count * 1_000L)
        assertEquals(834 to 3_000L, seen.candles.size to seen.step)
        assertEquals(Candle.Price(open = 3.0, high = 7.0, low = 3.0, close = 7.0), seen.candles[1].price)
        val moved = chart.seenIn(100_000L..count * 1_000L)
        assertEquals(99_000L, moved.candles.first().time)
        assertEquals(1_000L, chart.seenIn(0L..500_000L).step)
    }

    /** The chart moves by a half of a candle, so the number of the visible ones changes between 2,000 and 2,001. */
    @Test
    fun `a group is the same candle wherever the chart moves to`() {
        val open = List(3_000) { it.toDouble() }
        val chart = chartOf(rows(open, open))

        val first = chart.seenIn(1_000L..2_000_000L)
        assertEquals(1_001 to 2_000L, first.candles.size to first.step)
        val groups = (0L..100L).flatMap { chart.seenIn(it * 500..it * 500 + 2_000_000).candles }
        val changing = groups.groupBy { it.time }.filterValues { it.distinct().size > 1 }
        assertEquals(emptyMap<Long, List<Candle>>(), changing)
    }

    @Test
    fun `a dense part of the data still has not too many groups`() {
        val times = List(10_000) { it * 1_000L } + 1_000_000_000L
        val values = Numbers(List(times.size) { 1.0 })
        val chart =
            chartOf(frameOf(columnOf("Time", Times(times)), columnOf("open", values), columnOf("close", values)))

        assertEquals(1_000, chart.seenIn(0L..10_000_000L).candles.size)
    }

    @Test
    fun `a group has the direction of all its candles and its highest volume`() {
        val prices = listOf(5.0 to 6.0, 6.0 to 4.0, 4.0 to 4.5)
        val candles =
            prices.zip(listOf(3.0, 8.0, 1.0)) { (open, close), volume ->
                val price = Candle.Price(open = open, high = 9.0, low = 0.0, close = close)
                Candle(time = 0, price = price, volume = volume, direction = UP)
            }
        val group = candles.combined(length = 3).single()

        assertEquals(DOWN to 8.0, group.direction to group.volume)
        assertEquals(5.0 to 4.5, group.price?.run { open to close })
    }

    @Test
    fun `the dashboard decides the hues of the directions and how strong the volume is`() {
        assertEquals(ChartColor.Hue(120.0), content.colorOf(UP))
        assertEquals(ChartColor.Hue(0.0), content.colorOf(DOWN))
        assertEquals(ChartColor.Meaning(Severity.NEUTRAL), content.colorOf(FLAT))
        assertEquals(ChartColor.Hue(215.0), content.copy(up = "blue").colorOf(UP))
        assertEquals(0.5f, chartOf(full()).seenIn(0L..1_000L).volumeOpacity)
        val style = FieldOptions(graph = GraphStyle(fillOpacity = 80))
        assertEquals(0.8f, chartOf(full(), options = style).seenIn(0L..1_000L).volumeOpacity)
    }

    private fun Candlestick.volumeAxis(window: LongRange): AxisKey? = seenIn(window).volume?.axis

    private fun full(): Frame = twoCandles(step = 1_000, other = "extra")

    private fun rows(
        open: List<Double?>,
        close: List<Double?>,
    ) = frameOf(timesOf(open.size, step = 1_000), columnOf("open", Numbers(open)), columnOf("close", Numbers(close)))

    private fun directionsOf(
        open: List<Double?>,
        close: List<Double?>,
        content: CandlestickContent,
    ): List<Direction> = chartOf(rows(open, close), content).candles.map { it.direction }

    private fun chartOf(
        frame: Frame,
        content: CandlestickContent = this.content,
        options: FieldOptions = FieldOptions(),
    ): Candlestick {
        val fields = fieldsOf(frame, panel = panelOf(content, options))
        return checkNotNull(candlestickOf(fields, content, DERIVED_NAMES))
    }
}
