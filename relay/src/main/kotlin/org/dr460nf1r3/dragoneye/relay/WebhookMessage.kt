package org.dr460nf1r3.dragoneye.relay

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/** The body of the Alertmanager webhook, version 4. The relay does not read the fields of the group. */
@Serializable
data class WebhookMessage(
    val alerts: List<Alert>,
) {
    @Serializable
    data class Alert(
        val status: Status,
        val labels: Map<String, String>,
        val annotations: Map<String, String> = emptyMap(),
        @Serializable(InstantSerializer::class)
        val startsAt: Instant,
        /** Only has a meaning for a resolved alert. */
        @Serializable(InstantSerializer::class)
        val endsAt: Instant,
        @SerialName("generatorURL")
        val generatorUrl: String = "",
        val fingerprint: String,
    )

    @Serializable
    enum class Status {
        @SerialName("firing")
        FIRING,

        @SerialName("resolved")
        RESOLVED,
    }
}
