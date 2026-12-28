package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln

private const val PERCENT = "percent"
private const val HALF = 0.5

// A larger number has no fraction.
private const val LARGEST_FRACTION = 4_503_599_627_370_496.0

private val OPERATORS: Map<String, (Double) -> Double> =
    mapOf(
        "abs" to ::abs,
        "exp" to ::exp,
        "ln" to ::ln,
        "round" to ::roundedHalfUp,
        "floor" to ::floor,
        "ceil" to ::ceil,
    )

/**
 * Changes each number of one field.
 * Ported from packages/grafana-data/src/transformations/transformers/calculateField.ts and
 * packages/grafana-data/src/utils/unaryOperators.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun CalculateOptions.Unary.values(frames: List<Frame>): ValueSource =
    { frame ->
        val field =
            frame.fields.lastOrNull { it.column is Column.Numbers && sourceName(it, frame, frames) == fieldName }
        field?.run { calculated(column.operands()) }
    }

private fun CalculateOptions.Unary.calculated(values: List<Double>): Column? {
    val operation = if (operator == PERCENT) shareOf(values) else OPERATORS[operator]
    return operation?.takeIf { values.isNotEmpty() }?.let { Column.Numbers(values.map(it)) }
}

private fun shareOf(values: List<Double>): (Double) -> Double {
    val total = values.filter(Double::isFinite).sum()
    return { value -> if (total == 0.0) value else value / total }
}

/** Rounds a half up as `Math.round` of JavaScript does, so -2.5 becomes -2. */
internal fun roundedHalfUp(value: Double): Double {
    val lower = floor(value)
    return if (abs(value) < LARGEST_FRACTION && value - lower >= HALF) lower + 1 else lower
}
