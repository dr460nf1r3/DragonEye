package org.dr460nf1r3.dragoneye.core.chart.panel

import org.dr460nf1r3.dragoneye.core.chart.data.BarChartModel
import org.dr460nf1r3.dragoneye.core.chart.data.calculatedText
import org.dr460nf1r3.dragoneye.core.chart.data.isHiddenInTooltip
import org.dr460nf1r3.dragoneye.core.chart.data.options
import org.dr460nf1r3.dragoneye.core.chart.data.pointAt
import org.dr460nf1r3.dragoneye.core.chart.data.shownAt
import org.dr460nf1r3.dragoneye.core.chart.data.thresholdRanges
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.THRESHOLD_COLORS
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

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
                color = states.colorOf(single),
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

/**
 * The values of one category, or dashes without one. The mark has the colour of the bar. Without a category it is
 * neutral if the bars have different colours, because the one of a single bar would say that all of them are like it.
 */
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
                            if (category == null) states.colorOf(single) else colorAt(single, category),
                            isFilled = true,
                        ),
                    point =
                        category?.let(single::rowOf)?.let { row ->
                            single.field.pointAt(row, single.field.shownAt(row))
                        },
                )
            }
        },
    )

private fun FieldOptions.stepCount(): Int = thresholds?.run { steps.size } ?: 0
