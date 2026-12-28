package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

/** The value of `legendFormat` that Grafana saves for the legend option "Auto". */
internal const val AUTOMATIC_LEGEND = "__auto"

/**
 * Names the [series] of one query with the labels that differ between them. With one series nobody can know which
 * labels are always the same, so it keeps all of them.
 * Ported from `transformV2` in `packages/grafana-prometheus/src/result_transformer.ts` of the Prometheus plugin
 * 13.2.5 for Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun withAutomaticLegend(
    series: List<Frame>,
    all: List<Frame>,
): List<Frame> {
    val metrics = series.flatMap { it.fields }.filter(Field::isMetric)
    val common = if (series.size == 1) emptyMap() else commonLabels(metrics.map { it.labels })
    return series.map { frame ->
        val name = seriesName(frame, all, common)
        frame.copy(fields = frame.fields.map { if (it.isMetric()) it.copy(displayName = name) else it })
    }
}

private fun Field.isMetric() = name.isNotEmpty() && labels["__name__"] == name
