package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Gets all alerts of a profile each time that a part of the app has read them, so nobody reads them again. */
public fun interface AlertObserver {
    public suspend fun onAlerts(
        profile: Profile,
        answer: Outcome<List<Alert>>,
    )
}
