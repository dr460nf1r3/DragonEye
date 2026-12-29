package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent.Direction
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent.Value
import org.junit.Assert.assertEquals
import org.junit.Test

class CandlestickOptionsTest {
    @Test
    fun `reads each option`() {
        val options =
            """
            "mode": "candles", "candleStyle": "ohlcbars", "colorStrategy": "close-close", "includeAllFields": true,
            "colors": {"up": "blue", "down": "orange", "flat": "yellow"},
            "fields": {"open": "first", "volume": "trades", "high": ""}
            """.trimIndent()

        val content = parse(options)

        val expected =
            CandlestickContent(
                legend = content.legend,
                hasPrice = true,
                hasVolume = false,
                isBars = true,
                direction = Direction.CLOSE_TO_CLOSE,
                up = "blue",
                down = "orange",
                flat = "yellow",
                fields = mapOf(Value.OPEN to "first", Value.VOLUME to "trades"),
                isShowingAllFields = true,
            )
        assertEquals(expected, content)
    }

    @Test
    fun `the defaults are those of Grafana`() {
        val content = parse("")

        assertEquals(CandlestickContent(content.legend), content)
        assertEquals(listOf(true, true, false), content.run { listOf(hasPrice, hasVolume, isBars) })
        assertEquals(listOf("green", "red", "gray"), content.run { listOf(up, down, flat) })
        assertEquals(false to true, parse(""""mode": "volume"""").run { hasPrice to hasVolume })
    }

    private fun parse(options: String) =
        PanelContentParser.parse(json("""{"type": "candlestick", "options": {$options}}""")) as CandlestickContent
}
