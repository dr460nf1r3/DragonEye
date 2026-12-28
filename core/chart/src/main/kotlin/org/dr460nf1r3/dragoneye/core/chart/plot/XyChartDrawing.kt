package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.XyChart
import org.dr460nf1r3.dragoneye.core.chart.data.XyPoints
import org.dr460nf1r3.dragoneye.core.chart.data.options
import org.dr460nf1r3.dragoneye.core.chart.data.xyChartOf
import org.dr460nf1r3.dragoneye.core.chart.panel.CalculatingChart
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartView
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartWithLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.ItemLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.LegendItem
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberCalculated
import org.dr460nf1r3.dragoneye.core.chart.panel.values
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent

/** Points and lines with a place on two axes of values. */
internal class XyChartDrawing(
    private val content: XyChartContent,
) : SeriesDrawing {
    @Composable
    override fun sentences(input: PlotInput): List<String> {
        val result = rememberChart(input)
        val chart = result?.chart
        return when {
            result == null -> {
                listOf(stringResource(R.string.chart_calculating))
            }

            chart == null -> {
                listOf(stringResource(R.string.chart_no_data))
            }

            else -> {
                listOfNotNull(chart.limitText(input.region.locale)) +
                    shortened(StableList(chart.series.map { it.sentence(input.region.locale) }))
            }
        }
    }

    @Composable
    override fun Small(
        input: PlotInput,
        modifier: Modifier,
    ) {
        val result = rememberChart(input)
        if (result == null) {
            CalculatingChart(modifier)
        } else {
            ChartWithLegend(isEmpty = result.chart == null, modifier = modifier) {
                result.chart?.let { chart ->
                    PointLimit(chart, input.region.locale)
                    XyPlot(chart, chart.axis.window)
                    ItemLegend(remember(chart) { chart.legendItems() }, content.legend)
                }
            }
        }
    }

    @Composable
    override fun ColumnScope.Large(
        input: PlotInput,
        view: ChartView,
    ) {
        val result = rememberChart(input)
        val chart = result?.chart
        when {
            result == null -> {
                CalculatingChart(Modifier.weight(1f))
            }

            chart == null -> {
                PanelMessage(stringResource(R.string.chart_no_data), Modifier.weight(1f))
            }

            else -> {
                PointLimit(chart, input.region.locale)
                ZoomableXyChart(chart, view)
            }
        }
    }

    @Composable
    private fun rememberChart(input: PlotInput): PlotResult<XyChart>? =
        rememberCalculated(input.fields.values, input.fields, content, input.region) {
            PlotResult(xyChartOf(input.fields, content, input.region))
        }
}

internal fun XyChart.legendItems(): StableList<LegendItem> =
    StableList(series.filter { it.isInLegend }.map { LegendItem(it.series.name, it.markColor) })

private val XyPoints.isInLegend: Boolean
    get() =
        series.y.options.visibility
            ?.isHiddenInLegend != true
