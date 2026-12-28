package org.dr460nf1r3.dragoneye.feature.alerts.navigation

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks

/** The ways from the alerts to the screens of other modules. */
data class AlertLinks(
    val common: CommonLinks = CommonLinks(),
    val onOpenSilences: () -> Unit = {},
    val onOpenSilence: (SilenceId) -> Unit = {},
    /** Opens the form with the labels of the alert. */
    val onEditNewSilence: (Fingerprint) -> Unit = {},
    /** The history of one alert, or of all alerts for null. */
    val onOpenHistory: (Fingerprint?) -> Unit = {},
    /** Opens the rule that made the alert. */
    val onOpenRule: (Alert) -> Unit = {},
    /** Opens the log lines of what the alert is about. */
    val onShowLogs: (Alert) -> Unit = {},
)
