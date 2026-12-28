package org.dr460nf1r3.dragoneye.wear.app.alerts

import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction

/** What the user can do in the list of the alerts and in one of them. */
internal data class AlertsReactions(
    val onAlert: (Fingerprint) -> Unit = {},
    val onProfiles: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onAct: (NotificationAction) -> Unit = {},
    val onPhone: () -> Unit = {},
)
