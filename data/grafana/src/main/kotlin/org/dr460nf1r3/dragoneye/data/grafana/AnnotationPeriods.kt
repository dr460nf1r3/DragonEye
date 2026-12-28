package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import java.time.Instant
import kotlin.time.Duration

/**
 * Makes one annotation of the active samples of a series that are not farther apart than the [step].
 *
 * Ported from `processEvents` in `packages/grafana-prometheus/src/annotations.ts` of the plugin 13.2.5 of Grafana for
 * Prometheus (AGPL-3.0-only).
 */
internal fun annotationsOf(
    frames: List<Frame>,
    query: AnnotationQuery,
    source: Source.Prometheus,
    step: Duration,
): List<ChartEvent.Annotation> =
    frames.filter { it.fields.isNotEmpty() }.flatMap { frame ->
        val series = frame.fields.last()
        val labels = series.labels
        periodsOf(activeTimes(frame.fields.first(), series, source.isValueTime), step).map { (start, end) ->
            ChartEvent.Annotation(
                start = Instant.ofEpochMilli(start),
                end = Instant.ofEpochMilli(end).takeIf { end > start },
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
): List<Pair<Long, Long>> =
    times.fold(emptyList()) { periods, time ->
        val open = periods.lastOrNull()?.takeIf { it.second + step.inWholeMilliseconds >= time }
        if (open == null) periods + (time to time) else periods.dropLast(1) + (open.first to time)
    }
