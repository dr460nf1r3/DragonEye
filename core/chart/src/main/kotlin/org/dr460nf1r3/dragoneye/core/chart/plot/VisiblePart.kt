package org.dr460nf1r3.dragoneye.core.chart.plot

import org.dr460nf1r3.dragoneye.core.chart.data.Candlestick
import org.dr460nf1r3.dragoneye.core.chart.data.CursorStops
import org.dr460nf1r3.dragoneye.core.chart.data.SeenCandles
import org.dr460nf1r3.dragoneye.core.chart.data.cursorStops
import org.dr460nf1r3.dragoneye.core.chart.panel.CursorRow
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.panel.cursorRows

/** What the panel shows of its candles, with the values and the places for the cursor. */
internal data class VisiblePart(
    val candles: SeenCandles,
    val rows: StableList<CursorRow>,
    val stops: CursorStops,
)

internal fun Candlestick.visiblePart(window: LongRange): VisiblePart {
    val candles = seenIn(window)
    return VisiblePart(candles = candles, rows = candles.model.cursorRows(), stops = candles.model.cursorStops())
}
