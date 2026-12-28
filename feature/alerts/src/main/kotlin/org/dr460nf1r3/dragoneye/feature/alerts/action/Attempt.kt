package org.dr460nf1r3.dragoneye.feature.alerts.action

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.model.Profile

/** An action with the [profile] and the alerts of the moment when the user started it, so a retry changes neither. */
internal data class Attempt(
    val profile: Profile,
    val firing: List<Alert>,
    val action: AlertAction,
)
