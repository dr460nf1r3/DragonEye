package org.dr460nf1r3.dragoneye.data.alertmanager

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup

@Serializable
internal data class GroupAnswer(
    private val labels: Map<String, String>,
    private val receiver: ReceiverAnswer,
    private val alerts: List<AlertAnswer>,
) {
    fun toGroup(): AlertGroup = AlertGroup(labels, receiver.name, alerts.map { it.toAlert() })
}
