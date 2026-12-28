package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.PieItem
import org.dr460nf1r3.dragoneye.core.chart.data.isBelowZero
import org.dr460nf1r3.dragoneye.core.chart.data.pieItems
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartView
import org.dr460nf1r3.dragoneye.core.chart.panel.LargePieChart
import org.dr460nf1r3.dragoneye.core.chart.panel.PieChartPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.panel.belowZero
import org.dr460nf1r3.dragoneye.core.chart.panel.sentence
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
        val items = items(input)
        val spoken = items.filter { !it.isBelowZero }.sortedByDescending { it.share ?: 0.0 }
        val more = spoken.size - SPOKEN_SLICES
        val end = if (more > 0) pluralStringResource(R.plurals.chart_more, count = more, more) else null
        return (spoken.take(SPOKEN_SLICES).map { it.sentence() } + listOfNotNull(end, items.belowZero()))
            .ifEmpty { listOf(stringResource(R.string.chart_no_data)) }
    }

    @Composable
    override fun Small(
        input: PlotInput,
        modifier: Modifier,
    ) {
        PieChartPanel(items(input), content, modifier)
    }

    @Composable
    override fun ColumnScope.Large(
        input: PlotInput,
        view: ChartView,
    ) {
        LargePieChart(
            items = items(input),
            content = content,
            description = view.description,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
    }

    @Composable
    private fun items(input: PlotInput): StableList<PieItem> =
        remember(input.fields, content) { StableList(pieItems(input.fields, content)) }
}
