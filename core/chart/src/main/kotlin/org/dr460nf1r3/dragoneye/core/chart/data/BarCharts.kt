package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.data.BarChartResult.Unusable
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.math.BarStacks
import org.dr460nf1r3.dragoneye.core.chart.math.Distribution
import org.dr460nf1r3.dragoneye.core.chart.math.Extent
import org.dr460nf1r3.dragoneye.core.chart.math.Slot
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking.Mode

/** Nobody scrolls over more categories than that. */
internal const val MAX_CATEGORIES = 10_000

private const val FILL_OPACITY = 80

/**
 * The bars of the [fields], for at most the [most] categories.
 * Ported from prepSeries and prepConfig in public/app/plugins/panel/barchart/utils.ts of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
internal fun barChart(
    fields: List<PanelField>,
    content: BarChartContent,
    region: Region,
    most: Int = MAX_CATEGORIES,
): BarChartResult {
    val usable = fields.categoryFields()
    val category = usable.categoryOf(content.category)
    val numbers =
        usable
            .filter { it !== category && !it.isHidden && it.field.column is Column.Numbers }
            .mapIndexed { index, field -> field.copy(index = index) }
    return when {
        usable.all { it.field.column.size == 0 } -> {
            Unusable.NO_DATA
        }

        category == null -> {
            Unusable.NO_CATEGORIES
        }

        numbers.isEmpty() -> {
            Unusable.NO_NUMBERS
        }

        else -> {
            val rows = CategoryRows.from(usable, isTime = category.field.column is Column.Times, most = most)
            BarChartResult.Ready(
                chartOf(
                    names =
                        categoryNames(
                            field = category,
                            rows = rows,
                            longest = content.longestLabel,
                            region = region,
                        ),
                    numbers = numbers,
                    rows = rows,
                    content = content,
                    colors = usable.find { it.isNamed(content.colorField) },
                ),
            )
        }
    }
}

/** Bars start at zero, unless the dashboard says something else. */
internal fun FieldOptions.withBars(): FieldOptions {
    val graph = graph ?: GraphStyle()
    val axis = graph.axis ?: GraphStyle.Axis()
    val fromZero =
        axis.copy(
            softMin = axis.softMin ?: if (min == null) 0.0 else null,
            softMax = axis.softMax ?: if (max == null) 0.0 else null,
        )
    return copy(graph = graph.copy(fillOpacity = graph.fillOpacity ?: FILL_OPACITY, axis = fromZero))
}

private fun List<PanelField>.categoryOf(name: String?): PanelField? =
    find { it.isNamed(name) }
        ?: find { it.field.column is Column.Texts }
        ?: find { it.field.column is Column.Times }

private fun PanelField.isNamed(wanted: String?) = wanted != null && (name == wanted || field.name == wanted)

private fun chartOf(
    names: CategoryNames,
    numbers: List<PanelField>,
    rows: CategoryRows,
    content: BarChartContent,
    colors: PanelField?,
): BarChartModel {
    val isPercent = content.stacking == Mode.PERCENT
    val keys = numbers.map { axisKeyOf(it.options, isPercent) }
    val places = keys.distinct().withIndex().associate { (place, key) -> key to place }
    val series = numbers.zip(keys) { field, key -> BarSeries(field, places.getValue(key), rows) }
    val extremes = extremesOf(series, content.stacking, names.count)
    return BarChartModel(
        names = names,
        series = series,
        axes =
            places.map { (key, place) ->
                val members = series.filter { it.axis == place }
                ChartAxis(key, members.map { it.asChartSeries(key, extremes[place]) })
            },
        slots = slotsOf(series.size, content),
        stacking = content.stacking,
        colorOf = colors?.let { field -> { category -> field.display.show(rows.cellAt(field, category)).color } },
    )
}

// A single series has no groups, so its bars have the space between the groups of Grafana.
private fun slotsOf(
    count: Int,
    content: BarChartContent,
): List<Slot> {
    val isOneBar = content.stacking != Mode.NONE || count == 1
    val width = if (isOneBar) content.barWidth else content.groupWidth
    val group = Distribution.AROUND.slots(count = 1, share = width).single()
    return if (isOneBar) {
        List(count) { group }
    } else {
        Distribution.BETWEEN.slots(count, content.barWidth).map { slot ->
            Slot(start = group.start + group.size * slot.start, size = group.size * slot.size)
        }
    }
}

// An axis only needs the ends of its values, and to look at all of them again for each size is slow.
private fun extremesOf(
    series: List<BarSeries>,
    mode: Mode,
    categories: Int,
): List<Extremes> {
    val axes = IntArray(series.size) { series[it].axis }
    val extremes = List(axes.max() + 1) { Extremes() }
    val stacks = BarStacks(axes, mode)
    repeat(categories) { category ->
        stacks.forEach(value = { series[it].heightAt(category) }) { index, _, top -> extremes[axes[index]].add(top) }
    }
    return extremes
}

private fun BarSeries.asChartSeries(
    key: AxisKey,
    extremes: Extremes,
) = ChartSeries(
    field = field,
    color = field.ownColor(),
    style = style,
    axis = key,
    samples = emptyList(),
    extents = extremes.values().map { TimedValue(time = 0, value = Extent(base = 0.0, top = it)) },
)
