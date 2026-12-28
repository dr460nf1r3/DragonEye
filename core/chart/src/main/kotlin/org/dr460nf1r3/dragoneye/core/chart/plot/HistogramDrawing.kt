package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.ChartWithCursor
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.BucketResult
import org.dr460nf1r3.dragoneye.core.chart.data.HistogramModel
import org.dr460nf1r3.dragoneye.core.chart.data.HistogramSummary
import org.dr460nf1r3.dragoneye.core.chart.data.PALETTE
import org.dr460nf1r3.dragoneye.core.chart.data.cursorStops
import org.dr460nf1r3.dragoneye.core.chart.data.histogramOf
import org.dr460nf1r3.dragoneye.core.chart.data.summaries
import org.dr460nf1r3.dragoneye.core.chart.draw.NumberPlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartView
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartWithLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.CursorRow
import org.dr460nf1r3.dragoneye.core.chart.panel.HistogramPlot
import org.dr460nf1r3.dragoneye.core.chart.panel.ItemLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.panel.cursorRows
import org.dr460nf1r3.dragoneye.core.chart.panel.legendItems
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberCalculated
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberViewAxis
import org.dr460nf1r3.dragoneye.core.chart.panel.values
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.HistogramContent

private const val LINE_WIDTH = 1
private const val FILL_OPACITY = 80

// Nobody listens to a hundred series.
private const val MAX_SERIES = 10

/** How many values are in each bucket, with one bar for each bucket and series. */
internal class HistogramDrawing(
    private val content: HistogramContent,
) : PlotDrawing {
    override val isZoomable: Boolean get() = true

    override fun completed(options: FieldOptions): FieldOptions {
        val style = options.graph ?: GraphStyle()
        return options.copy(
            color = options.color ?: FieldColor(PALETTE, null),
            graph =
                style.copy(
                    lineWidth = style.lineWidth ?: LINE_WIDTH,
                    fillOpacity = style.fillOpacity ?: FILL_OPACITY,
                ),
        )
    }

    @Composable
    override fun sentences(input: PlotInput): List<String> {
        val (result, summaries) = rememberHistogram(input) { it.summaries() } ?: return emptyList()
        val rest = if (summaries == null) 0 else summaries.size - MAX_SERIES
        val sentences = summaries?.run { take(MAX_SERIES).map { it.sentence() } } ?: listOf(result.reason())
        return if (rest > 0) sentences + pluralStringResource(R.plurals.chart_more, count = rest, rest) else sentences
    }

    @Composable
    override fun Small(
        input: PlotInput,
        modifier: Modifier,
    ) {
        val histogram = rememberHistogram(input) { legendItems(it, content.legend.calculations) }
        BucketPanel(histogram?.first, modifier) { model, place ->
            ChartWithLegend(isEmpty = model.bars.series.isEmpty(), modifier = place) {
                HistogramPlot(model, model.buckets.window, Modifier.fillMaxWidth().weight(1f))
                histogram?.second?.let { ItemLegend(it, content.legend) }
            }
        }
    }

    @Composable
    override fun ColumnScope.Large(
        input: PlotInput,
        view: ChartView,
    ) {
        val histogram = rememberHistogram(input) { it.cursorRows() }
        BucketPanel(histogram?.first, Modifier.weight(1f)) { model, _ ->
            histogram?.second?.let { Zoomable(model = model, rows = it, view = view) }
        }
    }

    @Composable
    private fun ColumnScope.Zoomable(
        model: HistogramModel,
        rows: StableList<CursorRow>,
        view: ChartView,
    ) {
        val buckets = model.buckets
        val numbers = remember(model) { NumberPlaceLabels(buckets.places, model.limitDisplay) }
        val axis =
            rememberViewAxis(buckets.window, buckets.places.reach) { place ->
                buckets.indexAt(place)?.let(buckets::textAt) ?: numbers.textOf(place)
            }
        val values = remember(model, rows, axis.window) { rows to model.cursorStops(axis.window) }
        ChartWithCursor(values, view.copy(axis = axis)) { cursor, input ->
            HistogramPlot(
                model = model,
                window = axis.window,
                modifier = Modifier.fillMaxWidth().weight(1f),
                cursor = cursor,
                input = input,
            )
        }
    }

    @Composable
    private fun <T : Any> rememberHistogram(
        input: PlotInput,
        shown: (HistogramModel) -> T,
    ): Pair<BucketResult<HistogramModel>, T?>? {
        val (fields, _, region) = input
        return rememberCalculated(fields.values, fields, content, region) {
            val result = histogramOf(fields, content, region)
            result to result.model?.let(shown)
        }
    }
}

@Composable
@ReadOnlyComposable
internal fun BucketResult<*>.reason(): String =
    stringResource(if (isTooLarge) R.string.chart_too_many_buckets else R.string.chart_no_data)

@Composable
@ReadOnlyComposable
internal fun HistogramSummary.sentence(): String =
    if (range == null || fullest == null) {
        stringResource(R.string.chart_series_value, name, stringResource(R.string.chart_no_data))
    } else {
        stringResource(
            R.string.chart_histogram_total,
            name,
            total,
            range.first,
            range.second,
            fullest.first,
            fullest.second,
            fullestCount,
        )
    }
