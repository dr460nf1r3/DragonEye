package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column

/** One value of a column, whose type decides how it is shown. */
internal sealed interface CellValue {
    data class Number(
        val value: Double,
    ) : CellValue

    data class Time(
        val epochMilliseconds: Long,
    ) : CellValue

    data class Text(
        val value: String,
    ) : CellValue

    data class Flag(
        val isTrue: Boolean,
    ) : CellValue

    data object Missing : CellValue
}

internal fun Column.cells(): List<CellValue> =
    when (this) {
        is Column.Numbers -> values.map { value -> value?.let(CellValue::Number) ?: CellValue.Missing }
        is Column.Times -> epochMilliseconds.map { time -> time?.let(CellValue::Time) ?: CellValue.Missing }
        is Column.Texts -> values.map { text -> text?.let(CellValue::Text) ?: CellValue.Missing }
        is Column.Booleans -> values.map { flag -> flag?.let(CellValue::Flag) ?: CellValue.Missing }
        is Column.Nested -> values.map { CellValue.Missing }
    }
