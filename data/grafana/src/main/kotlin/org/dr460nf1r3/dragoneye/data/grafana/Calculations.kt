package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation.Standard

private val PERCENTILE = Regex("p([1-9][0-9]?)")

// Grafana still accepts the names that the old graph had for some calculations.
private val CALCULATIONS =
    mapOf(
        "current" to Standard.LAST_NOT_NULL,
        "avg" to Standard.MEAN,
        "total" to Standard.SUM,
        "lastNotNull" to Standard.LAST_NOT_NULL,
        "last" to Standard.LAST,
        "firstNotNull" to Standard.FIRST_NOT_NULL,
        "first" to Standard.FIRST,
        "min" to Standard.MIN,
        "logmin" to Standard.MIN_ABOVE_ZERO,
        "max" to Standard.MAX,
        "mean" to Standard.MEAN,
        "median" to Standard.MEDIAN,
        "variance" to Standard.VARIANCE,
        "stdDev" to Standard.STANDARD_DEVIATION,
        "sum" to Standard.SUM,
        "count" to Standard.COUNT,
        "countAll" to Standard.COUNT_ALL,
        "range" to Standard.RANGE,
        "diff" to Standard.DIFFERENCE,
        "diffperc" to Standard.DIFFERENCE_PERCENT,
        "delta" to Standard.DELTA,
        "step" to Standard.STEP,
        "changeCount" to Standard.CHANGE_COUNT,
        "distinctCount" to Standard.DISTINCT_COUNT,
    )

/** Null for a calculation that does not give one number, for example `allValues`. */
internal fun calculationOf(name: String): Calculation? =
    CALCULATIONS[name] ?: PERCENTILE.matchEntire(name)?.let { Calculation.Percentile(it.groupValues.last().toInt()) }
