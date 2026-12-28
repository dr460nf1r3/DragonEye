package org.dr460nf1r3.dragoneye.core.chart.panel

import org.dr460nf1r3.dragoneye.core.chart.data.BarChartModel
import org.dr460nf1r3.dragoneye.core.chart.data.calculatedText
import org.dr460nf1r3.dragoneye.core.chart.data.isHiddenInTooltip
import org.dr460nf1r3.dragoneye.core.chart.data.options
import org.dr460nf1r3.dragoneye.core.chart.data.thresholdRanges
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.THRESHOLD_COLORS
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions

private const val NO_VALUE = "\u2013"

/**
 * The fields of the bars. If the thresholds give the bars their colours, the steps of the thresholds are in the legend
 * too, but a table has no space for them.
 * Ported from public/app/plugins/panel/barchart/BarChartLegend.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun BarChartModel.legendItems(
    legend: LegendOptions,
    region: Region,
): StableList<LegendItem> {
    val visible = series.filter { it.field.isInLegend() }
    val fields =
        visible.map { single ->
            val numbers = (single.field.field.column as Column.Numbers).values
            LegendItem(
                name = single.field.name,
                color = colorAt(single, names.count - 1),
                values = legend.calculations.distinct().associateWith { single.field.calculatedText(numbers, it) },
                isFilled = true,
            )
        }
    val colored = if (colorOf != null || legend.isTable) emptyList() else visible.map { it.field.options }
    val steps =
        colored
            .asSequence()
            .filter { options -> options.color?.mode == THRESHOLD_COLORS && options.stepCount() > 1 }
            .flatMap { thresholdRanges(it, region) }
            .distinct()
            .map { LegendItem(name = it.text, color = it.color, isFilled = true) }
    return StableList(fields + steps)
}

/** The values of one category, or dashes without one. The mark has the colour of the bar. */
internal fun BarChartModel.cursorRows(): StableList<CursorRow> =
    StableList(
        series.filterNot { it.field.isHiddenInTooltip }.map { single ->
            CursorRow(single.field.name) { place ->
                val category = place?.let(places::indexAt)
                CursorValue(
                    text = category?.let { readOut(single, it) } ?: NO_VALUE,
                    mark =
                        LegendItem(
                            single.field.name,
                            colorAt(single, category ?: names.count - 1),
                            isFilled = true,
                        ),
                )
            }
        },
    )

private fun FieldOptions.stepCount(): Int = thresholds?.run { steps.size } ?: 0
