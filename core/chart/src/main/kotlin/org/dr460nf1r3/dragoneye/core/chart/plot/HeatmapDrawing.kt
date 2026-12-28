package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.ChartWithCursor
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.BucketResult
import org.dr460nf1r3.dragoneye.core.chart.data.CursorStops
import org.dr460nf1r3.dragoneye.core.chart.data.HeatmapModel
import org.dr460nf1r3.dragoneye.core.chart.data.HeatmapSummary
import org.dr460nf1r3.dragoneye.core.chart.data.heatmapOf
import org.dr460nf1r3.dragoneye.core.chart.data.histogramsIn
import org.dr460nf1r3.dragoneye.core.chart.data.summary
import org.dr460nf1r3.dragoneye.core.chart.draw.TimePlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.dateTimeText
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartView
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartWithLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.CountLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.CursorHeight
import org.dr460nf1r3.dragoneye.core.chart.panel.HeatmapPlot
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelNotice
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.panel.cursorRows
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberCalculated
import org.dr460nf1r3.dragoneye.core.chart.theme.heatmapPalette
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/** How many values are in each bucket over time, as a colour. */
internal class HeatmapDrawing(
    private val content: HeatmapContent,
) : PlotDrawing {
    override val isZoomable: Boolean get() = true

    @Composable
    override fun sentences(input: PlotInput): List<String> {
        val (result, summary) = rememberHeatmap(input) { it.summary() } ?: return emptyList()
        return listOfNotNull(
            histogramNotice(input),
            result.reason().takeIf { summary == null },
            summary?.sentence(result.model, input.region),
        )
    }

    @Composable
    override fun Small(
        input: PlotInput,
        modifier: Modifier,
    ) {
        val heatmap = rememberHeatmap(input) { it.summary() }
        if (heatmap?.run { second?.isEmpty } == true) {
            PanelMessage(stringResource(R.string.chart_heatmap_empty), modifier)
            return
        }
        BucketPanel(heatmap?.first, modifier) { model, place ->
            val palette = rememberPalette()
            ChartWithLegend(isEmpty = false, modifier = place) {
                HistogramNotice(input)
                HeatmapPlot(
                    model = model,
                    content = content,
                    palette = palette,
                    window = windowOf(model, input),
                    labels = TimePlaceLabels(input.region),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
                if (content.hasLegend) CountLegend(model, palette)
            }
        }
    }

    @Composable
    override fun ColumnScope.Large(
        input: PlotInput,
        view: ChartView,
    ) {
        HistogramNotice(input)
        val heatmap = rememberHeatmap(input) { it.summary() }
        if (heatmap?.run { second?.isEmpty } == true) {
            PanelNotice(stringResource(R.string.chart_heatmap_empty), Severity.INFO)
        }
        BucketPanel(heatmap?.first, Modifier.weight(1f)) { model, _ -> Zoomable(model, view) }
    }

    @Composable
    private fun ColumnScope.Zoomable(
        model: HeatmapModel,
        view: ChartView,
    ) {
        val window = view.axis.window
        val palette = rememberPalette()
        val height = remember { CursorHeight() }
        val names = stringResource(R.string.chart_bucket) to stringResource(R.string.chart_count)
        val values =
            remember(model, window, names) { model.cursorRows(names, height::value) to model.cursorStops(window) }
        ChartWithCursor(values = values, view = view, height = height) { cursor, input ->
            HeatmapPlot(
                model = model,
                content = content,
                palette = palette,
                window = window,
                labels = TimePlaceLabels(view.region),
                modifier = Modifier.fillMaxWidth().weight(1f),
                cursor = cursor,
                place = height::value,
                input = input,
            )
            if (content.hasLegend) {
                CountLegend(model, palette, cell = { cursor()?.let { model.cellAt(it, height.value) } })
            }
        }
    }

    @Composable
    private fun <T : Any> rememberHeatmap(
        input: PlotInput,
        shown: (HeatmapModel) -> T?,
    ): Pair<BucketResult<HeatmapModel>, T?>? {
        val (fields, window, region) = input
        return rememberCalculated(input, content) {
            val result = heatmapOf(fields = fields, content = content, window = window, region = region)
            result to result.model?.let(shown)
        }
    }

    @Composable
    private fun rememberPalette(): StableList<Color> {
        val colors = rememberChartColors()
        return remember(colors, content.colors) { StableList(colors.heatmapPalette(content.colors)) }
    }

    @Composable
    private fun HistogramNotice(input: PlotInput) {
        histogramNotice(input)?.let { PanelNotice(it, Severity.INFO) }
    }

    @Composable
    private fun histogramNotice(input: PlotInput): String? {
        val count = remember(input.fields, content) { histogramsIn(input.fields, content) }
        return if (count > 1) pluralStringResource(R.plurals.chart_first_histogram, count = count, count) else null
    }
}

internal fun windowOf(
    model: HeatmapModel,
    input: PlotInput,
): LongRange = input.window ?: model.columns.run { first().time.first..last().time.last }

// The keys go from column to column.
internal fun HeatmapModel.cursorStops(window: LongRange): CursorStops =
    CursorStops(times = columns.map { it.time.first }, window = window, isSnapping = false)

@Composable
@ReadOnlyComposable
internal fun HeatmapSummary.sentence(
    model: HeatmapModel?,
    region: Region,
): String {
    val all = pluralStringResource(R.plurals.chart_heatmap_buckets, count = buckets, buckets, lowest, highest)
    return if (model == null || fullest == null) {
        all + ". " + stringResource(R.string.chart_heatmap_empty)
    } else {
        val limits = model.scale.textOf(fullest)
        val most = stringResource(R.string.chart_heatmap_fullest, limits, dateTimeText(time, region))
        "$all. $most"
    }
}
