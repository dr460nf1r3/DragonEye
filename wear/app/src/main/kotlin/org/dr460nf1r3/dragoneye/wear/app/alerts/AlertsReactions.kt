package org.dr460nf1r3.dragoneye.wear.app.alerts

import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget

/** What the user can do in the list of the alerts and in one of them. */
internal data class AlertsReactions(
    val onAlert: (PhoneTarget) -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onAct: (NotificationAction) -> Unit = {},
    val onPhone: (PhoneTarget) -> Unit = {},
)
