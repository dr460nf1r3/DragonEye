package org.dr460nf1r3.dragoneye.core.query.promql

/**
 * What the query needs at the cursor.
 * Ported from `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/situation.ts`
 * of Grafana, Prometheus plugin 13.2.5 (AGPL-3.0-only).
 */
internal sealed interface Situation {
    data class AfterSelector(
        val modifiers: List<RangeModifier>,
    ) : Situation

    data object InFunction : Situation

    data object AtRoot : Situation

    data object Empty : Situation

    data object InDuration : Situation

    data class LabelNames(
        val metric: String?,
        val others: List<Label>,
        val isQuoted: Boolean = false,
    ) : Situation

    data class Grouping(
        val metric: String,
    ) : Situation

    data class LabelValues(
        val metric: String?,
        /** With its quotes if the query has it in quotes. */
        val label: String,
        val others: List<Label>,
        val isQuoted: Boolean,
    ) : Situation
}
