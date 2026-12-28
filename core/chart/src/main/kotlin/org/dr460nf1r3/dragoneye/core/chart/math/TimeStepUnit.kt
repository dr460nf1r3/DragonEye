package org.dr460nf1r3.dragoneye.core.chart.math

import java.time.Duration
import java.time.temporal.ChronoUnit

/** The axis only needs to know how much space a step takes, so all months have the same [duration]. */
internal enum class TimeStepUnit(
    val duration: Duration,
) {
    MILLISECOND(ChronoUnit.MILLIS.duration),
    SECOND(ChronoUnit.SECONDS.duration),
    MINUTE(ChronoUnit.MINUTES.duration),
    HOUR(ChronoUnit.HOURS.duration),
    DAY(ChronoUnit.DAYS.duration),
    MONTH(ChronoUnit.MONTHS.duration),
    YEAR(ChronoUnit.YEARS.duration),
}
