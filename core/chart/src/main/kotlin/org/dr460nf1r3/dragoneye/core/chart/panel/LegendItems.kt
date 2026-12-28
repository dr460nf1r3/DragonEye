package org.dr460nf1r3.dragoneye.core.chart.panel

import org.dr460nf1r3.dragoneye.core.chart.data.ChartSeries
import org.dr460nf1r3.dragoneye.core.chart.data.HistogramModel
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineRow
import org.dr460nf1r3.dragoneye.core.chart.data.calculatedText
import org.dr460nf1r3.dragoneye.core.chart.data.legendStates
import org.dr460nf1r3.dragoneye.core.chart.data.options
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

internal fun legendItems(
    series: List<ChartSeries>,
    calculations: List<Calculation>,
): StableList<LegendItem> = StableList(series.filter { it.field.isInLegend() }.map { it.legendItem(calculations) })

/** The calculations use the values that the bars count, if they are known. */
internal fun legendItems(
    model: HistogramModel,
    calculations: List<Calculation>,
): StableList<LegendItem> =
    StableList(
        model.bars.series.filter { it.field.isInLegend() }.map { series ->
            val source = model.sources?.get(series.field.index)
            series.legendItem(calculations, source ?: series.field, source?.numbers() ?: series.numbers())
        },
    )

private fun PanelField.numbers() = (field.column as? Column.Numbers)?.values.orEmpty()

private fun ChartSeries.numbers() = samples.map { it.value }

private fun ChartSeries.legendItem(
    calculations: List<Calculation>,
    source: PanelField = field,
    numbers: List<Double?> = numbers(),
): LegendItem =
    LegendItem(
        name = field.name,
        color = color,
        values = calculations.distinct().associateWith { source.calculatedText(numbers, it) },
    )

internal fun legendItems(
    rows: List<TimelineRow>,
    region: Region,
): StableList<LegendItem> {
    val states = legendStates(rows.filter { it.field.isInLegend() }, region)
    return StableList(states.map { LegendItem(name = it.text, color = it.color, isFilled = true) })
}

internal fun PanelField.isInLegend() = options.visibility?.isHiddenInLegend != true
