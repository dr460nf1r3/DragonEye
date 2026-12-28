package org.dr460nf1r3.dragoneye.core.dashboard.fields

import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation.Standard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column

// A time minus another one is a length, and a sum of times has no meaning.
private val PLACES_IN_TIME =
    setOf(
        Standard.LAST,
        Standard.LAST_NOT_NULL,
        Standard.FIRST,
        Standard.FIRST_NOT_NULL,
        Standard.MIN,
        Standard.MIN_ABOVE_ZERO,
        Standard.MAX,
        Standard.MEAN,
        Standard.MEDIAN,
    )

private typealias CellReducer = List<CellValue>.() -> CellValue?

private val REDUCERS_WITHOUT_NUMBER: Map<Calculation, CellReducer> =
    mapOf(
        Standard.ALL_IS_ZERO to { CellValue.Flag(present().run { isNotEmpty() && all { it.number() == 0.0 } }) },
        Standard.ALL_IS_NULL to { CellValue.Flag(present().isEmpty()) },
        Standard.ALL_VALUES to { CellValue.Several(this) },
        Standard.UNIQUE_VALUES to { CellValue.Several(distinct()) },
    )

// A text has a place in the column, but it is not a number.
private val TEXT_REDUCERS: Map<Calculation, CellReducer> =
    mapOf(
        Standard.LAST to { lastOrNull() },
        Standard.LAST_NOT_NULL to { present().lastOrNull() },
        Standard.FIRST to { firstOrNull() },
        Standard.FIRST_NOT_NULL to { present().firstOrNull() },
        Standard.COUNT to { present().size.asCell() },
        Standard.COUNT_ALL to { size.asCell() },
        Standard.DISTINCT_COUNT to { present().toSet().size.asCell() },
        Standard.CHANGE_COUNT to { present().zipWithNext().count { (cell, next) -> cell != next }.asCell() },
    )

/**
 * One cell for the column. A text has a place and a count, but no size, so its maximum is missing.
 * Ported from packages/grafana-data/src/transformations/fieldReducer.ts of Grafana 13.4.0 (Apache-2.0).
 */
public fun Column.reduced(calculation: Calculation): CellValue {
    val reducer = REDUCERS_WITHOUT_NUMBER[calculation] ?: TEXT_REDUCERS[calculation].takeUnless { hasNumbers }
    return if (reducer == null) reducedNumber(calculation) else reducer(cells()) ?: CellValue.Missing
}

private fun Column.reducedNumber(calculation: Calculation): CellValue {
    val number = reduce(numbers(), calculation).takeIf { hasNumbers }
    val isPlace = calculation in PLACES_IN_TIME || calculation is Calculation.Percentile
    return when {
        number == null -> CellValue.Missing
        this is Column.Times && isPlace -> CellValue.Time(number.toLong())
        else -> CellValue.Number(number)
    }
}

private val Column.hasNumbers: Boolean get() = this is Column.Numbers || this is Column.Times

/** The values as numbers. A column of another type than number and time has none. */
public fun Column.numbers(): List<Double?> =
    when (this) {
        is Column.Numbers -> values
        is Column.Times -> epochMilliseconds.map { it?.toDouble() }
        is Column.Texts, is Column.Booleans, is Column.Nested -> emptyList()
    }

private fun List<CellValue>.present() =
    filter { if (it is CellValue.Number) !it.value.isNaN() else it != CellValue.Missing }

private fun CellValue.number() = (this as? CellValue.Number)?.value

private fun Int.asCell() = CellValue.Number(toDouble())
