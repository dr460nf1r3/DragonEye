package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.Candle.Direction
import org.dr460nf1r3.dragoneye.core.chart.data.Candlestick
import org.dr460nf1r3.dragoneye.core.chart.data.valueOf
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.dateTimeText
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent.Value

/** The number of the candles, the last one with its values and its direction, and the range of all prices. */
@Composable
@ReadOnlyComposable
internal fun candleSentences(
    chart: Candlestick,
    region: Region,
): List<String> {
    val count = chart.candles.size
    val last = chart.candles.lastOrNull() ?: return emptyList()
    val time = dateTimeText(last.time, region)
    val values =
        Value.entries.mapNotNull { value ->
            chart.textOf(value, last.valueOf(value))?.let { "${chart.fields.values.getValue(value).name} $it" }
        }
    val direction =
        when (last.direction) {
            Direction.UP -> R.string.chart_rising
            Direction.DOWN -> R.string.chart_falling
            Direction.FLAT -> R.string.chart_unchanged
        }
    val prices = chart.candles.mapNotNull { it.price }
    val lowest = prices.minOfOrNull { it.low }?.let { chart.textOf(Value.LOW, it) }
    val highest = prices.maxOfOrNull { it.high }?.let { chart.textOf(Value.HIGH, it) }
    return listOfNotNull(
        pluralStringResource(R.plurals.chart_candles, count, count),
        stringResource(R.string.chart_last_candle, time, (values + stringResource(direction)).joinToString()),
        lowest?.let { stringResource(R.string.chart_lowest_highest, it, highest.orEmpty()) },
    )
}
