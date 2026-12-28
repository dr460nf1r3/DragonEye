package org.dr460nf1r3.dragoneye.core.logs

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange

/** The logs of Loki. The `source` is the UID of a Loki data source of Grafana. */
public interface LogSource {
    /**
     * Each collection asks again, and one page ends the flow. It is a flow because a live tail gives its pages one by
     * one and has no end.
     */
    public fun lines(
        profile: Profile,
        query: LogQuery,
    ): Flow<Outcome<LogPage>>

    /** The names of the stream labels, in the order of the alphabet. A [selector] leaves out the other streams. */
    public suspend fun labelNames(
        profile: Profile,
        source: String,
        range: TimeRange,
        selector: String? = null,
    ): Outcome<List<String>>

    /** The values of a stream label, in the order of the alphabet. An unknown label has none and is not an error. */
    public suspend fun labelValues(
        profile: Profile,
        source: String,
        label: String,
        range: TimeRange,
        selector: String? = null,
    ): Outcome<List<String>>
}
