package org.dr460nf1r3.dragoneye.core.query

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange

/**
 * The names that the Prometheus of a profile knows. The variables of a dashboard have `SourceVariables`, which gives
 * all values. These calls give at most [LIMIT] names, because a metric can have more values than a phone can load.
 */
public interface PromqlCatalog {
    /** The metrics with the [search] text in their name, or all of them if it is empty. */
    public suspend fun metrics(
        profile: Profile,
        range: TimeRange,
        search: String,
    ): Outcome<List<String>>

    /** The labels of the series that the [selector] selects, or of all series. */
    public suspend fun labelNames(
        profile: Profile,
        range: TimeRange,
        selector: String?,
    ): Outcome<List<String>>

    public suspend fun labelValues(
        profile: Profile,
        range: TimeRange,
        label: String,
        selector: String?,
    ): Outcome<List<String>>

    /** The type and the description of the metrics, by the name of the metric. */
    public suspend fun metadata(profile: Profile): Outcome<Map<String, MetricMetadata>>

    public companion object {
        /** Grafana has the same limit in its editor. */
        public const val LIMIT: Int = 1000
    }
}
