package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.chart.math.TimeDetail
import org.dr460nf1r3.dragoneye.core.chart.math.TimeTicks
import org.dr460nf1r3.dragoneye.core.dashboard.time.momentText
import java.time.Instant

/** The labels of a time axis. */
internal fun timeLabels(
    ticks: TimeTicks,
    region: Region,
): List<String> = ticks.times.map { timeLabel(it, ticks.detail, region) }

/** Ported from packages/grafana-data/src/datetime/formats.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun timeLabel(
    epochMilliseconds: Long,
    detail: TimeDetail,
    region: Region,
): String = Instant.ofEpochMilli(epochMilliseconds).atZone(region.zone).momentText(detail.pattern(), region.locale)

private fun TimeDetail.pattern(): String =
    when (this) {
        TimeDetail.MILLISECOND -> "HH:mm:ss.SSS"
        TimeDetail.SECOND -> "HH:mm:ss"
        TimeDetail.MINUTE -> "HH:mm"
        TimeDetail.HOUR -> "MM/DD HH:mm"
        TimeDetail.DAY -> "MM/DD"
        TimeDetail.MONTH -> "YYYY-MM"
        TimeDetail.YEAR -> "YYYY"
    }
