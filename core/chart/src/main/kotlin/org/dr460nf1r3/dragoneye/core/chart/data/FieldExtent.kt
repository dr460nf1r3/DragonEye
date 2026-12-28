package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue

/** The lowest and the highest value of a field as the dashboard shows them, or null without a value. */
internal data class FieldExtent(
    val name: String,
    val ends: Pair<String, String>?,
)

internal fun PanelField.extentOf(numbers: List<Double?>): FieldExtent {
    val finite = numbers.filterNotNull().filter(Double::isFinite)
    val ends = if (finite.isEmpty()) null else finite.min() to finite.max()
    return FieldExtent(name, ends?.run { textOf(first) to textOf(second) })
}

private fun PanelField.textOf(number: Double): String = display.show(CellValue.Number(number)).text
