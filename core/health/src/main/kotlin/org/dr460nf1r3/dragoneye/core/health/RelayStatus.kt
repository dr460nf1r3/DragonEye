package org.dr460nf1r3.dragoneye.core.health

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/**
 * The answer of the relay to `GET` [PATH], which needs the access token. The app and the relay both use this type. They
 * can have different versions, so a new property needs a default value.
 */
@Serializable
public data class RelayStatus(
    val version: String,
    @Serializable(InstantSerializer::class)
    val startedAt: Instant,
    /** The last webhook with the correct secret. Null if there was none since the start. */
    @Serializable(InstantSerializer::class)
    val lastWebhookAt: Instant? = null,
    /** Null if the relay cannot register devices, which it learns with the push. */
    val devices: Int? = null,
) {
    public companion object {
        public const val PATH: String = "/api/v1/status"
    }
}
