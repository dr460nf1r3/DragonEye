package org.dr460nf1r3.dragoneye.feature.alerts.summary

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** The [alerts] of the active [profile] that another feature knows. They can be older than the list of the server. */
@Immutable
data class SummarizedAlerts(
    val profile: ProfileId,
    val alerts: List<Alert>,
)
