package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column

/**
 * Whether a value is between two limits.
 * Ported from packages/grafana-data/src/transformations/matchers/valueMatchers/rangeMatchers.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
internal fun between(
    column: Column,
    options: ValueFilterOptions,
): RowTest {
    val numbers = column.scriptNumbers()
    val hasNumbers = column is Column.Numbers || column is Column.Times
    val from = options.from.limit().takeUnless { options.isOpenAllowed && options.from == null }
    val to = options.to.limit().takeUnless { options.isOpenAllowed && options.to == null }
    val isOnlyMissing = from == null && to == null && options.isMissingIncluded == true
    return { row ->
        val number = numbers[row]
        val isMissing = !hasNumbers || number == null || !number.isFinite()
        if (options.isMissingIncluded != null && isMissing) {
            options.isMissingIncluded
        } else {
            !isOnlyMissing && (number ?: 0.0).isIn(from, to, options.isInclusive)
        }
    }
}

private fun Double.isIn(
    from: Double?,
    to: Double?,
    isInclusive: Boolean,
): Boolean =
    !isNaN() &&
        (from == null || if (isInclusive) this >= from else this > from) &&
        (to == null || if (isInclusive) this <= to else this < to)

// A time comes as a text after the variables are replaced.
private fun JsonPrimitive?.limit(): Double =
    when {
        this == null || this is JsonNull -> Double.NaN
        isString -> leadingInteger(content)?.toDouble() ?: Double.NaN
        else -> number()
    }
