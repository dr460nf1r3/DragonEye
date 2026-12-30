package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.ChartWithCursor
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.AxisName
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.data.TrendData
import org.dr460nf1r3.dragoneye.core.chart.data.axis
import org.dr460nf1r3.dragoneye.core.chart.data.cursorStops
import org.dr460nf1r3.dragoneye.core.chart.data.options
import org.dr460nf1r3.dragoneye.core.chart.data.seenIn
import org.dr460nf1r3.dragoneye.core.chart.data.trendOf
import org.dr460nf1r3.dragoneye.core.chart.draw.NumberPlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.PlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.panel.AxisTitle
import org.dr460nf1r3.dragoneye.core.chart.panel.CalculatingPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartView
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartWithLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.ItemLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.TimeSeriesPlot
import org.dr460nf1r3.dragoneye.core.chart.panel.cursorRows
import org.dr460nf1r3.dragoneye.core.chart.panel.legendItems
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberCalculated
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberViewAxis
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Placement
import org.dr460nf1r3.dragoneye.core.dashboard.model.TrendContent
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/** The time series drawing with places of numbers in the role of the times. */
internal class TrendDrawing(
    private val content: TrendContent,
) : SeriesDrawing {
    @Composable
    override fun sentences(input: PlotInput): List<String> {
        val trend = rememberTrend(input)
        return if (trend is TrendData.Chart && trend.model.series.isNotEmpty()) {
            shortened(StableList(trend.extents.map { it.sentence() }))
        } else {
            listOf(input.messageOf(trend))
        }
    }

    @Composable
    override fun Small(
        input: PlotInput,
        modifier: Modifier,
    ) {
        when (val trend = rememberTrend(input)) {
            null -> {
                CalculatingPanel(modifier)
            }

            is TrendData.Problem -> {
                PanelMessage(input.messageOf(trend), modifier)
            }

            is TrendData.Chart -> {
                val shown =
                    rememberCalculated(trend, content.legend) {
                        trend.model.run {
                            seenIn(trend.places.window) to legendItems(series, content.legend.calculations)
                        }
                    }
                ChartWithLegend(isEmpty = trend.model.series.isEmpty(), modifier = modifier) {
                    if (shown == null) {
                        CalculatingPanel(Modifier.weight(1f))
                    } else {
                        TrendPlot(trend, shown.first)
                        ItemLegend(shown.second, content.legend)
                    }
                }
            }
        }
    }

    @Composable
    override fun ColumnScope.Large(
        input: PlotInput,
        view: ChartView,
    ) {
        when (val trend = rememberTrend(input)) {
            null -> CalculatingPanel(Modifier.weight(1f))
            is TrendData.Problem -> PanelMessage(input.messageOf(trend), Modifier.weight(1f))
            is TrendData.Chart -> ZoomableTrend(trend, view)
        }
    }

    @Composable
    private fun rememberTrend(input: PlotInput): TrendData? =
        rememberCalculated(input.fields, content) {
            trendOf(input.fields, content.xField)
        }
}

@Composable
internal fun ColumnScope.ZoomableTrend(
    trend: TrendData.Chart,
    view: ChartView,
) {
    val labels = remember(trend) { NumberPlaceLabels(trend.places, trend.x.display) }
    val axis = rememberViewAxis(full = trend.places.window, reach = trend.places.reach, text = labels::textOf)
    val window = axis.window
    val seen =
        rememberCalculated(trend, window) {
            trend.model.seenIn(window).let { Triple(it, it.cursorRows(hasLast = false), it.cursorStops()) }
        }
    if (seen == null) {
        CalculatingPanel(Modifier.weight(1f))
        return
    }
    val (model, rows, stops) = seen
    ChartWithCursor(rows to stops, view.copy(axis = axis)) { cursor, input ->
        TrendPlot(trend = trend, model = model, window = window, cursor = cursor, input = input)
    }
}

@Composable
internal fun ColumnScope.TrendPlot(
    trend: TrendData.Chart,
    model: TimeSeriesModel,
    window: LongRange = model.window,
    cursor: () -> Long? = { null },
    input: @Composable (PlotFrame) -> Modifier = { Modifier },
) {
    Column(Modifier.weight(1f)) {
        TimeSeriesPlot(
            model = model,
            labels = trend.labels(),
            modifier = Modifier.fillMaxWidth().weight(1f),
            window = window,
            cursor = cursor,
            input = input,
        )
        trend.title?.let { AxisTitle(AxisName(it, isOwn = false)) }
    }
}

private val TrendData.Chart.title: String?
    get() =
        x.options.axis.label
            .takeIf { x.options.axis.placement != Placement.HIDDEN }

@Composable
private fun TrendData.Chart.labels(): PlaceLabels =
    remember(this) {
        if (x.options.axis.placement == Placement.HIDDEN) {
            PlaceLabels { _, _, _ -> emptyList() }
        } else {
            NumberPlaceLabels(places, x.display)
        }
    }

@Composable
@ReadOnlyComposable
internal fun PlotInput.messageOf(trend: TrendData?): String =
    when (val shown = trend.takeIf { fields.isNotEmpty() }) {
        null -> stringResource(if (trend == null) R.string.chart_calculating else R.string.chart_no_data)
        is TrendData.Problem.UnknownField -> stringResource(R.string.chart_trend_field, shown.name)
        TrendData.Problem.SeveralFrames -> stringResource(R.string.chart_trend_frames)
        TrendData.Problem.NotAscending -> stringResource(R.string.chart_trend_order)
        TrendData.Problem.NoNumbers -> stringResource(R.string.chart_trend_numbers)
        is TrendData.Chart -> stringResource(R.string.chart_no_data)
    }
