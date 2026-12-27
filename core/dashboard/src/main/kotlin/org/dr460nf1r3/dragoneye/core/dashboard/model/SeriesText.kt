package org.dr460nf1r3.dragoneye.core.dashboard.model

/** The label that has the name of the metric. */
public const val METRIC_NAME: String = "__name__"

/**
 * The text of a series, for example `up{job="node"}`. The value of a label has no escapes.
 * Ported from `packages/grafana-prometheus/src/result_transformer.ts` of the Prometheus plugin 13.2.5 for
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
public fun seriesText(labels: Map<String, String>): String {
    val others = (labels - METRIC_NAME).entries.joinToString(",") { (name, value) -> "$name=\"$value\"" }
    return "${labels[METRIC_NAME].orEmpty()}{$others}"
}
