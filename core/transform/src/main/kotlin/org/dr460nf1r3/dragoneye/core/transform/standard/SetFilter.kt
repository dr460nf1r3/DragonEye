package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem
import org.dr460nf1r3.dragoneye.core.transform.keys

/**
 * Whether a value is one of several.
 * Ported from packages/grafana-data/src/transformations/matchers/valueMatchers/setMatchers.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
internal fun inSet(
    column: Column,
    options: ValueFilterOptions,
): RowTest {
    if (options.mode == "display") throw TransformationProblem("A filter for formatted values is not supported.")
    val values = column.keys
    val selected = options.values.map { it.keyFor(column) }.toSet()
    return { row ->
        values[row].let {
            if (it == null && options.isMissingIncluded != null) options.isMissingIncluded else it in selected
        }
    }
}

// A value of another type is in the set as itself, so it is never equal to a value of the column.
private fun JsonPrimitive.keyFor(column: Column): Any? =
    when {
        this is JsonNull -> null
        isString -> content
        booleanOrNull != null -> booleanOrNull
        column is Column.Times -> number().toLong()
        else -> number() + 0.0
    }
