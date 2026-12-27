package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Instant

/** The queries that give the options of a variable. The `source` is the UID of a Prometheus data source. */
public interface LabelQueries {
    public suspend fun names(
        profile: Profile,
        source: String,
        match: String?,
        range: TimeRange,
    ): Outcome<List<String>>

    public suspend fun values(
        profile: Profile,
        source: String,
        label: String,
        match: String?,
        range: TimeRange,
    ): Outcome<List<String>>

    /** The names of the metrics that match the regular expression [pattern]. */
    public suspend fun metrics(
        profile: Profile,
        source: String,
        pattern: String,
        range: TimeRange,
    ): Outcome<List<String>>

    /** The series with samples in the [range] as text, for example `up{job="node"}`. */
    public suspend fun series(
        profile: Profile,
        source: String,
        match: String,
        range: TimeRange,
    ): Outcome<List<String>>

    /** The samples of an instant query as text, in the form that `query_result()` of Grafana has. */
    public suspend fun result(
        profile: Profile,
        source: String,
        expression: String,
        at: Instant,
    ): Outcome<List<String>>
}
