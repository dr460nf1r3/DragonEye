package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.StackError

/**
 * Why the charts do not show exactly what the user asked for. The [Unsupported.query] is the name that the dashboard
 * gives to the query.
 */
public sealed interface EventNotice {
    /** Says something about the events that are there, so the offline view of them needs it too. */
    @Serializable
    public sealed interface Kept : EventNotice

    @Serializable
    public data class Unsupported(
        val query: String,
    ) : Kept

    /** There can be older annotations, because the answer has as many as the query permits. */
    @Serializable
    public data class Limited(
        val query: String,
        val limit: Int,
    ) : Kept

    /** The charts have more annotations than the user chose, because the app cannot put a filter into the query. */
    @Serializable
    public data class Unfiltered(
        val query: String,
    ) : Kept

    public data class Failed(
        val query: String,
        val error: StackError,
    ) : EventNotice

    @Serializable
    public data object AlertsIncomplete : Kept

    public data class AlertsFailed(
        val error: StackError,
    ) : EventNotice
}
