package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import java.security.MessageDigest

/** The same for each notification of one alert group. It is a hash, because the app stores it without encryption. */
@JvmInline
@Serializable
public value class NotificationKey(
    public val value: String,
) {
    internal companion object {
        fun forLabels(labels: Map<String, String>): NotificationKey {
            val text = labels.toSortedMap().map { (name, value) -> LabelMatcher(name = name, value = value) }
            return NotificationKey(
                MessageDigest.getInstance("SHA-256").digest("$text".encodeToByteArray()).toHexString(),
            )
        }
    }
}
