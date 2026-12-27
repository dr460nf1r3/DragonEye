package org.dr460nf1r3.dragoneye.core.chart.panel

import org.dr460nf1r3.dragoneye.core.chart.data.ChartSeries
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineRow
import org.dr460nf1r3.dragoneye.core.chart.format.CellValue
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.reduce
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions.Calculation

internal fun legendItems(
    series: List<ChartSeries>,
    calculations: List<Calculation>,
): StableList<LegendItem> = StableList(series.map { it.legendItem(calculations) })

private fun ChartSeries.legendItem(calculations: List<Calculation>): LegendItem {
    val numbers = samples.map { it.value }
    return LegendItem(
        name = field.name,
        color = color,
        values =
            calculations.distinct().associateWith { calculation ->
                val value = reduce(numbers, calculation)
                field.display.show(value?.let(CellValue::Number) ?: CellValue.Missing).text
            },
    )
}

/** Each state once, in the order in which it first appears. */
internal fun legendItems(rows: List<TimelineRow>): StableList<LegendItem> {
    val items =
        rows
            .asSequence()
            .flatMap { it.spans }
            .map { it.value }
            .distinct()
            .filter { it.text.isNotEmpty() }
            .map { LegendItem(name = it.text, color = it.color, isFilled = true) }
            .toList()
    return StableList(items)
}
