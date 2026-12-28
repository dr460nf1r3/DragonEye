package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartModel
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartResult
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartResult.Unusable
import org.dr460nf1r3.dragoneye.core.chart.data.barChart
import org.dr460nf1r3.dragoneye.core.chart.data.withBars
import org.dr460nf1r3.dragoneye.core.chart.panel.BarChartPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.Calculated
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartView
import org.dr460nf1r3.dragoneye.core.chart.panel.LargeBarChart
import org.dr460nf1r3.dragoneye.core.chart.panel.LegendItem
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.panel.legendItems
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberCalculated
import org.dr460nf1r3.dragoneye.core.chart.panel.sentence
import org.dr460nf1r3.dragoneye.core.chart.panel.text
import org.dr460nf1r3.dragoneye.core.chart.panel.values
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions

private const val PALETTE = "palette-classic"

// Nobody listens to a hundred categories.
private const val SPOKEN_CATEGORIES = 10

internal class BarDrawing(
    private val content: BarChartContent,
) : PlotDrawing {
    override val isZoomable: Boolean get() = true

    override fun completed(options: FieldOptions): FieldOptions =
        options.withBars().copy(color = options.color ?: FieldColor(PALETTE, fixed = null))

    @Composable
    override fun sentences(input: PlotInput): List<String> {
        val result =
            rememberCalculated(input.fields.values, input, content) {
                barChart(fields = input.fields, content = content, region = input.region, most = SPOKEN_CATEGORIES)
            }
        return when (result) {
            null -> listOf(stringResource(R.string.chart_calculating))
            is Unusable -> listOf(result.text())
            is BarChartResult.Ready -> result.model.sentences()
        }
    }

    @Composable
    override fun Small(
        input: PlotInput,
        modifier: Modifier,
    ) {
        CalculatedChart(input, modifier) { model, legend ->
            BarChartPanel(model = model, content = content, legend = legend)
        }
    }

    @Composable
    override fun ColumnScope.Large(
        input: PlotInput,
        view: ChartView,
    ) {
        CalculatedChart(input, Modifier.weight(1f).fillMaxWidth()) { model, _ ->
            LargeBarChart(model = model, content = content, view = view)
        }
    }

    @Composable
    private fun CalculatedChart(
        input: PlotInput,
        modifier: Modifier = Modifier,
        chart: @Composable (BarChartModel, StableList<LegendItem>) -> Unit,
    ) {
        Calculated(
            values = input.fields.values,
            input,
            content,
            calculate = {
                val result = barChart(input.fields, content, input.region)
                val legend = (result as? BarChartResult.Ready)?.run { model.legendItems(content.legend, input.region) }
                result to (legend ?: StableList(emptyList()))
            },
            modifier = modifier,
        ) { (result, legend) ->
            when (result) {
                is Unusable -> PanelMessage(result.text())
                is BarChartResult.Ready -> chart(result.model, legend)
            }
        }
    }

    @Composable
    private fun BarChartModel.sentences(): List<String> {
        val shown = (0 until names.count).map { sentence(it) }
        val end =
            names.more.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.chart_more, count = it, it) }
        return shown + listOfNotNull(end)
    }
}
