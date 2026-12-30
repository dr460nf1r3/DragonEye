package org.dr460nf1r3.dragoneye.core.logs

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Instant

/** The logs of Loki. The `source` is the UID of a Loki data source of Grafana. */
public interface LogSource {
    /** Each collection asks again, and one page ends the flow. */
    public fun lines(
        profile: Profile,
        query: LogQuery,
    ): Flow<Outcome<LogPage>>

    /**
     * Gives the lines that arrive from now on, and some that the server already has [since] a time, which is in the
     * range. The server does not promise that these are complete, so ask with [lines] first. Each collection opens a
     * tail, and its end closes the tail. The next lines wait until the caller has read the ones before.
     */
    public fun tail(
        profile: Profile,
        source: String,
        expression: String,
        since: Instant,
    ): Flow<LogTail>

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
