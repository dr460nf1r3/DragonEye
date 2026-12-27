package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint

/**
 * What the relay sends to a phone. It wakes the app, which then reads the alerts from Alertmanager with its own login.
 * It must never have a label, an address or a secret, because FCM can read it.
 */
@Serializable
public data class PushMessage(
    val device: DeviceId,
    val firing: List<Fingerprint>,
    val resolved: List<Fingerprint>,
    /** False if there are more alerts than the message can name. */
    val isComplete: Boolean = true,
) {
    /** An alert that ended is not a part of it, because it can only leave a notification. */
    internal val scope: RefreshScope
        get() =
            if (isComplete) RefreshScope.Alerts(firing.toSet()) else RefreshScope.Everything(isAnnounced = true)

    public fun toJson(): String = JSON.encodeToString(this)

    public companion object {
        /** The key of the message in the data of FCM. */
        public const val DATA_KEY: String = "message"

        /** A push service accepts 4096 bytes with the encryption. A fingerprint needs 19 bytes. */
        public const val MAX_ALERTS: Int = 100
        private val JSON = Json { ignoreUnknownKeys = true }

        public fun naming(
            device: DeviceId,
            firing: List<Fingerprint>,
            resolved: List<Fingerprint>,
        ): PushMessage {
            val named = firing.take(MAX_ALERTS)
            return PushMessage(
                device = device,
                firing = named,
                resolved = resolved.take(MAX_ALERTS - named.size),
                isComplete = firing.size + resolved.size <= MAX_ALERTS,
            )
        }

        /** Null if the text is not a message of the relay. */
        public fun parse(text: String): PushMessage? =
            try {
                JSON.decodeFromString<PushMessage>(text)
            } catch (_: IllegalArgumentException) {
                null
            }
    }
}
