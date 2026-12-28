package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.ChartWithCursor
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.Candle.Direction
import org.dr460nf1r3.dragoneye.core.chart.data.Candlestick
import org.dr460nf1r3.dragoneye.core.chart.data.DerivedNames
import org.dr460nf1r3.dragoneye.core.chart.data.SeenCandles
import org.dr460nf1r3.dragoneye.core.chart.data.candlestickOf
import org.dr460nf1r3.dragoneye.core.chart.data.colorOf
import org.dr460nf1r3.dragoneye.core.chart.data.extentOf
import org.dr460nf1r3.dragoneye.core.chart.data.times
import org.dr460nf1r3.dragoneye.core.chart.data.values
import org.dr460nf1r3.dragoneye.core.chart.draw.CandleStyle
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.TimePlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.drawCandles
import org.dr460nf1r3.dragoneye.core.chart.panel.CalculatingChart
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartView
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartWithLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.SeriesLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.panel.TimeSeriesPlot
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberCalculated
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent

/** Prices and their volume in place of lines, on the axes of a time series. */
internal class CandlestickDrawing(
    private val content: CandlestickContent,
) : SeriesDrawing {
    @Composable
    override fun sentences(input: PlotInput): List<String> {
        val result = rememberCandles(input)
        val chart = result?.chart ?: return listOf(input.messageOf(result))
        val lines = chart.lines.map { series -> series.field.extentOf(series.samples.map { it.value }).sentence() }
        return candleSentences(chart, input.region) + shortened(StableList(lines))
    }

    @Composable
    override fun Small(
        input: PlotInput,
        modifier: Modifier,
    ) {
        val result = rememberCandles(input)
        val chart = result?.chart
        val seen = rememberVisible(chart, input.window)
        if (chart == null || seen == null) {
            CandleMessage(input, result, modifier)
        } else {
            ChartWithLegend(isEmpty = false, modifier = modifier) {
                CandlePlot(seen.candles, input)
                SeriesLegend(StableList(chart.lines), content.legend)
            }
        }
    }

    @Composable
    override fun ColumnScope.Large(
        input: PlotInput,
        view: ChartView,
    ) {
        val result = rememberCandles(input)
        val seen = rememberVisible(result?.chart, input.window)
        if (seen == null) {
            CandleMessage(input, result, Modifier.weight(1f))
        } else {
            ChartWithCursor(seen.rows to seen.stops, view) { cursor, gestures ->
                CandlePlot(candles = seen.candles, input = input, cursor = cursor, gestures = gestures)
            }
        }
    }

    @Composable
    private fun rememberCandles(input: PlotInput): PlotResult<Candlestick>? {
        val names =
            DerivedNames(
                nextOpen = stringResource(R.string.chart_next_open),
                previousClose = stringResource(R.string.chart_previous_close),
            )
        return rememberCalculated(input.fields.sumOf { it.field.column.size }, input.fields, content, names) {
            PlotResult(candlestickOf(input.fields, content, names))
        }
    }

    @Composable
    private fun ColumnScope.CandlePlot(
        candles: SeenCandles,
        input: PlotInput,
        cursor: () -> Long? = { null },
        gestures: @Composable (PlotFrame) -> Modifier = { Modifier },
    ) {
        val colors = rememberChartColors()
        val style =
            remember(candles, colors) {
                CandleStyle(
                    isBars = content.isBars,
                    volumeOpacity = candles.volumeOpacity,
                    colors = Direction.entries.associateWith { colors.colorOf(content.colorOf(it)) },
                )
            }
        TimeSeriesPlot(
            model = candles.model,
            labels = TimePlaceLabels(input.region),
            modifier = Modifier.fillMaxWidth().weight(1f),
            cursor = cursor,
            input = gestures,
            marks = { layout -> drawCandles(seen = candles, layout = layout, style = style) },
        )
    }
}

@Composable
internal fun rememberVisible(
    chart: Candlestick?,
    window: LongRange?,
): VisiblePart? {
    if (chart == null) return null
    val shown = window ?: chart.model.window
    return rememberCalculated(chart.model.values, chart, shown) { chart.visiblePart(shown) }
}

@Composable
internal fun CandleMessage(
    input: PlotInput,
    result: PlotResult<Candlestick>?,
    modifier: Modifier = Modifier,
) {
    val isCalculating = result == null || result.chart != null
    if (isCalculating) CalculatingChart(modifier) else PanelMessage(input.messageOf(result), modifier)
}

@Composable
@ReadOnlyComposable
internal fun PlotInput.messageOf(result: PlotResult<Candlestick>?): String =
    stringResource(
        when {
            result == null -> R.string.chart_calculating
            fields.isNotEmpty() && fields.all { it.frame.times() == null } -> R.string.chart_no_times
            else -> R.string.chart_no_data
        },
    )
