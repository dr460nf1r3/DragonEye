package org.dr460nf1r3.dragoneye.core.dashboard.fields

import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation.Standard
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val PERCENT = 100.0

/**
 * One number for a series, or null if the calculation needs a value and there is none. A calculation whose result is
 * not a number gives null too, and [reduced] has its result.
 * Ported from packages/grafana-data/src/transformations/fieldReducer.ts of Grafana 13.4.0 (Apache-2.0). There, the
 * place of NaN between the sorted values of a percentile is not defined, so it is left out here.
 */
public fun reduce(
    values: List<Double?>,
    calculation: Calculation,
): Double? =
    when (calculation) {
        is Standard -> {
            REDUCERS[calculation]?.invoke(values)
        }

        is Calculation.Percentile -> {
            val sorted = values.numbers().sorted()
            sorted.getOrNull(((sorted.size - 1) * calculation.percent / PERCENT).roundToInt())
        }
    }

private typealias Reducer = List<Double?>.() -> Double?

private val PLACES: Map<Standard, Reducer> =
    mapOf(
        Standard.LAST to { lastOrNull() },
        Standard.LAST_NOT_NULL to { numbers().lastOrNull() },
        Standard.FIRST to { firstOrNull() },
        Standard.FIRST_NOT_NULL to { numbers().firstOrNull() },
    )

private val STATISTICS: Map<Standard, Reducer> =
    mapOf(
        Standard.MIN to { numbers().minOrNull() },
        Standard.MIN_ABOVE_ZERO to { numbers().filter { it > 0 }.minOrNull() },
        Standard.MAX to { numbers().maxOrNull() },
        Standard.MEAN to { numbers().unlessEmpty { average() } },
        Standard.MEDIAN to { numbers().unlessEmpty { median() } },
        Standard.VARIANCE to { filterNotNull().unlessEmpty { variance() } },
        Standard.STANDARD_DEVIATION to { filterNotNull().unlessEmpty { sqrt(variance()) } },
        Standard.SUM to { numbers().sum() },
        Standard.RANGE to { numbers().unlessEmpty { max() - min() } },
    )

private val CHANGES: Map<Standard, Reducer> =
    mapOf(
        Standard.DIFFERENCE to { numbers().unlessEmpty { last() - first() } },
        Standard.DIFFERENCE_PERCENT to { numbers().unlessEmpty { (last() - first()) / first() * PERCENT } },
        Standard.DELTA to { numbers().increase() },
        Standard.STEP to { numbers().zipWithNext { value, next -> next - value }.minOrNull() },
    )

private val COUNTS: Map<Standard, Reducer> =
    mapOf(
        Standard.COUNT to { filterNotNull().size.toDouble() },
        Standard.COUNT_ALL to { size.toDouble() },
        Standard.CHANGE_COUNT to { filterNotNull().zipWithNext().count { (value, next) -> value != next }.toDouble() },
        Standard.DISTINCT_COUNT to { filterNotNull().toSet().size.toDouble() },
    )

private val REDUCERS = PLACES + STATISTICS + CHANGES + COUNTS

private fun List<Double?>.numbers(): List<Double> = filterNotNull().filterNot(Double::isNaN)

private inline fun List<Double>.unlessEmpty(calculate: List<Double>.() -> Double): Double? =
    if (isEmpty()) null else calculate()

private fun List<Double>.median(): Double {
    val sorted = sorted()
    val middle = size / 2
    return if (size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle]) / 2
}

private fun List<Double>.variance(): Double {
    val mean = average()
    return sumOf { (it - mean) * (it - mean) } / size
}

// The first step after the reset of a counter does not count, because its start is not known.
private fun List<Double>.increase(): Double {
    val steps = zipWithNext { value, next -> next - value }
    return steps.filterIndexed { index, step -> step >= 0 && (index == 0 || steps[index - 1] >= 0) }.sum()
}
