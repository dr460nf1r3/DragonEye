package org.dr460nf1r3.dragoneye.core.chart.panel

import org.dr460nf1r3.dragoneye.core.chart.data.ChartSeries
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineRow
import org.dr460nf1r3.dragoneye.core.chart.data.calculatedText
import org.dr460nf1r3.dragoneye.core.chart.data.legendStates
import org.dr460nf1r3.dragoneye.core.chart.data.options
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation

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

internal fun legendItems(
    rows: List<TimelineRow>,
    region: Region,
): StableList<LegendItem> {
    val states = legendStates(rows.filter { it.field.isInLegend() }, region)
    return StableList(states.map { LegendItem(name = it.text, color = it.color, isFilled = true) })
}

private fun PanelField.isInLegend() = options.visibility?.isHiddenInLegend != true
