package org.dr460nf1r3.dragoneye.data.prometheus

private const val METRIC_NAME = "__name__"

/**
 * The text of a series as an option of a variable, for example `up{job="node"}`. The value of a label has no escapes.
 * Ported from `packages/grafana-prometheus/src/result_transformer.ts` of the Prometheus plugin 13.2.5 for
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun seriesText(labels: Map<String, String>): String {
    val others = (labels - METRIC_NAME).entries.joinToString(",") { (name, value) -> "$name=\"$value\"" }
    return "${labels[METRIC_NAME].orEmpty()}{$others}"
}
