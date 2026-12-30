package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.isCurrentAt
import java.time.Instant

/**
 * What the watch knows. Each surface takes its text from here, and only two cases are good news: [Empty] and, about an
 * alert, [Over].
 */
public sealed interface WatchState {
    /** The item of the profile. Null if there is none, or if the state is about an alert. */
    public val alerts: WatchAlerts? get() = null

    /** The active alerts, the worst severity first. Empty also if the watch does not know them. */
    public val counts: Map<AlertSeverity, Int> get() = emptyMap()

    /** The phone wrote nothing, for example because it has no profile or no app. */
    public data object Missing : WatchState

    public data object UpdateWatch : WatchState

    public data object UpdatePhone : WatchState

    /** The watch could not read what it has, and knows nothing from before. */
    public data object Unreadable : WatchState

    /** Nobody knows if there is an alert. The [problem] is null if the phone did not try yet. */
    public data class NotRead(
        override val alerts: WatchAlerts?,
        val problem: ReadProblem?,
    ) : WatchState

    /** The phone does not have the profile of the open alert any more. */
    public data object ProfileGone : WatchState

    /** The open alert can be there, but the item has only counts. */
    public data class Nameless(
        val isAppLocked: Boolean,
    ) : WatchState

    /** Another alert or a time interval suppresses the open alert, so it still exists. */
    public data object Suppressed : WatchState

    /** The open alert is not in a current and complete list. */
    public data object Over : WatchState

    /** The phone got an answer of the server at some time. */
    public sealed interface Known : WatchState {
        override val alerts: WatchAlerts
        public val last: Dated<WatchContent>
        override val counts: Map<AlertSeverity, Int> get() = last.value.counts
    }

    /** It was so at the time of the [last] answer. */
    public data class Old(
        override val alerts: WatchAlerts,
        override val last: Dated<WatchContent>,
        /** False if the watch cannot read its data now, so the phone can have newer data. */
        val isReadable: Boolean,
    ) : Known

    /** The item does not have all alerts, because it has a limit. Its counts are right. */
    public data class Incomplete(
        override val alerts: WatchAlerts,
        override val last: Dated<WatchContent>,
    ) : Known

    /** There is no active alert. */
    public data class Empty(
        override val alerts: WatchAlerts,
        override val last: Dated<WatchContent>,
    ) : Known

    public data class Active(
        override val alerts: WatchAlerts,
        override val last: Dated<WatchContent>,
    ) : Known
}

/** False if the watch does not know the alerts of now. */
public val WatchState.isCurrent: Boolean get() = this is WatchState.Known && this !is WatchState.Old

private val worstFirst: Comparator<WatchState> = compareBy(nullsLast()) { it.counts.keys.minOrNull() }

/**
 * The state of each profile, the one with the worst active alert first. The others keep an order that does not depend
 * on the phone, so a list does not jump. A missing or broken item has a state too, because it can have the worst alert.
 */
public fun PhoneData.statesOf(now: Instant): List<WatchState> =
    when (this) {
        is PhoneData.Alerts -> {
            val items = if (hasEachProfile) sortedProfiles else sortedProfiles + null
            items.map { it.stateAt(now, isReadable) }.sortedWith(worstFirst)
        }

        PhoneData.Missing -> {
            listOf(WatchState.Missing)
        }

        PhoneData.UpdateWatch -> {
            listOf(WatchState.UpdateWatch)
        }

        PhoneData.UpdatePhone -> {
            listOf(WatchState.UpdatePhone)
        }

        PhoneData.Unreadable -> {
            listOf(WatchState.Unreadable)
        }
    }

/** The state for the screen of an alert that [find] does not find. */
public fun PhoneData.stateWithout(
    target: PhoneTarget,
    now: Instant,
): WatchState {
    val states = statesOf(now)
    val state = states.find { it.alerts?.profile == target.profile } ?: states.find { it.alerts == null }
    return if (state is WatchState.Known) state.without(target.alert) else state ?: WatchState.ProfileGone
}

private fun WatchState.Known.without(alert: Fingerprint?): WatchState {
    val details = last.value.details
    return when {
        details == null -> {
            WatchState.Nameless(isAppLocked = alerts.isAppLocked == true)
        }

        this is WatchState.Old -> {
            this
        }

        alert in details.suppressed -> {
            WatchState.Suppressed
        }

        !details.isComplete || last.value.suppressed > details.suppressed.size -> {
            WatchState.Incomplete(alerts, last)
        }

        else -> {
            WatchState.Over
        }
    }
}

private fun WatchAlerts?.stateAt(
    now: Instant,
    isReadable: Boolean,
): WatchState {
    val reading = this?.reading
    val last = reading?.last
    return when {
        this != null && last != null -> knownAt(now = now, last = last, isReadable = isReadable)
        !isReadable -> WatchState.Unreadable
        else -> WatchState.NotRead(alerts = this, problem = reading?.problem)
    }
}

private fun WatchAlerts.knownAt(
    now: Instant,
    last: Dated<WatchContent>,
    isReadable: Boolean,
): WatchState.Known =
    when {
        !isReadable || !reading.isCurrentAt(now) -> WatchState.Old(this, last, isReadable)
        last.value.details?.isComplete == false -> WatchState.Incomplete(this, last)
        last.value.counts.isEmpty() -> WatchState.Empty(this, last)
        else -> WatchState.Active(this, last)
    }
