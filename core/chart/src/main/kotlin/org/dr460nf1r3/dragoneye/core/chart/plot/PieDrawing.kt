package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.Pie
import org.dr460nf1r3.dragoneye.core.chart.data.isBelowZero
import org.dr460nf1r3.dragoneye.core.chart.data.pieOf
import org.dr460nf1r3.dragoneye.core.chart.panel.CalculatingChart
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartView
import org.dr460nf1r3.dragoneye.core.chart.panel.LargePieChart
import org.dr460nf1r3.dragoneye.core.chart.panel.PieChartPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.panel.belowZero
import org.dr460nf1r3.dragoneye.core.chart.panel.missingValues
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberCalculated
import org.dr460nf1r3.dragoneye.core.chart.panel.sentence
import org.dr460nf1r3.dragoneye.core.chart.panel.values
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent

private const val PALETTE = "palette-classic"

// Nobody listens to a hundred slices.
private const val SPOKEN_SLICES = 10

internal class PieDrawing(
    private val content: PieChartContent,
) : PlotDrawing {
    override val isZoomable: Boolean get() = true

    override fun completed(options: FieldOptions): FieldOptions =
        options.copy(color = options.color ?: FieldColor(PALETTE, fixed = null))

    @Composable
    override fun sentences(input: PlotInput): List<String> {
        val pie = pie(input) ?: return listOf(stringResource(R.string.chart_calculating))
        val items = StableList(pie.items)
        val spoken = items.filter { !it.isBelowZero }.sortedByDescending { it.share ?: 0.0 }
        val more = spoken.size - SPOKEN_SLICES
        val end = if (more > 0) pluralStringResource(R.plurals.chart_more, count = more, more) else null
        return (
            spoken.take(SPOKEN_SLICES).map { it.sentence() } +
                listOfNotNull(end, items.belowZero(), missingValues(pie.missing))
        ).ifEmpty { listOf(stringResource(R.string.chart_no_data)) }
    }

    @Composable
    override fun Small(
        input: PlotInput,
        modifier: Modifier,
    ) {
        val pie = pie(input)
        if (pie == null) {
            CalculatingChart(modifier)
        } else {
            PieChartPanel(items = StableList(pie.items), missing = pie.missing, content = content, modifier = modifier)
        }
    }

    @Composable
    override fun ColumnScope.Large(
        input: PlotInput,
        view: ChartView,
    ) {
        val inner = Modifier.weight(1f).fillMaxWidth()
        val pie = pie(input)
        if (pie == null) {
            CalculatingChart(inner)
        } else {
            LargePieChart(
                items = StableList(pie.items),
                missing = pie.missing,
                content = content,
                description = view.description,
                modifier = inner,
            )
        }
    }

    @Composable
    private fun pie(input: PlotInput): Pie? =
        rememberCalculated(input.fields.values, input.fields, content) { pieOf(input.fields, content) }
}
