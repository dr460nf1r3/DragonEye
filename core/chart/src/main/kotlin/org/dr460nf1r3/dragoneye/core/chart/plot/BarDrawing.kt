package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartModel
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartResult
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartResult.Unusable
import org.dr460nf1r3.dragoneye.core.chart.data.barChart
import org.dr460nf1r3.dragoneye.core.chart.data.withBars
import org.dr460nf1r3.dragoneye.core.chart.panel.BarChartPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartView
import org.dr460nf1r3.dragoneye.core.chart.panel.LargeBarChart
import org.dr460nf1r3.dragoneye.core.chart.panel.LegendItem
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.panel.legendItems
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberCalculated
import org.dr460nf1r3.dragoneye.core.chart.panel.sentence
import org.dr460nf1r3.dragoneye.core.chart.panel.text
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions

private const val PALETTE = "palette-classic"

// Nobody listens to a hundred categories.
private const val SPOKEN_CATEGORIES = 10

// More cells than this take longer than one frame.
private const val LARGE_RESULT = 20_000

internal class BarDrawing(
    private val content: BarChartContent,
) : PlotDrawing {
    override val isZoomable: Boolean get() = true

    override fun completed(options: FieldOptions): FieldOptions =
        options.withBars().copy(color = options.color ?: FieldColor(PALETTE, fixed = null))

    @Composable
    override fun sentences(input: PlotInput): List<String> {
        val result =
            remember(input, content) {
                barChart(fields = input.fields, content = content, region = input.region, most = SPOKEN_CATEGORIES)
            }
        return when (result) {
            is Unusable -> listOf(result.text())
            is BarChartResult.Ready -> result.model.sentences()
        }
    }

    @Composable
    override fun Small(
        input: PlotInput,
        modifier: Modifier,
    ) {
        Calculated(input, modifier) { model, legend, inner ->
            BarChartPanel(model = model, content = content, legend = legend, modifier = inner)
        }
    }

    @Composable
    override fun ColumnScope.Large(
        input: PlotInput,
        view: ChartView,
    ) {
        Calculated(input, Modifier.weight(1f).fillMaxWidth()) { model, _, inner ->
            LargeBarChart(model = model, content = content, view = view, modifier = inner)
        }
    }

    @Composable
    private fun Calculated(
        input: PlotInput,
        modifier: Modifier = Modifier,
        chart: @Composable (BarChartModel, StableList<LegendItem>, Modifier) -> Unit,
    ) {
        val cells =
            input.fields.sumOf { single ->
                single.field.column.size
                    .toLong()
            }
        val calculated =
            rememberCalculated(input to content, isLarge = cells > LARGE_RESULT) {
                val result = barChart(input.fields, content, input.region)
                result to (result as? BarChartResult.Ready)?.run { model.legendItems(content.legend, input.region) }
            }
        val (result, legend) = calculated ?: Pair(null, null)
        when (result) {
            null -> Box(modifier)
            is Unusable -> PanelMessage(result.text(), modifier)
            is BarChartResult.Ready -> chart(result.model, legend ?: StableList(emptyList()), modifier)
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
