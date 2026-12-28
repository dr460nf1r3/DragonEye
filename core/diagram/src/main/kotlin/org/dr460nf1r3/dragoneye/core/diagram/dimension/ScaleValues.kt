package org.dr460nf1r3.dragoneye.core.diagram.dimension

import org.dr460nf1r3.dragoneye.core.chart.mark.ShownField
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension

/**
 * A size for each row of the [field]. Ported from public/app/features/dimensions/scale.ts and
 * public/app/features/dimensions/scalar.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class ScaleValues(
    private val source: Dimension.Scale,
    private val field: ShownField?,
) {
    private val numbers =
        if (field ==
            null
        ) {
            emptyList()
        } else {
            List(field.field.column.size, field::numberAt).filterNotNull()
        }
    private val lowest = field?.run { options.min } ?: numbers.minOrNull() ?: 0.0
    private val highest = field?.run { options.max } ?: numbers.maxOrNull() ?: 0.0

    /** The one of the last value. */
    val last: Float get() = sizeAt(this.field?.lastRow ?: 0)

    fun sizeAt(row: Int): Float =
        when {
            field == null -> source.fixed
            highest <= lowest || source.max <= source.min -> source.min
            else -> source.min + (source.max - source.min) * shareOf(row)
        }

    private fun shareOf(row: Int): Float {
        val number = field.numberAt(row) ?: lowest
        val share = (number / 2 - lowest / 2) / (highest / 2 - lowest / 2)
        return share.toFloat().coerceIn(minimumValue = 0f, maximumValue = 1f)
    }
}

internal fun Dimension.Angle.angleAt(
    row: Int,
    values: ShownField?,
): Float {
    val number = values.lengthAt(row) ?: 0f
    return when {
        values == null -> fixed
        max <= min || max == 0f -> min
        isClamped -> number.coerceIn(minimumValue = min, maximumValue = max)
        else -> number % max
    }
}
