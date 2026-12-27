package org.dr460nf1r3.dragoneye.feature.alerts.navigation

import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId

/** The ways from the alerts to the screens of other modules. */
data class AlertLinks(
    val onOpenSettings: () -> Unit = {},
    /** Signs in to the active profile. */
    val onSignIn: () -> Unit = {},
    val onOpenSilences: () -> Unit = {},
    val onOpenSilence: (SilenceId) -> Unit = {},
    /** Opens the form with the labels of the alert. */
    val onEditNewSilence: (Fingerprint) -> Unit = {},
    /** The history of one alert, or of all alerts for null. */
    val onOpenHistory: (Fingerprint?) -> Unit = {},
)
