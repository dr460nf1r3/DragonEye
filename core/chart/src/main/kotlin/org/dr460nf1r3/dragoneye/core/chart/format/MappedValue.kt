package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.chart.data.RefusedExpressions
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping.Special.Match
import org.dr460nf1r3.dragoneye.core.dashboard.variables.replacedBy

// A text such as `12 ms` counts as the number at its start.
private val LEADING_NUMBER = Regex("""^[ \t\r\n]*[-+]?([0-9]+\.?[0-9]*|\.[0-9]+)([eE][-+]?[0-9]+)?""")

/**
 * What the first mapping that fits shows instead of the value.
 * Ported from packages/grafana-data/src/utils/valueMappings.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun List<ValueMapping>.displayOf(
    cell: CellValue,
    refused: RefusedExpressions = RefusedExpressions(),
): ValueMapping.Display? = firstNotNullOfOrNull { mapping -> mapping.displayFor(cell, refused) }

private fun ValueMapping.displayFor(
    cell: CellValue,
    refused: RefusedExpressions,
): ValueMapping.Display? =
    when (this) {
        is ValueMapping.Exact -> display.takeIf { cell.isEqualTo(value) }
        is ValueMapping.Range -> display.takeIf { cell.number()?.let(::contains) == true }
        is ValueMapping.Pattern -> (cell as? CellValue.Text)?.let { replaced(it.value, refused) }
        is ValueMapping.Special -> display.takeIf { match.matches(cell) }
    }

// The key is a text, and a number has the shortest one, so the key `1.0` does not fit the number 1.
private fun CellValue.isEqualTo(key: String): Boolean =
    when (this) {
        is CellValue.Number -> key == if (value.isInfinite()) value.toString() else numberText(value)
        is CellValue.Text -> key == value
        is CellValue.Flag -> key == isTrue.toString()
        is CellValue.Time -> key == epochMilliseconds.toString()
        is CellValue.Several, is CellValue.Nested, CellValue.Missing -> false
    }

private fun CellValue.number(): Double? =
    when (this) {
        is CellValue.Number -> value.takeUnless(Double::isNaN)
        is CellValue.Text -> LEADING_NUMBER.find(value)?.run { this.value.toDoubleOrNull() }
        is CellValue.Time -> epochMilliseconds.toDouble()
        is CellValue.Flag, is CellValue.Several, is CellValue.Nested, CellValue.Missing -> null
    }

private fun ValueMapping.Range.contains(value: Double): Boolean =
    value in (from ?: Double.NEGATIVE_INFINITY)..(to ?: Double.POSITIVE_INFINITY)

// The text of the mapping replaces the part that fits, and it can use the groups, for example `$1`.
private fun ValueMapping.Pattern.replaced(
    value: String,
    refused: RefusedExpressions,
): ValueMapping.Display? =
    refused.resultOf(pattern) { regex ->
        if (regex.finds(value)) display.copy(text = display.text?.let { value.replacedBy(regex, it) }) else null
    }

private fun Match.matches(cell: CellValue): Boolean =
    when (this) {
        Match.NULL -> cell == CellValue.Missing
        Match.NAN -> cell.isNotANumber()
        Match.NULL_OR_NAN -> cell == CellValue.Missing || cell.isNotANumber()
        Match.TRUE -> cell == CellValue.Flag(isTrue = true) || cell == CellValue.Text("true")
        Match.FALSE -> cell == CellValue.Flag(isTrue = false) || cell == CellValue.Text("false")
        Match.EMPTY -> cell == CellValue.Text("")
    }

internal fun CellValue.isNotANumber(): Boolean = this is CellValue.Number && value.isNaN()
