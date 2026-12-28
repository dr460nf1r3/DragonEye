package org.dr460nf1r3.dragoneye.core.dashboard.fields

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/** One value of a column, whose type decides how it is shown. */
public sealed interface CellValue {
    public data class Number(
        val value: Double,
    ) : CellValue

    public data class Time(
        val epochMilliseconds: Long,
    ) : CellValue

    public data class Text(
        val value: String,
    ) : CellValue

    public data class Flag(
        val isTrue: Boolean,
    ) : CellValue

    public data class Nested(
        val frames: List<Frame>,
    ) : CellValue

    /** The result of a calculation that keeps more than one value. */
    public data class Several(
        val values: List<CellValue>,
    ) : CellValue

    public data object Missing : CellValue
}

public val Column.type: ColumnType
    get() =
        when (this) {
            is Column.Times -> ColumnType.TIME
            is Column.Numbers -> ColumnType.NUMBER
            is Column.Texts -> ColumnType.STRING
            is Column.Booleans -> ColumnType.BOOLEAN
            is Column.Nested -> ColumnType.NESTED
        }

public fun Column.cells(): List<CellValue> = List(size, ::cellAt)

/** A [row] outside the column has no value. */
public fun Column.cellAt(row: Int): CellValue =
    when (this) {
        is Column.Numbers -> values.getOrNull(row)?.let(CellValue::Number)
        is Column.Times -> epochMilliseconds.getOrNull(row)?.let(CellValue::Time)
        is Column.Texts -> values.getOrNull(row)?.let(CellValue::Text)
        is Column.Booleans -> values.getOrNull(row)?.let(CellValue::Flag)
        is Column.Nested -> values.getOrNull(row)?.let(CellValue::Nested)
    } ?: CellValue.Missing

/** Puts [cells] into a column. Only a column of texts can hold each value, and another [type] loses the others. */
public fun columnOf(
    cells: List<CellValue>,
    type: ColumnType,
): Column =
    when (type) {
        ColumnType.TIME -> Column.Times(cells.map { (it as? CellValue.Time)?.epochMilliseconds })
        ColumnType.NUMBER -> Column.Numbers(cells.map { (it as? CellValue.Number)?.value })
        ColumnType.STRING -> Column.Texts(cells.map(CellValue::plainText))
        ColumnType.BOOLEAN -> Column.Booleans(cells.map { (it as? CellValue.Flag)?.isTrue })
        ColumnType.NESTED -> Column.Nested(cells.map { (it as? CellValue.Nested)?.frames })
    }

/** The value without a unit, as JavaScript writes it. Null if there is none. */
public fun CellValue.plainText(): String? =
    when (this) {
        is CellValue.Number -> plainNumber(value)
        is CellValue.Time -> epochMilliseconds.toString()
        is CellValue.Text -> value
        is CellValue.Flag -> isTrue.toString()
        is CellValue.Several -> values.joinToString(", ") { it.plainText().orEmpty() }
        is CellValue.Nested, CellValue.Missing -> null
    }
