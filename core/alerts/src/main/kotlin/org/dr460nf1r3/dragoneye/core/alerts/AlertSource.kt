package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Reads the Alertmanager of a profile. Without a data source for it, each call gives `NotFound`. */
public interface AlertSource {
    /** All alerts that fire, also the suppressed ones. */
    public suspend fun alerts(profile: Profile): Outcome<List<Alert>>

    /** The groups of the notifications, as the routes of Alertmanager make them. An alert can be in more than one. */
    public suspend fun groups(profile: Profile): Outcome<List<AlertGroup>>

    public suspend fun receivers(profile: Profile): Outcome<List<String>>

    public suspend fun status(profile: Profile): Outcome<AlertmanagerStatus>
}
