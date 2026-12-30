package org.dr460nf1r3.dragoneye.core.query.completion

/**
 * The aggregations and functions with their documentation.
 *
 * Ported from `packages/grafana-prometheus/src/promql.ts` of the Prometheus plugin 13.2.5 of Grafana (AGPL-3.0-only).
 */
internal object PromqlFunctions {
    val all: List<Completion> by lazy { functionsIn("functions.tsv") }
}
