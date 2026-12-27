package org.dr460nf1r3.dragoneye.core.logs.logql

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher

/**
 * Shows only the lines with this value, or all lines again if the query already has this filter. Null if the text is
 * not a query for the lines of one selector.
 * Ported from `src/datasource.ts` of the Loki plugin 13.2.5 of Grafana (AGPL-3.0-only).
 */
public fun filterFor(
    query: String,
    label: String,
    value: String,
    place: FilterPlace,
): String? {
    val filter = LabelMatcher(label, value)
    val open = LogPipeline.read(query)
    return if (open?.has(filter) == true) open.without(filter) else open?.with(filter, place)
}

/** Leaves out the lines with this value. The opposite filter goes away, because no line can match both. */
public fun filterOut(
    query: String,
    label: String,
    value: String,
    place: FilterPlace,
): String? {
    val rest = LogPipeline.read(query)?.without(LabelMatcher(label, value))
    return rest?.let(LogPipeline::read)?.with(LabelMatcher(label, value, LabelMatcher.Operation.NOT_EQUALS), place)
}
