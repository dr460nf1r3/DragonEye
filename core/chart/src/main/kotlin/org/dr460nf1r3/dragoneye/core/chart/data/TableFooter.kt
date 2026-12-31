package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.reduced
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.transform.rowsAt

/**
 * The lines below each of the columns, for these [rows] of the result. If all of them have the same calculations, only
 * the first column names them.
 * Ported from packages/grafana-ui/src/components/Table/TableNG/components/SummaryCell.tsx of
 * Grafana 13.4.0 (Apache-2.0).
 */
internal fun footersOf(
    columns: List<PanelField>,
    rows: List<Int>,
): List<List<FooterValue>> {
    val places = rows.toIntArray()
    val calculations =
        columns.map { field ->
            field.options.cell
                ?.footer
                .orEmpty()
        }
    val common = calculations.filter { it.isNotEmpty() }.distinct().singleOrNull()
    return columns.zip(calculations).mapIndexed { index, (field, own) ->
        if (index == 0 && own.isEmpty()) {
            common.orEmpty().map { FooterValue(label = it, text = null) }
        } else {
            val all = field.field.column
            val shown = if (own.isEmpty() || places.size == all.size) all else all.rowsAt(places)
            own.map { calculation ->
                val text = field.footerText(shown, calculation, isFirst = index == 0)
                val isNamed = common == null && text != null
                FooterValue(label = calculation.takeIf { index == 0 || isNamed }, text = text)
            }
        }
    }
}

// The number of rows is the same for each column, so only the first one has it.
private fun PanelField.footerText(
    column: Column,
    calculation: Calculation,
    isFirst: Boolean,
): String? =
    when {
        calculation == Calculation.Standard.COUNT_ALL && !isFirst -> null
        column is Column.Numbers -> calculatedText(column.values, calculation)
        calculation.isCount -> display.withUnit("none").show(column.reduced(calculation)).text
        else -> column.reduced(calculation).takeIf { it != CellValue.Missing }?.let { display.show(it).text }
    }
