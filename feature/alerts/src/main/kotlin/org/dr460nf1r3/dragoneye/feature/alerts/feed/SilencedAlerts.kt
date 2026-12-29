package org.dr460nf1r3.dragoneye.feature.alerts.feed

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.StackError

internal data class SilencedAlerts(
    val alerts: List<Alert>,
    val silences: Map<SilenceId, Silence>,
    /** Why the [silences] are not from the server. */
    val problem: StackError? = null,
)
