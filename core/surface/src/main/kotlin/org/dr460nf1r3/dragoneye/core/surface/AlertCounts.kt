package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity

/** How many alerts of each severity are active, the worst one first. A severity without an alert is missing. */
@Serializable
public data class AlertCounts(
    val bySeverity: Map<AlertSeverity, Int>,
) {
    val total: Int get() = bySeverity.values.sum()
}
