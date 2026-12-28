package org.dr460nf1r3.dragoneye.core.logs.logql

/**
 * Adds the [filters] of a dashboard to each selector of the [query]. If a parser gives the labels, the filter is behind
 * it. Null if a part of the query would stay without a filter, because the app cannot read it or because Loki does not
 * have such a filter there.
 * Ported from `src/modifyQuery.ts` of the Loki plugin 13.2.5 of Grafana (AGPL-3.0-only).
 */
public fun withFilters(
    query: String,
    filters: List<LogqlFilter>,
): String? =
    filters.fold<_, String?>(query) { text, filter ->
        text
            ?.takeIf { filter.isValid }
            ?.let(LogPipeline::readAll)
            ?.let { withFilter(query = text, pipelines = it, filter = filter, others = filters) }
    }

private fun withFilter(
    query: String,
    pipelines: List<LogPipeline>,
    filter: LogqlFilter,
    others: List<LogqlFilter>,
): String? {
    val isOfStreams = pipelines.any { !it.hasMatchers || it.hasMatcherFor(filter.label) }
    return pipelines.asReversed().fold<_, String?>(query) { text, pipeline ->
        val place = if (isOfStreams || !pipeline.hasParser) FilterPlace.SELECTOR else FilterPlace.PIPELINE
        text?.let { pipeline.addTo(text = it, filter = filter, place = place, others = others) }
    }
}
