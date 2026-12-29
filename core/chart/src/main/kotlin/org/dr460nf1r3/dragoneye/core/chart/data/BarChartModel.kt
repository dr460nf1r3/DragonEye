package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText
import org.dr460nf1r3.dragoneye.core.chart.format.percentText
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.BarStacks
import org.dr460nf1r3.dragoneye.core.chart.math.CategoryPlaces
import org.dr460nf1r3.dragoneye.core.chart.math.Extent
import org.dr460nf1r3.dragoneye.core.chart.math.Slot
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking.Mode
import kotlin.math.abs

/** The bars of a chart. The bars of a category are made when it is on the screen. */
internal class BarChartModel(
    val names: CategoryNames,
    val series: List<BarSeries>,
    val axes: List<ChartAxis>,
    private val slots: List<Slot>,
    private val stacking: Mode,
    val colorOf: ((category: Int) -> ChartColor?)?,
) {
    val places: CategoryPlaces = CategoryPlaces(names.count)
    val states: BarStates = BarStates.forBars(series, names.count, colorOf)
    val isStacked: Boolean = stacking != Mode.NONE

    /** The size of the thinnest bar as a part of the space of its category. */
    val thinnest: Double = slots.minOf { it.size }
    private val stacks = BarStacks(axes = IntArray(series.size) { series[it].axis }, mode = stacking)

    fun bars(category: Int): List<Bar> {
        val color = colorOf?.invoke(category)
        val bars = mutableListOf<Bar>()
        stacks.forEach(value = { series[it].heightAt(category) }) { index, base, top ->
            val single = series[index]
            bars +=
                Bar(
                    series = single,
                    slot = slots[index],
                    extent = Extent(base = base, top = top),
                    color = color ?: single.colorAt(category),
                    text = if (stacking == Mode.PERCENT) percentText(abs(top - base)) else single.textAt(category),
                    isLast = true,
                )
        }
        return if (isStacked) bars.withEnds() else bars
    }

    /** What the panel says about the bar of the [series], or null without a value. In percent it also has the share. */
    fun readOut(
        series: BarSeries,
        category: Int,
    ): String? {
        val value = series.valueAt(category)?.let { series.textAt(category) }
        val share = if (stacking == Mode.PERCENT) bars(category).find { it.series === series }?.text else null
        return value?.let { listOfNotNull(it, share).joinToString("  ") }
    }

    fun colorAt(
        series: BarSeries,
        category: Int,
    ): ChartColor = colorOf?.invoke(category) ?: series.colorAt(category)
}

private fun BarSeries.show(category: Int): DisplayText =
    field.display.show(valueAt(category)?.let(CellValue::Number) ?: CellValue.Missing)

internal fun BarSeries.textAt(category: Int): String = show(category).text

internal fun BarSeries.colorAt(category: Int): ChartColor = show(category).color ?: field.ownColor()

internal fun List<Bar>.withEnds(): List<Bar> {
    val ends = mutableMapOf<Pair<Int, Boolean>, Int>()
    forEachIndexed { index, bar -> ends[bar.stack()] = index }
    return mapIndexed { index, bar -> bar.copy(isLast = ends[bar.stack()] == index) }
}

private fun Bar.stack(): Pair<Int, Boolean> = series.axis to (extent.top < 0)
