package org.dr460nf1r3.dragoneye.wear.app.alerts

import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.isCurrentAt
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchContent
import org.dr460nf1r3.dragoneye.wear.app.action.PhoneEnd
import org.dr460nf1r3.dragoneye.wear.app.action.toEnd
import java.time.Instant

internal sealed interface AlertsState {
    /** The watch reads what it has. This takes less than a second. */
    data object Loading : AlertsState

    /** The phone wrote nothing for this watch. */
    data class Missing(
        val isRefreshing: Boolean = false,
        /** Why the last request gave none. */
        val problem: PhoneEnd? = null,
    ) : AlertsState

    data object UpdateWatch : AlertsState

    data object UpdatePhone : AlertsState

    data class Shown(
        val alerts: WatchAlerts,
        /** All profiles of the phone. */
        val profiles: List<WatchAlerts>,
        val now: Instant,
        val isRefreshing: Boolean = false,
        /** Why the last request for new data gave none. */
        val problem: PhoneEnd? = null,
    ) : AlertsState {
        /** Null if the phone read nothing yet, and after a sign-out, when the phone removes it. */
        val content: WatchContent? get() = alerts.content

        /** Why the data is not new. The last attempt of the watch counts more than the one of the phone. */
        val trouble: PhoneEnd? get() = problem ?: alerts.reading.problem?.toEnd()

        /** In an order that does not depend on the phone, for a list that does not jump. */
        val sortedProfiles: List<WatchAlerts> get() = profiles.sortedBy { it.profile.value }

        val isCurrent: Boolean get() = alerts.reading.isCurrentAt(now)
    }
}

/** Null if it ended, or if the app lock of the phone hides it. */
internal fun AlertsState.Shown.find(alert: Fingerprint): WatchAlert? {
    val details = content?.details ?: return null
    return details.alerts.find { it.fingerprint == alert }
}
