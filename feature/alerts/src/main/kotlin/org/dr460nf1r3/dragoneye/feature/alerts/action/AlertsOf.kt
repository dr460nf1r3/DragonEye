package org.dr460nf1r3.dragoneye.feature.alerts.action

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** Alerts of one profile, for example the ones that the user selected. */
internal data class AlertsOf(
    val profile: ProfileId,
    val alerts: List<Alert>,
)
