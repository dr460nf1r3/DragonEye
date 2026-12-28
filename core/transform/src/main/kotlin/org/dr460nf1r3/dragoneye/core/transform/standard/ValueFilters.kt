package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardRegex
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem
import org.dr460nf1r3.dragoneye.core.transform.keys

internal typealias RowTest = (row: Int) -> Boolean

private typealias FilterReader = (Column, ValueFilterOptions) -> RowTest

private val READERS: Map<String, FilterReader> =
    mapOf(
        "equal" to { column, options -> equalTo(column, options.value) },
        "notEqual" to { column, options -> not(equalTo(column, options.value)) },
        "isNull" to { column, _ -> column.keys.let { values -> { row -> values[row] == null } } },
        "isNotNull" to { column, _ -> column.keys.let { values -> { row -> values[row] != null } } },
        "greater" to { column, options -> compared(column, options.value) { it > 0 } },
        "greaterOrEqual" to { column, options -> compared(column, options.value) { it >= 0 } },
        "lower" to { column, options -> compared(column, options.value) { it < 0 } },
        "lowerOrEqual" to { column, options -> compared(column, options.value) { it <= 0 } },
        "between" to ::between,
        "regex" to { column, options -> matching(column, options.value) },
        "substring" to { column, options -> containing(column, options.value.text) },
        "notSubstring" to { column, options -> notContaining(column, options.value.text) },
        "inSet" to ::inSet,
    )

/**
 * Whether the value of a row passes the filter with this [id]. As in JavaScript, a missing value counts as 0 in a
 * comparison of sizes, and a text with a number is equal to that number.
 *
 * Ported from packages/grafana-data/src/transformations/matchers/valueMatchers/equalMatchers.ts, nullMatchers.ts,
 * numericMatchers.ts, regexMatchers.ts and substringMatchers.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun valueFilterOf(
    id: String,
    column: Column,
    options: ValueFilterOptions,
): RowTest {
    val reader = READERS[id] ?: throw TransformationProblem("The filter $id does not exist.")
    return reader(column, options)
}

private fun not(test: RowTest): RowTest = { row -> !test(row) }

private val JsonPrimitive?.text: String? get() = this?.contentOrNull

private fun equalTo(
    column: Column,
    value: JsonPrimitive?,
): RowTest =
    if (value == null || value is JsonNull) {
        column.keys.let { values -> { row -> values[row] == null } }
    } else if (column is Column.Texts && value.isString) {
        { row -> column.values[row] == value.content }
    } else {
        val numbers = column.scriptNumbers()
        val wanted = value.number();
        { row -> numbers[row]?.let { it == wanted } == true }
    }

private fun compared(
    column: Column,
    value: JsonPrimitive?,
    isWanted: (Int) -> Boolean,
): RowTest {
    val numbers = column.scriptNumbers()
    val limit =
        when (value) {
            null -> Double.NaN
            is JsonNull -> 0.0
            is JsonPrimitive -> value.number()
        }
    val limitText = value.text.takeIf { value?.isString == true && column is Column.Texts }
    return { row ->
        val number = numbers[row] ?: 0.0
        val text = (column as? Column.Texts)?.run { values[row] }
        when {
            number.isNaN() -> false
            limitText != null && text != null -> isWanted(text.compareTo(limitText))
            limit.isNaN() -> false
            else -> isWanted((number + 0.0).compareTo(limit + 0.0))
        }
    }
}

private fun matching(
    column: Column,
    value: JsonPrimitive?,
): RowTest {
    val pattern = value.text.orEmpty()
    val regex =
        DashboardRegex.parse("/$pattern/")
            ?: throw TransformationProblem("The regular expression $pattern is not valid.")
    return { row -> column.cellAt(row).plainText()?.let(regex::finds) == true }
}

private fun containing(
    column: Column,
    part: String?,
): RowTest =
    { row -> part != null && (part.isEmpty() || column.textAt(row)?.contains(part, ignoreCase = true) == true) }

private fun notContaining(
    column: Column,
    part: String?,
): RowTest = { row -> !part.isNullOrEmpty() && column.textAt(row)?.contains(part, ignoreCase = true) == false }

private fun Column.textAt(row: Int): String? = (this as? Column.Texts)?.run { values[row]?.ifEmpty { null } }
