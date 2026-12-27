package org.dr460nf1r3.dragoneye.data.alertmanager

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

@Serializable
internal data class AlertAnswer(
    private val fingerprint: String,
    private val labels: Map<String, String>,
    private val annotations: Map<String, String>,
    private val status: Status,
    private val receivers: List<ReceiverAnswer>,
    @Serializable(InstantSerializer::class)
    private val startsAt: Instant,
    @SerialName("generatorURL")
    private val generatorUrl: String? = null,
) {
    fun toAlert(): Alert =
        Alert(
            fingerprint = Fingerprint(fingerprint),
            labels = labels,
            annotations = annotations,
            state = status.toState(),
            receivers = receivers.map { it.name },
            startedAt = startsAt,
            silencedBy = status.silencedBy.map(::SilenceId),
            generatorUrl = generatorUrl?.ifBlank { null },
        )

    @Serializable
    data class Status(
        private val state: String,
        val silencedBy: List<String> = emptyList(),
        private val inhibitedBy: List<String> = emptyList(),
        private val mutedBy: List<String> = emptyList(),
    ) {
        fun toState(): AlertState =
            when {
                state == "active" -> AlertState.ACTIVE
                silencedBy.isNotEmpty() -> AlertState.SILENCED
                inhibitedBy.isNotEmpty() -> AlertState.INHIBITED
                mutedBy.isNotEmpty() -> AlertState.MUTED
                else -> AlertState.UNPROCESSED
            }
    }
}
