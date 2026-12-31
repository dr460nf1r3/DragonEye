package org.dr460nf1r3.dragoneye.feature.alerts.action

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.PlacedSilence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceOrder
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

/** An action that makes a silence for each alert by itself, with the profiles and the alerts of its start. */
internal data class SelectedAction(
    val parts: List<Part>,
) {
    data class Part(
        val profile: Profile,
        val firing: List<Alert>,
        val action: AlertAction.NewSilence,
    )

    /** The [order] fails if the profile has no login. */
    data class Planned(
        val profile: Profile,
        val alert: Alert,
        val order: Outcome<SilenceOrder>,
    )

    /** What the server answered for one alert. */
    data class Placed(
        val silence: PlacedSilence,
        val alert: Alert,
    )

    data class Failed(
        val profile: Profile,
        val alert: Alert,
        val error: StackError,
    )
}
