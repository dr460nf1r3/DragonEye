package org.dr460nf1r3.dragoneye.core.alerts

/** Alerts with the same values for the names of the [labels]. */
public data class AlertGroup(
    val labels: Map<String, String>,
    /** Null for a group that the app made itself. */
    val receiver: String?,
    val alerts: List<Alert>,
)

/** The worst alert and then the newest one is first, in the list of groups and in each group. */
public fun List<Alert>.groupedBy(names: List<String>): List<AlertGroup> {
    val worstFirst = compareBy(Alert::severity).thenByDescending(Alert::startedAt)
    return groupBy { alert -> alert.labels.filterKeys(names::contains) }
        .map { (labels, alerts) -> AlertGroup(labels, receiver = null, alerts.sortedWith(worstFirst)) }
        .sortedWith { one, other -> worstFirst.compare(one.alerts.first(), other.alerts.first()) }
}
