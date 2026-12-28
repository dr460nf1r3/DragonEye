package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Gets a starred dashboard with all its panels for the offline view, without a screen. */
public fun interface DashboardRefresh {
    /**
     * Queries the time range of the dashboard with the variables that the user chose last. A failure leaves what the
     * phone has. The error of a single panel is not a failure if another panel has a result.
     */
    public suspend fun refresh(
        profile: Profile,
        uid: String,
    ): Outcome<Unit>
}
