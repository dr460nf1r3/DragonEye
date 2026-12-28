package org.dr460nf1r3.dragoneye.relay

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/** An alert in the list of the API v2 of Alertmanager, which has only the alerts that did not end. */
@Serializable
internal data class FiringAlert(
    private val fingerprint: String,
    @SerialName("generatorURL")
    private val source: String = "",
    @Serializable(InstantSerializer::class)
    private val startsAt: Instant,
    private val annotations: Map<String, String>,
    private val labels: Map<String, String>,
) {
    fun toAlert(): WebhookMessage.Alert =
        WebhookMessage.Alert(
            status = WebhookMessage.Status.FIRING,
            labels = labels,
            annotations = annotations,
            startsAt = startsAt,
            endsAt = Instant.EPOCH,
            generatorUrl = source,
            fingerprint = fingerprint,
        )
}
