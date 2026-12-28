package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.FRESH_FOR
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.Reading
import java.time.Instant

/** What the watch knows about one profile. Each profile has a data item of its own. */
@Serializable
public data class WatchAlerts(
    val profile: ProfileId,
    /** Null while the app lock of the phone is on. */
    val name: String?,
    /** Whether the phone shows this profile. */
    val isActive: Boolean,
    /** A failure keeps the last content. Without any content, the problem says why. */
    val reading: Reading<WatchContent>,
    /** Why there is no name of an alert. Null if the app of the phone is too old to say it. */
    val isAppLocked: Boolean? = null,
) {
    /** Null if the phone has never got an answer. */
    public val content: WatchContent?
        get() = reading.last?.value

    /** When the content becomes stale by itself. Null if it is missing or stale already. */
    public val currentUntil: Instant?
        get() = reading.last?.takeIf { reading.problem == null }?.let { it.readAt + FRESH_FOR }

    public fun toBytes(): ByteArray = WatchFormat.encode(serializer(), this)

    public companion object {
        /** Null for the content of another version. */
        public fun decode(bytes: ByteArray): WatchAlerts? =
            (WatchFormat.decode(serializer(), bytes) as? Decoded.Content)?.value
    }
}
