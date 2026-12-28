package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.fields.matches
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.keys
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.stepWith
import org.dr460nf1r3.dragoneye.core.transform.texts

private const val TIME_NAME = "Time"

@Serializable
internal data class GroupingToMatrix(
    val columnField: String = "",
    val rowField: String = "",
    val valueField: String = "",
    val emptyValue: SpecialValue = SpecialValue.EMPTY,
)

/**
 * Makes a column of each value of a field and a row of each value of another one. If a cell has several values, the
 * last one wins. More than one frame stays as it is.
 * Ported from packages/grafana-data/src/transformations/transformers/groupingToMatrix.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
internal val GROUPING_TO_MATRIX =
    stepWith<GroupingToMatrix> { frames, _ -> frames.singleOrNull()?.let(::matrix)?.let(::listOf) ?: frames }

private fun GroupingToMatrix.matrix(frame: Frame): Frame? {
    val columnName = columnField.ifEmpty { TIME_NAME }
    val rowName = rowField.ifEmpty { TIME_NAME }
    val columnKey = frame.find(columnName)
    val rowKey = frame.find(rowName)
    val value = frame.find(valueField.ifEmpty { VALUE_NAME })
    return if (columnKey == null || rowKey == null || value == null) {
        null
    } else {
        val name = "$rowName\\$columnName"
        Frame(
            refId = "",
            name = null,
            fields = matrixOf(columnKey, rowKey.copy(name = name, labels = emptyMap()), value),
        )
    }
}

private fun Frame.find(name: String): Field? = fields.find { Matcher.ByName(name).matches(it, this, listOf(this)) }

private fun GroupingToMatrix.matrixOf(
    columnKey: Field,
    rowKey: Field,
    value: Field,
): List<Field> {
    val columns = Distinct.from(columnKey.column.keys)
    val rows = Distinct.from(rowKey.column.keys)
    checkSize(rows = rows.firstRows.size.toLong(), columns = columns.firstRows.size + 1)
    val sources = List(columns.firstRows.size) { IntArray(rows.firstRows.size) { -1 } }
    repeat(value.column.size) { sources[columns.places[it]][rows.places[it]] = it }
    val names = columnKey.column.rowsAt(columns.firstRows).texts()
    val hasTextNames = columnKey.column is Column.Texts || columnKey.column is Column.Booleans
    val options = value.options.copy(displayName = null, noValue = emptyValue.asText(value))
    val model =
        fieldNamed(name = "", column = value.column, options = options)
            .copy(displayName = value.displayName.takeIf { hasTextNames })
    val cells =
        names.zip(sources) { name, source ->
            model.copy(name = name.orEmpty(), column = emptyValue.filled(value.column.rowsAt(source)))
        }
    return listOf(rowKey.copy(column = rowKey.column.rowsAt(rows.firstRows))) + cells
}

private fun SpecialValue.filled(column: Column): Column =
    when (column) {
        is Column.Texts -> if (text == null) column else Column.Texts(column.values.map { it ?: text })
        is Column.Numbers -> if (this == SpecialValue.ZERO) Column.Numbers(column.values.map { it ?: 0.0 }) else column
        is Column.Booleans -> isFlag?.let { flag -> Column.Booleans(column.values.map { it ?: flag }) } ?: column
        is Column.Times, is Column.Nested -> column
    }

private val SpecialValue.isFlag: Boolean? get() = text?.toBooleanStrictOrNull()

// A column of another type cannot hold the value, but its empty cells can show the text of it.
private fun SpecialValue.asText(value: Field): String? =
    when (value.column) {
        is Column.Numbers -> isFlag?.toString()
        is Column.Times -> text?.ifEmpty { null }
        is Column.Booleans -> text?.takeIf { this == SpecialValue.ZERO }
        is Column.Texts, is Column.Nested -> null
    } ?: value.options.noValue
