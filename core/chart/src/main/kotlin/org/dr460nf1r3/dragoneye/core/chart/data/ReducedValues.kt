package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.CellValue
import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText
import org.dr460nf1r3.dragoneye.core.chart.format.cells
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.fields.reduce
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions
import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardRegex

private const val DEFAULT_LIMIT = 25

/**
 * One value for each field that the options choose, or one for each row.
 * Ported from packages/grafana-data/src/field/fieldDisplay.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun reducedValues(
    fields: List<PanelField>,
    options: ReduceOptions,
): List<ReducedValue> {
    val limit = options.limit?.takeIf { it > 0 } ?: DEFAULT_LIMIT
    val chosen = fields.filter { !it.isHidden && it.isChosenBy(options.fields) }
    val values =
        if (options.isShowingAllValues) {
            chosen.asSequence().flatMap { it.rows(fields) }.withRowColors()
        } else {
            chosen.asSequence().map { it.reduced(options.calculation) }
        }
    return values.take(limit).toList()
}

private fun PanelField.isChosenBy(pattern: String?): Boolean =
    if (pattern.isNullOrEmpty()) {
        field.column is Column.Numbers
    } else {
        DashboardRegex.parse(pattern)?.run { regex.containsMatchIn(name) } == true
    }

private fun PanelField.reduced(calculation: Calculation): ReducedValue {
    val display = display.show(reducedCell(field.column, calculation))
    return ReducedValue(
        name = name,
        display = display,
        color = display.severity?.let { ChartColor.Meaning(it) } ?: ownColor(),
        field = this,
        samples = timedNumbers(),
    )
}

internal fun reducedCell(
    column: Column,
    calculation: Calculation,
): CellValue =
    if (column is Column.Numbers) {
        reduce(column.values, calculation)?.let(CellValue::Number) ?: CellValue.Missing
    } else {
        CELL_REDUCERS[calculation]?.invoke(column.cells()) ?: CellValue.Missing
    }

// A text has a place in the column, but it is not a number.
private val CELL_REDUCERS: Map<Calculation, List<CellValue>.() -> CellValue?> =
    mapOf(
        Calculation.Standard.LAST to { lastOrNull() },
        Calculation.Standard.LAST_NOT_NULL to { present().lastOrNull() },
        Calculation.Standard.FIRST to { firstOrNull() },
        Calculation.Standard.FIRST_NOT_NULL to { present().firstOrNull() },
        Calculation.Standard.COUNT to { present().size.asCell() },
        Calculation.Standard.COUNT_ALL to { size.asCell() },
        Calculation.Standard.DISTINCT_COUNT to { present().toSet().size.asCell() },
        Calculation.Standard.CHANGE_COUNT to
            { present().zipWithNext().count { (cell, next) -> cell != next }.asCell() },
    )

private fun List<CellValue>.present() = filter { it != CellValue.Missing }

private fun Int.asCell() = CellValue.Number(toDouble())

private fun PanelField.rows(allFields: List<PanelField>): Sequence<ReducedValue> {
    val others = allFields.filter { it.frame === frame && it !== this }
    return field.column.cells().asSequence().mapIndexed { row, cell ->
        val display = display.show(cell)
        ReducedValue(
            name = rowName(others, row),
            display = display,
            color = display.severity?.let { ChartColor.Meaning(it) } ?: ownColor(),
            field = this,
            samples = emptyList(),
        )
    }
}

private fun PanelField.rowName(
    others: List<PanelField>,
    row: Int,
): String {
    val texts =
        others
            .asSequence()
            .filter { it.field.column is Column.Texts }
            .map { other -> other.textAt(row).text }
            .filter { it.isNotEmpty() }
            .toList()
    val isAmbiguous = texts.isEmpty() || others.any { it.field.column is Column.Numbers }
    return when {
        !options.displayName.isNullOrEmpty() -> name
        isAmbiguous -> (texts + name).joinToString(" ")
        else -> texts.joinToString(" ")
    }
}

private fun PanelField.textAt(row: Int): DisplayText =
    display.show(field.column.cells().getOrElse(row) { CellValue.Missing })

// Rows of one column would all have the colour of the column.
private fun Sequence<ReducedValue>.withRowColors(): Sequence<ReducedValue> =
    mapIndexed { index, value ->
        val color = if (value.color is ChartColor.Slot) ChartColor.Slot(index) else value.color
        ReducedValue(
            name = value.name,
            display = value.display,
            color = color,
            field = value.field,
            samples = value.samples,
        )
    }
