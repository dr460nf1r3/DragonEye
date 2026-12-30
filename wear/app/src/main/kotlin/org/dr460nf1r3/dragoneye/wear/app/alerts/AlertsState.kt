package org.dr460nf1r3.dragoneye.wear.app.alerts

import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.core.wear.statesOf
import org.dr460nf1r3.dragoneye.wear.app.action.PhoneEnd
import java.time.Instant

internal sealed interface AlertsState {
    /** The watch reads what it has. This takes less than a second. */
    data object Loading : AlertsState

    data class Shown(
        val data: PhoneData,
        val now: Instant,
        val isRefreshing: Boolean = false,
        /** Why the last request for new data gave none. It is not about one of several [groups]. */
        val problem: PhoneEnd? = null,
    ) : AlertsState {
        /** One for each profile, the worst first. There is at least one. */
        val groups: List<WatchState> = data.statesOf(now)

        /** Without the same version, the phone cannot answer. */
        val isRefreshable: Boolean get() = data != PhoneData.UpdateWatch && data != PhoneData.UpdatePhone
    }
}
