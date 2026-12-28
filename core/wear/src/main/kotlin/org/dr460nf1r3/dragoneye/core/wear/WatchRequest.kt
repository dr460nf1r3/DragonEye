package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** How long the watch offers the undo of a [WatchRequest.Act] after the answer [WatchAnswer.Silenced]. */
public val UNDO_FOR: Duration = 10.seconds

/** What the watch wants from the phone. */
@Serializable
public sealed interface WatchRequest {
    /** Reads the alerts of the [profile] again. The phone then writes a new data item. Null means each profile. */
    @Serializable
    @SerialName("refresh")
    public data class Refresh(
        val profile: ProfileId? = null,
        /** The ID of an [Act] without an answer. The phone waits for its end, or never starts it after this. */
        val after: String? = null,
    ) : WatchRequest

    /** Changes the [alert] at once. The answer comes after the change. */
    @Serializable
    @SerialName("act")
    public data class Act(
        /** A new random name for each action, which [Undo] needs. The phone does nothing for one that it knows. */
        val id: String,
        val profile: ProfileId,
        val alert: Fingerprint,
        val action: NotificationAction,
        val lock: WatchLock,
        /** The time of the touch. The phone refuses a message without it or with a time far from its own. */
        @Serializable(InstantSerializer::class) val sentAt: Instant? = null,
    ) : WatchRequest

    /** Ends the silence that the [Act] with this [id] made. The phone tries it one time. */
    @Serializable
    @SerialName("undo")
    public data class Undo(
        val id: String,
        val lock: WatchLock,
    ) : WatchRequest

    public fun toBytes(): ByteArray = WatchFormat.encode(serializer(), this)
}
