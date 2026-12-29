package org.dr460nf1r3.dragoneye.wear.app.alerts

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.core.wear.stateOf
import org.dr460nf1r3.dragoneye.wear.app.action.PhoneEnd
import java.time.Instant

internal sealed interface AlertsState {
    /** The watch reads what it has. This takes less than a second. */
    data object Loading : AlertsState

    data class Shown(
        val data: PhoneData,
        val now: Instant,
        /** Null for the active profile of the phone. */
        val choice: ProfileId? = null,
        val isRefreshing: Boolean = false,
        /** Why the last request for new data gave none. */
        val problem: PhoneEnd? = null,
    ) : AlertsState {
        val state: WatchState get() = data.stateOf(choice, now)

        /** The shown one, or null if the watch does not have it. */
        val profile: ProfileId? get() = state.alerts?.profile

        /** In an order that does not depend on the phone, for a list that does not jump. */
        val sortedProfiles: List<WatchAlerts>
            get() = (data as? PhoneData.Alerts)?.profiles.orEmpty().sortedBy { it.profile.value }
    }
}
