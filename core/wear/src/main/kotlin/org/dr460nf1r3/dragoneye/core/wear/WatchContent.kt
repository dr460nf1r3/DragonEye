package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.ACTIVE_STATES
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.activeBySeverity

/** More of them do not fit into the 100 KB of a data item in each language. */
internal const val MAX_ALERTS = 50

@Serializable
public data class WatchContent(
    /** How many alerts of each severity are active, the worst one first. A severity without an alert is missing. */
    val counts: Map<AlertSeverity, Int>,
    /** Null while the app lock of the phone is on, and after that until the phone reads the alerts again. */
    val details: Details?,
) {
    @Serializable
    public data class Details(
        /** The active alerts and then the silenced ones, each with the worst and the newest first. */
        val alerts: List<WatchAlert>,
        /** How many alerts the phone has. It can be more than the [alerts]. */
        val total: Int,
    )
}

private val worstFirst =
    compareBy(WatchAlert::isSilenced, WatchAlert::severity).thenByDescending(WatchAlert::startedAt)

/** Without the alerts that another alert or a time interval suppresses, because nobody can act on them. */
internal fun List<Alert>.forWatch(hosts: OwnHosts): WatchContent {
    val shown = filter { it.state in ACTIVE_STATES || it.state == AlertState.SILENCED }.map { it.forWatch(hosts) }
    val details = WatchContent.Details(shown.sortedWith(worstFirst).take(MAX_ALERTS), total = shown.size)
    return WatchContent(counts = activeBySeverity(), details = details)
}
