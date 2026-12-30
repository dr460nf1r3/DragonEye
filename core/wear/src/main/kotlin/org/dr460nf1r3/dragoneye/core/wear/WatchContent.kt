package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.ACTIVE_STATES
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.activeBySeverity

/** More of them do not fit into the 100 KB of a data item in each language. */
internal const val MAX_ALERTS = 50

/** Only an ID of 16 characters for each of them. */
internal const val MAX_SUPPRESSED = 300

@Serializable
public data class WatchContent(
    /** How many alerts of each severity are active, the worst one first. A severity without an alert is missing. */
    val counts: Map<AlertSeverity, Int>,
    /** Null while the app lock of the phone is on, and after that until the phone reads the alerts again. */
    val details: Details?,
    /** How many alerts another alert or a time interval suppresses. */
    val suppressed: Int = 0,
) {
    @Serializable
    public data class Details(
        /** The active alerts and then the silenced ones, each with the worst and the newest first. */
        val alerts: List<WatchAlert>,
        /** How many alerts the phone has. It can be more than the [alerts]. */
        val total: Int,
        /** The suppressed ones, as far as the item has space for them. The watch must not say that they are over. */
        val suppressed: List<Fingerprint> = emptyList(),
    ) {
        internal val isComplete: Boolean get() = alerts.size == total
    }
}

internal val worstAlertFirst: Comparator<WatchAlert> =
    compareBy(WatchAlert::isSilenced, WatchAlert::severity).thenByDescending(WatchAlert::startedAt)

/** The list has no suppressed alert, because nobody can act on it. */
internal fun List<Alert>.forWatch(hosts: OwnHosts): WatchContent {
    val (listed, suppressed) = partition { it.state in ACTIVE_STATES || it.state == AlertState.SILENCED }
    val details =
        WatchContent.Details(
            alerts =
                listed
                    .asSequence()
                    .map { it.forWatch(hosts) }
                    .sortedWith(worstAlertFirst)
                    .take(MAX_ALERTS)
                    .toList(),
            total = listed.size,
            suppressed = suppressed.take(MAX_SUPPRESSED).map { it.fingerprint },
        )
    return WatchContent(counts = activeBySeverity(), details = details, suppressed = suppressed.size)
}
