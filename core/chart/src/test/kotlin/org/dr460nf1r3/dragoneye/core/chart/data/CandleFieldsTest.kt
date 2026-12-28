package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent.Value
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Times
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Ported from public/app/plugins/panel/candlestick/fields.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
class CandleFieldsTest {
    private val prices =
        arrayOf("low" to 1.0, "high" to 9.0, "open" to 4.0, "close" to 7.0, "volume" to 70.0, "extra" to 5.0)

    @Test
    fun `a time and numbers are required`() {
        assertNull(find(frameOf(columnOf("open", Numbers(listOf(1.0))))))
        assertNull(find(frameOf(timesOf(2), columnOf("open", Column.Texts(listOf("a", "b"))))))
        assertNull(find())
    }

    @Test
    fun `finds the usual names in each case`() {
        val found = checkNotNull(find(rowOf("a" to 1.0, "min" to 1.0, "MAX" to 1.0, "v" to 1.0)))

        val names = Value.entries.zip(listOf("a", "MAX", "min", "Next open", "v")).toMap()
        assertEquals(names, found.values.mapValues { it.value.name })
    }

    @Test
    fun `one series gives each candle the value of the next row`() {
        val found = checkNotNull(find(frameOf(timesOf(3), columnOf("value", Numbers(listOf(4.0, 5.0, 6.0))))))

        val open = listOf(4.0, 5.0, 6.0)
        assertEquals(listOf(open, open, open, listOf(5.0, 6.0, 6.0)), PRICES.map(found::numbersOf))
        assertEquals(listOf("value", "Next open"), found.shown.map { it.name })
    }

    @Test
    fun `a missing open value is the close value before it`() {
        val found = checkNotNull(find(frameOf(timesOf(3), columnOf("close", Numbers(listOf(1.0, 2.0, 3.0))))))

        assertEquals(listOf(1.0, 1.0, 2.0), found.numbersOf(Value.OPEN))
        assertEquals(listOf(1.0, 2.0, 3.0), found.numbersOf(Value.CLOSE))
        assertEquals("Previous close", found.values.getValue(Value.OPEN).name)
    }

    @Test
    fun `the volume alone has no highest and lowest value`() {
        val content = CandlestickContent(NO_LEGEND, hasPrice = false, isShowingAllFields = true)
        val found = checkNotNull(find(rowOf(*prices), content = content))

        assertEquals(setOf(Value.OPEN, Value.CLOSE, Value.VOLUME), found.values.keys)
        assertEquals(listOf("open", "close", "volume", "low", "high", "extra"), found.shown.map { it.name })
    }

    @Test
    fun `candles alone have no volume`() {
        val found = checkNotNull(find(rowOf(*prices), content = CandlestickContent(NO_LEGEND, hasVolume = false)))

        assertEquals(listOf("open", "high", "low", "close"), found.shown.map { it.name })
        assertEquals(PRICES.toSet(), found.values.keys)
    }

    @Test
    fun `the names of the dashboard come first, and a wrong one makes no value up`() {
        val named = CandlestickContent(NO_LEGEND, fields = mapOf(Value.OPEN to "extra", Value.CLOSE to "low"))
        val found = checkNotNull(find(rowOf(*prices), content = named))
        assertEquals("extra" to "low", found.values.run { getValue(Value.OPEN).name to getValue(Value.CLOSE).name })

        val wrong = CandlestickContent(NO_LEGEND, fields = mapOf(Value.CLOSE to "gone"))
        assertEquals(false, Value.CLOSE in checkNotNull(find(rowOf("open" to 1.0), content = wrong)).values)
    }

    @Test
    fun `several frames have the values of each time, in the order of time`() {
        val open =
            frameOf(columnOf("Time", Times(listOf(30, 10, null))), columnOf("open", Numbers(listOf(3.0, 1.0, 9.0))))
        val close = frameOf(columnOf("Time", Times(listOf(10, 20))), columnOf("close", Numbers(listOf(5.0, 6.0))))

        val found = checkNotNull(find(open, close))

        assertEquals(listOf(10L, 20L, 30L), found.times)
        assertEquals(listOf(1.0, null, 3.0), found.numbersOf(Value.OPEN))
        assertEquals(listOf(5.0, 6.0, null), found.numbersOf(Value.CLOSE))
    }

    private fun rowOf(vararg values: Pair<String, Double>): Frame =
        frameOf(timesOf(1), *values.map { (name, value) -> columnOf(name, Numbers(listOf(value))) }.toTypedArray())

    private fun find(
        vararg frames: Frame,
        content: CandlestickContent = CandlestickContent(NO_LEGEND),
    ) = candleFieldsOf(fieldsOf(*frames, panel = panelOf(content)), content, DERIVED_NAMES)
}

internal val DERIVED_NAMES = DerivedNames(nextOpen = "Next open", previousClose = "Previous close")

private val PRICES = listOf(Value.OPEN, Value.HIGH, Value.LOW, Value.CLOSE)

private fun CandleFields.numbersOf(value: Value) = (values.getValue(value).field.column as Numbers).values
