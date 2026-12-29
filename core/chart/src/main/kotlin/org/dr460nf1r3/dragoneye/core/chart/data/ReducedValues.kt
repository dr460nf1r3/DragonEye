package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cells
import org.dr460nf1r3.dragoneye.core.dashboard.fields.reduced
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions

private const val DEFAULT_LIMIT = 25

/**
 * One value for each field that the options choose, or one for each row.
 * Ported from packages/grafana-data/src/field/fieldDisplay.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun reducedValues(
    fields: List<PanelField>,
    options: ReduceOptions,
): List<ReducedValue> {
    val chosen = fields.filter { !it.isHidden }.chosenBy(options.fields)
    return if (options.isShowingAllValues) {
        val limit = options.limit?.takeIf { it > 0 } ?: DEFAULT_LIMIT
        chosen
            .asSequence()
            .flatMap { it.rows(fields) }
            .withRowColors()
            .take(limit)
            .toList()
    } else {
        chosen.map { it.reduced(options.calculation) }
    }
}

// The panel has a notice about an expression that takes too long or that the app cannot read.
private fun List<PanelField>.chosenBy(expression: String?): List<PanelField> =
    if (expression.isNullOrEmpty()) {
        filter { it.field.column is Column.Numbers }
    } else {
        firstOrNull()
            ?.run { display.refused.resultOf(expression) { regex -> filter { regex.finds(it.name) } } }
            .orEmpty()
    }

private fun PanelField.reduced(calculation: Calculation): ReducedValue {
    val display = display.show(field.column.reduced(calculation))
    return ReducedValue(
        name = name,
        display = display,
        color = display.color ?: ownColor(),
        field = this,
        samples = timedNumbers(),
        point = pointAt(row = null, shown = display),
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
            point = pointAt(row = row, shown = display),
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
            .map { other -> other.shownAt(row).text }
            .filter { it.isNotEmpty() }
            .toList()
    val isAmbiguous = texts.isEmpty() || others.any { it.field.column is Column.Numbers }
    return when {
        !options.displayName.isNullOrEmpty() -> name
        isAmbiguous -> (texts + name).joinToString(" ")
        else -> texts.joinToString(" ")
    }
}

// Rows of one column would all have the colour of the column.
private fun Sequence<ReducedValue>.withRowColors(): Sequence<ReducedValue> =
    mapIndexed { index, value ->
        if (value.color is ChartColor.Slot) value.copy(color = ChartColor.Slot(index)) else value
    }
