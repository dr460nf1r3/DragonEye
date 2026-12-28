package org.dr460nf1r3.dragoneye.core.dashboard.model

import org.dr460nf1r3.dragoneye.core.model.StackError

/** Why the charts show less than Grafana. The [Unsupported.query] is the name that the dashboard gives to the query. */
public sealed interface EventNotice {
    public data class Unsupported(
        val query: String,
    ) : EventNotice

    /** There can be older annotations, because the answer has as many as the query permits. */
    public data class Limited(
        val query: String,
        val limit: Int,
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
