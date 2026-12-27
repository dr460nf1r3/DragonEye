package org.dr460nf1r3.dragoneye.core.query.promql

private const val NEEDED_FEATURE = "Requires Prometheus with --enable-feature=promql-extended-range-selectors."

/**
 * A keyword after a selector, and the functions that permit it.
 * Ported from `packages/grafana-prometheus/src/rangeModifiers.ts` of the Prometheus plugin 13.2.5 of Grafana
 * (AGPL-3.0-only).
 */
internal enum class RangeModifier(
    val functions: Set<String>,
    val documentation: String,
) {
    ANCHORED(
        functions = setOf("rate", "increase", "delta", "changes", "resets"),
        documentation =
            "Uses the sample at or before the start of the range (within the lookback delta), or the first sample in " +
                "the range, and the last sample in the range. No extrapolation or interpolation is applied. " +
                NEEDED_FEATURE,
    ),
    SMOOTHED(
        functions = setOf("rate", "increase", "delta"),
        documentation =
            "Interpolates sample values at the range boundaries to account for irregular or missed scrapes. Requires " +
                "samples after the end of the range, so recent results may be underestimated. In recording and " +
                "alerting rules, use a rule group query_offset to allow those samples to arrive. " + NEEDED_FEATURE,
    ),
    ;

    val keyword: String = name.lowercase()
}
