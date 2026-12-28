package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cells
import org.dr460nf1r3.dragoneye.core.dashboard.fields.reduced
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions
import org.dr460nf1r3.dragoneye.core.dashboard.regex.SlowRegexException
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
    val chosen = fields.filter { !it.isHidden }.chosenBy(options.fields)
    val values =
        if (options.isShowingAllValues) {
            chosen.asSequence().flatMap { it.rows(fields) }.withRowColors()
        } else {
            chosen.asSequence().map { it.reduced(options.calculation) }
        }
    return values.take(limit).toList()
}

// The panel has a notice about an expression that takes too long or that the app cannot read.
private fun List<PanelField>.chosenBy(expression: String?): List<PanelField> =
    if (expression.isNullOrEmpty()) {
        filter { it.field.column is Column.Numbers }
    } else {
        try {
            DashboardRegex.parse(expression)?.let { regex -> filter { regex.finds(it.name) } }.orEmpty()
        } catch (_: SlowRegexException) {
            emptyList()
        }
    }

private fun PanelField.reduced(calculation: Calculation): ReducedValue {
    val display = display.show(field.column.reduced(calculation))
    return ReducedValue(
        name = name,
        display = display,
        color = display.color ?: ownColor(),
        field = this,
        samples = timedNumbers(),
    )
}

private fun PanelField.rows(allFields: List<PanelField>): Sequence<ReducedValue> {
    val others = allFields.filter { it.frame === frame && it !== this }
    return field.column.cells().asSequence().mapIndexed { row, cell ->
        val display = display.show(cell)
        ReducedValue(
            name = rowName(others, row),
            display = display,
            color = display.color ?: ownColor(),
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

private fun PanelField.textAt(row: Int): DisplayText = display.show(field.column.cellAt(row))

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
