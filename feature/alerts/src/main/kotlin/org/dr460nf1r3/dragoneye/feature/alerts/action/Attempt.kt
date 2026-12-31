package org.dr460nf1r3.dragoneye.feature.alerts.action

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.model.Profile

/** An action with the [profile] of the moment when the user started it, so a retry does not change it. */
internal data class Attempt(
    val profile: Profile,
    /** The alerts that the screen showed at the start. A new silence replaces them with the ones of the server. */
    val firing: List<Alert>,
    val action: AlertAction,
)
