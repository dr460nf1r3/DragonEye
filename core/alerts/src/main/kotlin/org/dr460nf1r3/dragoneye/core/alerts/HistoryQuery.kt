package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.TimeRange

/** Finds the occurrences that fired at some time in the [range]. This is the body of a request to the relay. */
@Serializable
public data class HistoryQuery(
    val range: TimeRange,
    /** An occurrence must match all of them. */
    val matchers: List<LabelMatcher> = emptyList(),
    /** Only the occurrences of one alert. */
    val fingerprint: Fingerprint? = null,
    /** The [HistoryPage.next] of the page before. */
    val before: Long? = null,
    val limit: Int = DEFAULT_LIMIT,
) {
    public companion object {
        /** The relay answers a `POST` with this query with a [HistoryPage]. */
        public const val PATH: String = "/api/v1/history/query"
        public const val DEFAULT_LIMIT: Int = 100
        public const val MAX_LIMIT: Int = 500
    }
}
