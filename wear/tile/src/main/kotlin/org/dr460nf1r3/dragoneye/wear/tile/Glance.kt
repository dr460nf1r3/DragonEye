package org.dr460nf1r3.dragoneye.wear.tile

import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.core.wear.stateOf
import java.time.Instant

/** What the user can read in a second. The tile and the complication show the same. */
internal data class Glance(
    val state: WatchState,
    /** Null if the watch has only one profile, or if the app lock hides the name. */
    val profile: String? = null,
    /** Null if the state only changes with new data. */
    val next: Next? = null,
) {
    /** The system changes to it by itself, because the app does not run then. */
    data class Next(
        val from: Instant,
        val state: WatchState,
    )
}

internal fun PhoneData.toGlance(now: Instant): Glance {
    val state = stateOf(choice = null, now)
    val isOnly = (this as? PhoneData.Alerts)?.isOnlyProfile ?: true
    val end = state.alerts?.currentUntil?.takeIf { it > now }
    return Glance(
        state = state,
        profile = state.alerts?.name.takeUnless { isOnly },
        next = end?.let { Glance.Next(it, stateOf(choice = null, it)) },
    )
}

/** Null without details, or if no alert is active. */
internal val WatchState.Known.worst: WatchAlert?
    get() = last.value.details?.run { alerts.find { !it.isSilenced } }
