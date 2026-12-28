package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.data.Candle.Direction
import org.dr460nf1r3.dragoneye.core.chart.format.hueOf
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.countBefore
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent.Value
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import kotlin.math.ceil

// More are narrower than a pixel of a phone.
private const val MOST_CANDLES = 1_000

// The volume has the lower part of the plot, and the prices are above it.
private const val PARTS_OF_VOLUME = 7

/** The candles of a panel, and the [model] with the axes and the additional series. */
internal class Candlestick(
    val fields: CandleFields,
    val candles: List<Candle>,
    val model: TimeSeriesModel,
    /** The smallest time between two candles, or null for a single one. */
    val step: Long?,
) {
    /** The series that are not part of the candles. */
    val lines: List<ChartSeries> = model.series.filterNot { it.isMark }

    /** What the description says about the [lines]. */
    val extents: List<FieldExtent> = lines.map { line -> line.field.extentOf(line.samples.map { it.value }) }

    val lowestPrice: Double? = candles.mapNotNull { it.price?.low }.minOrNull()

    val highestPrice: Double? = candles.mapNotNull { it.price?.high }.maxOrNull()

    /** The candles and the values that a [window] shows. Neighbours that are too narrow for the screen become one. */
    fun seenIn(window: LongRange): SeenCandles {
        val first = candles.countBefore { it.time < window.first }
        val last = candles.countBefore { it.time <= window.last }
        val length = groupLength(window, visible = last - first)
        val start = first - first % length
        val end = minOf(a = candles.size, b = (last + length - 1) / length * length)
        val visible = candles.subList(fromIndex = start, toIndex = maxOf(a = start, b = end))
        val highest = visible.mapNotNull { it.volume }.maxOrNull()?.takeIf { it > 0 && fields.hasPrice }
        val series =
            model.series.map { if (it.isOf(Value.VOLUME) && highest != null) it.withVolumeAxis(highest) else it }
        return SeenCandles(
            candles = visible.combined(length),
            step = step?.times(length),
            model = model.copy(series = series).seenIn(window),
            price = series.firstOrNull { it.isMark && it.isOf(Value.OPEN) },
            volume = series.firstOrNull { it.isMark && it.isOf(Value.VOLUME) },
        )
    }

    // While the chart moves, the number of visible candles changes by one, but the average for this time does not.
    // Only a part of the data that is much denser than the average has groups of its own length.
    private fun groupLength(
        window: LongRange,
        visible: Int,
    ): Int {
        val time = if (candles.isEmpty()) 0L else candles.last().time - candles.first().time
        val share = (window.last - window.first) / maxOf(a = time, b = 1L).toDouble()
        val usual = lengthFor(candles.size * minOf(a = share, b = 1.0))
        return if (visible > usual * MOST_CANDLES * 2) lengthFor(visible.toDouble()) else usual
    }

    private fun lengthFor(count: Double): Int = ceil(count / MOST_CANDLES).toInt().coerceAtLeast(1)

    /** The [number] with the unit of the field for a [value]. */
    fun textOf(
        value: Value,
        number: Double?,
    ): String? {
        val field = fields.values[value]
        return if (field == null || number == null) null else field.display.show(CellValue.Number(number)).text
    }

    private fun ChartSeries.isOf(value: Value): Boolean = fields.values[value]?.field === field.field
}

/**
 * Ported from CandlestickPanel in public/app/plugins/panel/candlestick/CandlestickPanel.tsx of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
internal fun ChartSeries.withVolumeAxis(highest: Double): ChartSeries =
    copy(axis = axis.copy(min = 0.0, max = highest * PARTS_OF_VOLUME, lastLabel = highest))

/** Null without a time or without numbers. */
internal fun candlestickOf(
    fields: List<PanelField>,
    content: CandlestickContent,
    names: DerivedNames,
): Candlestick? {
    val found = candleFieldsOf(fields, content, names) ?: return null
    val marks = found.marks().map { it.field }
    val model = timeSeriesModel(found.shown, null)
    return Candlestick(
        fields = found,
        candles = if (marks.isEmpty()) emptyList() else candlesOf(found, content.direction),
        model =
            model
                .copy(series = model.series.map { it.copy(isMark = marks.any { mark -> mark === it.field.field }) }),
        step =
            found.times
                .zipWithNext { time, next -> next - time }
                .filter { it > 0 }
                .minOrNull(),
    )
}

// The candles and the bars of the volume show these fields. All others are lines.
private fun CandleFields.marks(): List<PanelField> {
    val hasDirection = Value.OPEN in values && Value.CLOSE in values
    return when {
        hasPrice -> values.values.toList()
        hasDirection -> listOfNotNull(values[Value.VOLUME])
        else -> emptyList()
    }
}

/**
 * The highest and the lowest price include the open and the close value, also if their fields say something else.
 * Ported from drawMarkers in public/app/plugins/panel/candlestick/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun candlesOf(
    fields: CandleFields,
    changes: CandlestickContent.Direction,
): List<Candle> {
    val columns = fields.values.mapValues { (_, field) -> (field.field.column as Column.Numbers).values }

    fun numberAt(
        value: Value,
        row: Int,
    ): Double? = columns[value]?.get(row)?.takeIf(Double::isFinite)

    return fields.times.indices.mapNotNull { row ->
        val open = numberAt(Value.OPEN, row)
        val close = numberAt(Value.CLOSE, row)
        val price =
            if (open == null || close == null) {
                null
            } else {
                Candle.Price(
                    open = open,
                    high = maxOf(a = open, b = close, c = numberAt(Value.HIGH, row) ?: open),
                    low = minOf(a = open, b = close, c = numberAt(Value.LOW, row) ?: open),
                    close = close,
                )
            }
        val before =
            when (changes) {
                CandlestickContent.Direction.OPEN_TO_CLOSE -> open
                CandlestickContent.Direction.CLOSE_TO_CLOSE -> if (row == 0) close else numberAt(Value.CLOSE, row - 1)
            }
        val volume = numberAt(Value.VOLUME, row)
        Candle(
            time = fields.times[row],
            price = price.takeIf { fields.hasPrice },
            volume = volume,
            direction = directionOf(before, close, isFirst = row == 0),
        ).takeIf { it.price != null || volume != null }
    }
}

// An unchanged price has the colour of a rising one, only the first candle has the colour for it.
private fun directionOf(
    before: Double?,
    close: Double?,
    isFirst: Boolean,
): Direction {
    val change = if (before == null || close == null) 0.0 else close - before
    return when {
        change < 0 -> Direction.DOWN
        change == 0.0 && isFirst -> Direction.FLAT
        else -> Direction.UP
    }
}

internal fun CandlestickContent.colorOf(direction: Direction): ChartColor {
    val color =
        when (direction) {
            Direction.UP -> up
            Direction.DOWN -> down
            Direction.FLAT -> flat
        }
    return hueOf(color)?.let { ChartColor.Hue(it) } ?: ChartColor.Meaning(Severity.NEUTRAL)
}
