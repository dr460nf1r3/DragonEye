package org.dr460nf1r3.dragoneye.core.transform

import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.numbers
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/** The values of these [rows] in their order. A row outside the column, such as -1, has no value. */
internal fun Column.rowsAt(rows: IntArray): Column =
    when (this) {
        is Column.Times -> Column.Times(epochMilliseconds.rowsAt(rows))
        is Column.Numbers -> Column.Numbers(values.rowsAt(rows))
        is Column.Texts -> Column.Texts(values.rowsAt(rows))
        is Column.Booleans -> Column.Booleans(values.rowsAt(rows))
        is Column.Nested -> Column.Nested(values.rowsAt(rows))
    }

private fun <T> List<T?>.rowsAt(rows: IntArray): List<T?> = rows.map(::getOrNull)

internal fun Frame.rowsAt(rows: IntArray): Frame =
    copy(fields = fields.map { it.copy(column = it.column.rowsAt(rows)) })

/** The values as the column stores them, so a step can compare them without a new object for each. */
internal val Column.raw: List<Any?>
    get() =
        when (this) {
            is Column.Times -> epochMilliseconds
            is Column.Numbers -> values
            is Column.Texts -> values
            is Column.Booleans -> values
            is Column.Nested -> values
        }

/** The values without the difference between 0 and -0, which JavaScript does not make in a key. */
internal val Column.keys: List<Any?>
    get() = if (this is Column.Numbers) values.map { if (it == 0.0) 0.0 else it } else raw

internal fun Column.texts(): List<String?> = if (this is Column.Texts) values else List(size) { cellAt(it).plainText() }

/** All [columns] below each other. If their types differ, the result is a column of texts. */
internal fun stacked(columns: List<Column>): Column =
    when {
        columns.all { it is Column.Numbers } -> {
            Column.Numbers(columns.flatMap(Column::numbers))
        }

        columns.all { it is Column.Numbers || it is Column.Times } -> {
            stackedNumbers(columns)
        }

        columns.all { it is Column.Booleans } -> {
            Column.Booleans(columns.filterIsInstance<Column.Booleans>().flatMap { it.values })
        }

        columns.all { it is Column.Nested } -> {
            Column.Nested(columns.filterIsInstance<Column.Nested>().flatMap { it.values })
        }

        else -> {
            Column.Texts(columns.flatMap(Column::texts))
        }
    }

private fun stackedNumbers(columns: List<Column>): Column =
    if (columns.first() is Column.Times) {
        Column.Times(
            columns.flatMap { if (it is Column.Times) it.epochMilliseconds else it.numbers().map { n -> n?.toLong() } },
        )
    } else {
        Column.Numbers(columns.flatMap(Column::numbers))
    }
