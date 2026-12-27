package org.dr460nf1r3.dragoneye.core.chart.math

import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions.Calculation

/**
 * One value for a series, or null if all its values are missing. NaN only counts for the last value of the series.
 * Ported from packages/grafana-data/src/transformations/fieldReducer.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun reduce(
    values: List<Double?>,
    calculation: Calculation,
): Double? {
    val numbers = values.filterNotNull().filterNot(Double::isNaN)
    return when (calculation) {
        Calculation.LAST -> values.lastOrNull()
        Calculation.LAST_NOT_NULL -> numbers.lastOrNull()
        Calculation.MEAN -> if (numbers.isEmpty()) null else numbers.sum() / numbers.size
        Calculation.MIN -> numbers.minOrNull()
        Calculation.MAX -> numbers.maxOrNull()
        Calculation.SUM -> numbers.sum()
    }
}
