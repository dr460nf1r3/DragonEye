package org.dr460nf1r3.dragoneye.core.transform

import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation.Standard
import org.dr460nf1r3.dragoneye.core.dashboard.time.ordinalSuffix

private val NAMES =
    mapOf(
        Standard.LAST_NOT_NULL to CalculationName(id = "lastNotNull", name = "Last *"),
        Standard.LAST to CalculationName(id = "last", name = "Last"),
        Standard.FIRST_NOT_NULL to CalculationName(id = "firstNotNull", name = "First *"),
        Standard.FIRST to CalculationName(id = "first", name = "First"),
        Standard.MIN to CalculationName(id = "min", name = "Min"),
        Standard.MIN_ABOVE_ZERO to CalculationName(id = "logmin", name = "Min (above zero)"),
        Standard.MAX to CalculationName(id = "max", name = "Max"),
        Standard.MEAN to CalculationName(id = "mean", name = "Mean"),
        Standard.MEDIAN to CalculationName(id = "median", name = "Median"),
        Standard.VARIANCE to CalculationName(id = "variance", name = "Variance"),
        Standard.STANDARD_DEVIATION to CalculationName(id = "stdDev", name = "StdDev"),
        Standard.SUM to CalculationName(id = "sum", name = "Total"),
        Standard.COUNT to CalculationName(id = "count", name = "Count"),
        Standard.COUNT_ALL to CalculationName(id = "countAll", name = "Count all"),
        Standard.RANGE to CalculationName(id = "range", name = "Range"),
        Standard.DIFFERENCE to CalculationName(id = "diff", name = "Difference"),
        Standard.DIFFERENCE_PERCENT to CalculationName(id = "diffperc", name = "Difference percent"),
        Standard.DELTA to CalculationName(id = "delta", name = "Delta"),
        Standard.STEP to CalculationName(id = "step", name = "Step"),
        Standard.CHANGE_COUNT to CalculationName(id = "changeCount", name = "Change Count"),
        Standard.DISTINCT_COUNT to CalculationName(id = "distinctCount", name = "Distinct Count"),
        Standard.ALL_IS_ZERO to CalculationName(id = "allIsZero", name = "All Zeros"),
        Standard.ALL_IS_NULL to CalculationName(id = "allIsNull", name = "All Nulls"),
        Standard.ALL_VALUES to CalculationName(id = "allValues", name = "All values"),
        Standard.UNIQUE_VALUES to CalculationName(id = "uniqueValues", name = "All unique values"),
    )

/** Ported from packages/grafana-data/src/transformations/fieldReducer.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun Calculation.naming(): CalculationName =
    when (this) {
        is Standard -> {
            NAMES.getValue(this)
        }

        is Calculation.Percentile -> {
            CalculationName(
                id = "p$percent",
                name = "$percent${ordinalSuffix(percent.toLong())} %",
            )
        }
    }
