package org.dr460nf1r3.dragoneye.core.chart.math

import java.time.Duration

/** The parts of a date that the labels of a time axis have. */
internal enum class TimeDetail { MILLISECOND, SECOND, MINUTE, HOUR, DAY, MONTH, YEAR }

private val DAY = Duration.ofDays(1)
private val YEAR = Duration.ofDays(365)

/** Ported from packages/grafana-ui/src/components/uPlot/config/UPlotAxisBuilder.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun timeDetail(
    step: Duration,
    length: Duration,
): TimeDetail =
    when {
        step < Duration.ofSeconds(1) -> TimeDetail.MILLISECOND
        step <= Duration.ofMinutes(1) -> TimeDetail.SECOND
        length <= DAY -> TimeDetail.MINUTE
        step <= DAY -> TimeDetail.HOUR
        length < YEAR -> TimeDetail.DAY
        step < YEAR -> TimeDetail.MONTH
        else -> TimeDetail.YEAR
    }
