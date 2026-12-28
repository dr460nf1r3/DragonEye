package org.dr460nf1r3.dragoneye.core.chart.plot

import org.dr460nf1r3.dragoneye.core.chart.PanelScene
import org.dr460nf1r3.dragoneye.core.chart.data.columnOf
import org.dr460nf1r3.dragoneye.core.chart.data.frameOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.timesOf
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Times
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import kotlin.math.sin

/** Prices that go up and down over the whole range of the samples. */
internal fun priceRows(count: Int = 24): Frame {
    val start = SAMPLE_RANGE.start.toEpochMilli()
    val step = (SAMPLE_RANGE.end.toEpochMilli() - start) / count
    val close = List(count) { 100 + 8 * sin(it / 3.0) + it * 7 % 5 }
    val open = close.take(1) + close.dropLast(1)
    return frameOf(
        columnOf("Time", Times(List(count) { start + step / 2 + it * step })),
        columnOf("open", Numbers(open)),
        columnOf("high", Numbers(open.zip(close) { first, last -> maxOf(a = first, b = last) + 2 })),
        columnOf("low", Numbers(open.zip(close) { first, last -> minOf(a = first, b = last) - 2 })),
        columnOf("close", Numbers(close)),
        columnOf("volume", Numbers(List(count) { 500.0 + it * 131 % 400 })),
        columnOf("average", Numbers(List(count) { 101 + 8 * sin(it / 3.0 - 0.5) })),
    )
}

/** One candle that rises and one that falls, with one more field. */
internal fun twoCandles(
    step: Long,
    other: String,
): Frame =
    frameOf(
        timesOf(2, step = step),
        columnOf("open", Numbers(listOf(2.0, 3.0))),
        columnOf("high", Numbers(listOf(9.0, 8.0))),
        columnOf("low", Numbers(listOf(1.0, 2.0))),
        columnOf("close", Numbers(listOf(3.0, 2.5))),
        columnOf("volume", Numbers(listOf(40.0, 50.0))),
        columnOf(other, Numbers(listOf(5.0, 6.0))),
    )

internal fun prices(
    rows: List<Frame> = listOf(priceRows()),
    content: CandlestickContent = CandlestickContent(SAMPLE_LEGEND),
): PanelScene =
    PanelScene(panelOf(content, FieldOptions(decimals = 1), title = "Price"), sampleData(*rows.toTypedArray()))
