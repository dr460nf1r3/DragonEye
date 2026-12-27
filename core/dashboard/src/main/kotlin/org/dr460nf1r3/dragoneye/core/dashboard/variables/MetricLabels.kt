package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.LabelQueries
import org.dr460nf1r3.dragoneye.core.dashboard.model.METRIC_NAME
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.then

/**
 * The names of the labels of all metrics that have [text] in their name, for the query `label_names(text)`.
 * Ported from `packages/grafana-prometheus/src/metric_find_query.ts` of the Prometheus plugin 13.2.5 for
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal suspend fun LabelQueries.labelsOfMetricsWith(
    text: String,
    profile: Profile,
    source: String,
    range: TimeRange,
): Outcome<List<String>> =
    names(profile = profile, source = source, match = "{$METRIC_NAME=~\".*$text.*\"}", range = range)
        .then { Outcome.Success(it - METRIC_NAME) }
