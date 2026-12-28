package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.MOST_EVENTS
import java.time.Instant
import kotlin.time.Duration

/**
 * Makes one annotation of the active samples of a series that are not farther apart than the [step]. Of too many
 * annotations it only gives the newest ones, which Grafana does not do.
 *
 * Ported from `processEvents` in `packages/grafana-prometheus/src/annotations.ts` of the plugin 13.2.5 of Grafana for
 * Prometheus (AGPL-3.0-only).
 */
internal fun annotationsOf(
    frames: List<Frame>,
    query: AnnotationQuery,
    source: Source.Prometheus,
    step: Duration,
): List<ChartEvent.Annotation> {
    val periods =
        frames.filter { it.fields.isNotEmpty() }.flatMap { frame ->
            val series = frame.fields.last()
            periodsOf(activeTimes(frame.fields.first(), series, source.isValueTime), step).map { series.labels to it }
        }
    val newest = compareByDescending<Pair<Map<String, String>, LongRange>> { (_, period) -> period.first }
    val shown =
        if (periods.size >
            MOST_EVENTS
        ) {
            periods.sortedWith(newest).subList(fromIndex = 0, toIndex = MOST_EVENTS)
        } else {
            periods
        }
    return shown.map { (labels, period) ->
        ChartEvent.Annotation(
            start = Instant.ofEpochMilli(period.first),
            end = Instant.ofEpochMilli(period.last).takeIf { period.last > period.first },
            text = source.textFormat?.let { renderLegendFormat(it, labels) }.orEmpty(),
            tags = labels.filterKeys { it in source.tagLabels }.values.toList(),
            color = query.color,
            title = source.titleFormat?.let { renderLegendFormat(it, labels) },
        )
    }
}

private fun activeTimes(
    times: Field,
    series: Field,
    isValueTime: Boolean,
): List<Long> {
    val values = (series.column as? Column.Numbers)?.values.orEmpty()
    return if (isValueTime) {
        values.mapNotNull { value -> value?.takeIf { it > 0 }?.toLong() }
    } else {
        val moments = (times.column as? Column.Times)?.epochMilliseconds.orEmpty()
        moments
            .zip(values)
            .mapNotNull { (time, value) -> time?.takeIf { value != null && value > 0 } }
    }
}

private fun periodsOf(
    times: List<Long>,
    step: Duration,
): List<LongRange> =
    buildList {
        times.forEach { time ->
            val open = lastOrNull()?.takeIf { it.last + step.inWholeMilliseconds >= time }
            if (open == null) add(time..time) else this[lastIndex] = open.first..time
        }
    }
