package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.fields.type
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

private val OPERATORS: Map<String, (Double, Double) -> Double> =
    mapOf("+" to Double::plus, "-" to Double::minus, "*" to Double::times, "/" to Double::div)

private val TYPES =
    mapOf(
        "number" to ColumnType.NUMBER,
        "time" to ColumnType.TIME,
        "string" to ColumnType.STRING,
        "boolean" to ColumnType.BOOLEAN,
    )

/** Whether the right side is a number, so each frame can be calculated for itself. */
internal fun CalculateOptions.Binary?.hasNumber(): Boolean {
    val right = this?.right
    val number = (right as? JsonObject)?.get("fixed") ?: right
    return number is JsonPrimitive && number !is JsonNull && !scriptNumber(number.content).isNaN()
}

internal fun CalculateOptions.Binary?.sidesIn(frames: List<Frame>): BinarySides {
    val names = frames.flatMap { frame -> frame.fields.map { it.name } }.toSet()
    val options = this ?: CalculateOptions.Binary()
    return BinarySides(options.left.asSide(names), options.operator, options.right.asSide(names))
}

/**
 * Calculates with two fields, or with a field and a number.
 * Ported from packages/grafana-data/src/transformations/transformers/calculateField.ts and
 * packages/grafana-data/src/utils/binaryOperators.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun BinarySides.values(frames: List<Frame>): ValueSource =
    { frame ->
        val first = left.valuesIn(frame, frames)
        val second = right.valuesIn(frame, frames)
        if (first == null || second == null) null else combined(first, second)?.let(Column::Numbers)
    }

private fun BinarySides.combined(
    first: List<Double>,
    second: List<Double>,
): List<Double>? = OPERATORS[operator]?.let { operation -> first.zip(second, operation) }

/**
 * Calculates with each field of the type of the left side. The new field comes after it.
 * Ported from packages/grafana-data/src/transformations/transformers/calculateField.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun CalculateOptions.withEachOfType(
    frame: Frame,
    frames: List<Frame>,
    sides: BinarySides,
): Frame? {
    val time = frame.fields.find { it.column is Column.Times }.takeIf { isTimeSeries }
    val second = sides.right.valuesIn(frame, frames)
    val changed =
        frame.fields.map { field ->
            val isKept = !isReplacing && field !== time
            field.takeIf { isKept } to second?.let { sides.calculated(field, it) }
        }
    return if (isReplacing && changed.all { (_, new) -> new == null }) {
        null
    } else {
        frame.copy(fields = listOfNotNull(time) + changed.flatMap { (kept, new) -> listOfNotNull(kept, new) })
    }
}

private fun BinarySides.calculated(
    field: Field,
    second: List<Double>,
): Field? {
    val isIncluded = field.column.type == TYPES[type]
    val results = if (isIncluded) combined(field.column.operands(), second) else null
    return results?.let {
        field.copy(name = "${field.name} $operator ${right.text}", column = field.column.withNumbers(it))
    }
}

private fun Column.withNumbers(numbers: List<Double>): Column =
    if (this is Column.Times) {
        Column.Times(numbers.map { number -> number.takeIf(Double::isFinite)?.toLong() })
    } else {
        Column.Numbers(numbers)
    }
