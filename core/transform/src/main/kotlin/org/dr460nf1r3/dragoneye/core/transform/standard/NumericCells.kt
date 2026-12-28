package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.columnOf
import org.dr460nf1r3.dragoneye.core.dashboard.fields.numbers
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType

/** The cells as JavaScript calculates with them: a yes is one, and a text is the number that it has. */
internal fun Column.numericCells(): List<Double?> =
    when (this) {
        is Column.Numbers, is Column.Times -> numbers()
        is Column.Booleans -> values.map { isTrue -> isTrue?.let { if (it) 1.0 else 0.0 } }
        is Column.Texts -> values.map { text -> text?.let(::scriptNumber) }
        is Column.Nested -> List(size) { null }
    }

/** The number of each cell in a column. A cell that is missing gives NaN, as `undefined` does in JavaScript. */
internal fun Column.operands(): List<Double> {
    val missing = if (this is Column.Booleans) 0.0 else Double.NaN
    return numericCells().map { it ?: missing }
}

/** A column for the results of a calculation, whose type is known only from its results. */
internal fun columnOfResults(results: List<CellValue>): Column {
    val present = results.filterNot { it == CellValue.Missing || it.isNotANumber() }
    return when {
        present.isEmpty() -> results.asNumbers()
        present.all { it is CellValue.Flag } -> columnOf(results, ColumnType.BOOLEAN)
        present.all { it.isNumeric() } -> results.asNumbers()
        else -> Column.Texts(results.map { it.takeUnless(CellValue::isNotANumber)?.plainText() })
    }
}

private fun CellValue.isNotANumber(): Boolean = this is CellValue.Number && value.isNaN()

private fun CellValue.isNumeric(): Boolean =
    when (this) {
        is CellValue.Number, is CellValue.Time -> true
        is CellValue.Text -> value.isNotBlank() && !scriptNumber(value).isNaN()
        is CellValue.Flag, is CellValue.Several, is CellValue.Nested, CellValue.Missing -> false
    }

private fun List<CellValue>.asNumbers(): Column =
    Column.Numbers(
        map { cell ->
            when (cell) {
                is CellValue.Number -> cell.value
                is CellValue.Time -> cell.epochMilliseconds.toDouble()
                is CellValue.Text -> scriptNumber(cell.value)
                is CellValue.Flag, is CellValue.Several, is CellValue.Nested, CellValue.Missing -> null
            }
        },
    )
