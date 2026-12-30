package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.dr460nf1r3.dragoneye.core.model.StackError

/**
 * Why the charts do not show exactly what the user asked for. The [Unsupported.query] is the name that the dashboard
 * gives to the query.
 */
public sealed interface EventNotice {
    public data class Unsupported(
        val query: String,
    ) : EventNotice

    /** There can be older annotations, because the answer has as many as the query permits. */
    public data class Limited(
        val query: String,
        val limit: Int,
    ) : EventNotice

    /** The charts have more annotations than the user chose, because the app cannot put a filter into the query. */
    public data class Unfiltered(
        val query: String,
    ) : EventNotice

    public data class Failed(
        val query: String,
        val error: StackError,
    ) : EventNotice

    public data object AlertsIncomplete : EventNotice

    public data class AlertsFailed(
        val error: StackError,
    ) : EventNotice
}
