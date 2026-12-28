package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.format.toFixed
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Order
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Part

private const val NO_SHARE = "\u2013"
private const val PERCENT = 100

// More slices are thinner than one pixel on each screen.
private const val MAX_SLICES = 1000
private const val STANDARD_ROWS = 25

/**
 * The slices in the order in which the chart has them, and after them the values that are not numbers.
 * Ported from public/app/plugins/panel/piechart/PieChartPanel.tsx and public/app/plugins/panel/piechart/utils.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun pieItems(
    fields: List<PanelField>,
    content: PieChartContent,
): List<PieItem> {
    val rows = content.reduce.limit?.takeIf { it > 0 } ?: STANDARD_ROWS
    val limit = if (content.reduce.isShowingAllValues) rows.coerceAtMost(MAX_SLICES) else MAX_SLICES
    val values = reducedValues(fields, content.reduce.copy(limit = limit))
    val sum = values.sumOf { it.slice ?: 0.0 }
    val names = mutableMapOf<String, Int>()
    val keyed =
        values.map { value ->
            val place = names.getOrDefault(value.name, 0)
            names[value.name] = place + 1
            "${value.name}/$place" to value
        }
    var start = 0.0
    return keyed.sortedWith(compareBy(content.order.comparator()) { it.second.display.number }).map { (key, value) ->
        val share = value.slice?.takeIf { sum > 0 }?.let { it / sum }
        PieItem(key = key, value = value, share = share, start = start / sum.coerceAtLeast(Double.MIN_VALUE))
            .also { start += value.slice ?: 0.0 }
    }
}

private val ReducedValue.slice: Double? get() = display.number.takeIf { it.isFinite() && it >= 0 }

private fun Order.comparator(): Comparator<Double> =
    compareBy<Double> { it.isNaN() }.then(
        when (this) {
            Order.DESCENDING -> reverseOrder()
            Order.ASCENDING -> naturalOrder()
            Order.NONE -> compareBy { 0 }
        },
    )

/** The [parts] of the text in the order of Grafana. A part without a value is a dash. */
internal fun PieItem.texts(parts: Collection<Part>): List<String> =
    Part.entries.filter { it in parts }.map { part ->
        when (part) {
            Part.NAME -> value.name
            Part.VALUE -> value.display.text
            Part.PERCENT -> percent()
        }
    }

private fun PieItem.percent(): String {
    val options = value.field.options
    return share?.let { toFixed(it * PERCENT, options.decimals ?: 0) + "%" } ?: options.noValue ?: NO_SHARE
}
