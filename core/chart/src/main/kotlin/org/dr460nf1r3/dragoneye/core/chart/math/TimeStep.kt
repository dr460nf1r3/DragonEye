package org.dr460nf1r3.dragoneye.core.chart.math

import java.time.Duration

/** The distance between two ticks on the time axis. */
internal data class TimeStep(
    val amount: Int,
    val unit: TimeStepUnit,
)

internal val TimeStep.duration: Duration get() = unit.duration.multipliedBy(amount.toLong())

/** Ported from genTimeStuffs in src/opts.js of uPlot 1.6.32 (MIT). */
internal val TIME_STEPS: List<TimeStep> =
    listOf(
        TimeStepUnit.MILLISECOND to listOf(1, 2, 5, 10, 20, 25, 50, 100, 200, 250, 500),
        TimeStepUnit.SECOND to listOf(1, 5, 10, 15, 30),
        TimeStepUnit.MINUTE to listOf(1, 5, 10, 15, 30),
        TimeStepUnit.HOUR to listOf(1, 2, 3, 4, 6, 8, 12),
        TimeStepUnit.DAY to listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 15),
        TimeStepUnit.MONTH to listOf(1, 2, 3, 4, 6),
        TimeStepUnit.YEAR to listOf(1, 2, 5, 10, 25, 50, 100),
    ).flatMap { (unit, amounts) -> amounts.map { TimeStep(it, unit) } }
