package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.CellValue
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.fields.reduce
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation.Standard

private val COUNTS = setOf(Standard.COUNT, Standard.COUNT_ALL, Standard.CHANGE_COUNT, Standard.DISTINCT_COUNT)

/**
 * The result of a calculation as text. A count and a percentage do not have the unit of the values.
 * Ported from packages/grafana-ui/src/components/uPlot/utils.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun PanelField.calculatedText(
    numbers: List<Double?>,
    calculation: Calculation,
): String {
    val shown =
        when {
            calculation.isCount -> display.withUnit("none")
            calculation == Standard.DIFFERENCE_PERCENT -> display.withUnit("percent")
            else -> display
        }
    return shown.show(reduce(numbers, calculation)?.let(CellValue::Number) ?: CellValue.Missing).text
}

internal val Calculation.isCount: Boolean get() = this in COUNTS
