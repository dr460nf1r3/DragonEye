package org.dr460nf1r3.dragoneye.core.chart.panel

import org.dr460nf1r3.dragoneye.core.chart.data.ChartSeries
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineRow
import org.dr460nf1r3.dragoneye.core.chart.data.calculatedText
import org.dr460nf1r3.dragoneye.core.chart.data.options
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

internal fun legendItems(
    series: List<ChartSeries>,
    calculations: List<Calculation>,
): StableList<LegendItem> = StableList(series.filter { it.field.isInLegend() }.map { it.legendItem(calculations) })

private fun ChartSeries.legendItem(calculations: List<Calculation>): LegendItem {
    val numbers = samples.map { it.value }
    return LegendItem(
        name = field.name,
        color = color,
        values =
            calculations.distinct().associateWith { field.calculatedText(numbers, it) },
    )
}

/** Each state once, in the order in which it first appears. */
internal fun legendItems(rows: List<TimelineRow>): StableList<LegendItem> {
    val items =
        rows
            .asSequence()
            .filter { it.field.isInLegend() }
            .flatMap { it.spans }
            .map { it.value }
            .distinct()
            .filter { it.text.isNotEmpty() }
            .map { LegendItem(name = it.text, color = it.color, isFilled = true) }
            .toList()
    return StableList(items)
}

private fun PanelField.isInLegend() = options.visibility?.isHiddenInLegend != true
