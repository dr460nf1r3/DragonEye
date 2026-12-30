package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import java.time.Instant

/** All profiles together, for a surface that has no space for each of them. */
public data class WatchOverview(
    /** From [statesOf], so there is at least one. */
    val states: List<WatchState>,
) {
    private val known = states.filterIsInstance<WatchState.Known>()

    /** The active alerts of all profiles, the worst severity first. */
    val counts: Map<AlertSeverity, Int> =
        AlertSeverity.entries
            .associateWith { severity -> states.sumOf { state -> state.counts[severity] ?: 0 } }
            .filterValues { it > 0 }

    /** Why the [counts] can be wrong: the first profile whose alerts of now the watch does not know. */
    val doubt: WatchState? = states.find { !it.isCurrent }

    /** What the watch says without [counts]. It is only good news if it is good news for each profile. */
    val state: WatchState = doubt ?: states.find { it !is WatchState.Empty } ?: states.first()

    /** There are [counts], and none of them is from current data. */
    val isOld: Boolean = counts.isNotEmpty() && states.all { !it.isCurrent || it.counts.isEmpty() }

    /** Null without the names, or if no alert is active. */
    val worst: WatchAlert? =
        known
            .flatMap { state -> state.activeAlerts }
            .minWithOrNull(worstAlertFirst)

    /** The time of the oldest answer, because the others are at least as new. Null if there is none. */
    val readAt: Instant? = known.minOfOrNull { it.last.readAt }

    /** When the data of a profile becomes old by itself, the next time first. */
    internal val ends: List<Instant> = known.mapNotNullTo(sortedSetOf()) { it.alerts.currentUntil }.toList()
}

private val WatchState.Known.activeAlerts: List<WatchAlert>
    get() =
        last.value.details
            ?.run { alerts.filterNot { it.isSilenced } }
            .orEmpty()

public fun PhoneData.overviewAt(now: Instant): WatchOverview = WatchOverview(statesOf(now))

/** The next times at which [overviewAt] changes without new data. */
public fun PhoneData.changesAfter(now: Instant): List<Instant> = overviewAt(now).ends.filter { it > now }
