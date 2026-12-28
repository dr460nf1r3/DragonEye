package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.Region

private const val SINGLE_SAMPLE_SHARE = 10

/**
 * One block for each sample. The time axis has space for half of a block on both sides.
 * Ported from public/app/core/components/TimelineChart/timeline.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun statusHistoryModel(
    fields: List<PanelField>,
    window: LongRange?,
    region: Region,
): TimelineModel {
    val times = fields.shownTimes()
    val period = windowOf(window, times.flatten())
    val step = times.mapNotNull(::stepOf).minOrNull() ?: (period.last - period.first) / SINGLE_SAMPLE_SHARE
    return TimelineModel(
        window = period.first - step / 2..period.last + step / 2,
        rows =
            timelineRows(
                fields = fields,
                window = period,
                isMergingEqualValues = false,
                region = region,
                step = step,
            ),
        step = step,
    )
}

/** The most samples that a series has in the [window]. */
internal fun samplesInRow(
    fields: List<PanelField>,
    window: LongRange?,
): Int =
    fields.shownTimes().maxOfOrNull { times -> if (window == null) times.size else times.count { it in window } } ?: 0

private fun List<PanelField>.shownTimes(): List<List<Long>> =
    distinctBy { System.identityHashCode(it.frame) }.map { field ->
        field.frame
            .times()
            .orEmpty()
            .filterNotNull()
    }

private fun stepOf(times: List<Long>): Long? =
    times
        .asSequence()
        .sorted()
        .zipWithNext { time, next -> next - time }
        .filter { it > 0 }
        .minOrNull()
