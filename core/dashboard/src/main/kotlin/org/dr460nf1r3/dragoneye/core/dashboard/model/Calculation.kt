package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** Turns the samples of a series into one number. Grafana calls it a reducer. */
@Serializable(with = CalculationSerializer::class)
public sealed interface Calculation {
    public enum class Standard : Calculation {
        LAST_NOT_NULL,
        LAST,
        FIRST_NOT_NULL,
        FIRST,
        MIN,
        MIN_ABOVE_ZERO,
        MAX,
        MEAN,
        MEDIAN,
        VARIANCE,
        STANDARD_DEVIATION,
        SUM,
        COUNT,
        COUNT_ALL,
        RANGE,

        /** The last value minus the first one. */
        DIFFERENCE,
        DIFFERENCE_PERCENT,

        /** The sum of all increases, so a counter can start again at zero. */
        DELTA,

        /** The smallest distance between two values. */
        STEP,
        CHANGE_COUNT,
        DISTINCT_COUNT,

        /** This one and the next one give a yes or a no. */
        ALL_IS_ZERO,
        ALL_IS_NULL,

        /** This one and the next one give several values. */
        ALL_VALUES,
        UNIQUE_VALUES,
    }

    /** [percent] is from 1 to 99. */
    public data class Percentile(
        val percent: Int,
    ) : Calculation
}
