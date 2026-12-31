package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.ACTIVE_STATES
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.activeBySeverity
import java.time.Instant

/** More of them do not fit into the 100 KB of a data item in each language. */
internal const val MAX_ALERTS = 50

// The Data Layer takes 100 KB, and nobody says which one. The rest of an item has the names and times of its profile.
private const val ITEM_LIMIT = 100_000
private const val REST = 1_000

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
        @SerialName("suppressedIds")
        @Serializable(PackedFingerprints::class)
        val suppressed: List<Fingerprint> = emptyList(),
    ) {
        internal val isComplete: Boolean get() = alerts.size == total
    }
}

internal val worstAlertFirst: Comparator<WatchAlert> =
    worstFirst(WatchAlert::isSilenced, WatchAlert::severity, WatchAlert::startedAt)

private val worstOnPhoneFirst: Comparator<Alert> =
    worstFirst({ it.state == AlertState.SILENCED }, Alert::severity, Alert::startedAt)

private fun <T> worstFirst(
    isSilenced: (T) -> Boolean,
    severity: (T) -> AlertSeverity,
    startedAt: (T) -> Instant,
): Comparator<T> = compareBy(isSilenced, severity).thenByDescending(startedAt)

/** The list has no suppressed alert, because nobody can act on it. */
internal fun List<Alert>.forWatch(hosts: OwnHosts): WatchContent {
    val (listed, suppressed) = partition { it.state in ACTIVE_STATES || it.state == AlertState.SILENCED }
    val shown =
        listed
            .asSequence()
            .sortedWith(worstOnPhoneFirst)
            .take(MAX_ALERTS)
            .map { it.forWatch(hosts) }
            .toList()
    val details = WatchContent.Details(alerts = shown, total = listed.size)
    return WatchContent(
        counts = activeBySeverity(),
        details = details.withSuppressed(suppressed.map { it.fingerprint }),
        suppressed = suppressed.size,
    )
}

private fun WatchContent.Details.withSuppressed(all: List<Fingerprint>): WatchContent.Details {
    val used = WatchFormat.encode(WatchContent.Details.serializer(), this).size
    val space = PackedFingerprints.countIn(ITEM_LIMIT - REST - used)
    return copy(suppressed = all.filter { it.isValid }.take(space))
}
