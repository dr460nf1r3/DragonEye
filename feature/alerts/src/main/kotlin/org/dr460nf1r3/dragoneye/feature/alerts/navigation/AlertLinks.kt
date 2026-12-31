package org.dr460nf1r3.dragoneye.feature.alerts.navigation

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks

/** The ways from the alerts to the screens of other modules. */
data class AlertLinks(
    val common: CommonLinks = CommonLinks(),
    /** Makes the profile the active one, because the alert and all that opens from it need its login. */
    val onOpenAlert: (ProfileId, Fingerprint) -> Unit = { _, _ -> },
    /** Opens the page of a profile, for example for its login. */
    val onOpenProfile: (ProfileId) -> Unit = {},
    val onOpenSilences: () -> Unit = {},
    val onOpenSilence: (SilenceId) -> Unit = {},
    /** Opens the form with the labels of the alert, also for a profile that is not the active one. */
    val onEditNewSilence: (ProfileId, Fingerprint) -> Unit = { _, _ -> },
    /** The history of one alert, or of all alerts for null. */
    val onOpenHistory: (Fingerprint?) -> Unit = {},
    /** Opens the rule that made the alert. */
    val onOpenRule: (Alert) -> Unit = {},
    /** Opens the log lines of what the alert is about. */
    val onShowLogs: (Alert) -> Unit = {},
)
