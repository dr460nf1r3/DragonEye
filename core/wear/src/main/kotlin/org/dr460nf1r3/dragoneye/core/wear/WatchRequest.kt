package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** How long the watch offers the undo of an [WatchRequest.Act]. */
public val UNDO_FOR: Duration = 10.seconds

/** What the watch wants from the phone. */
@Serializable
public sealed interface WatchRequest {
    /** Reads the alerts of the [profile] again. The phone then writes a new data item. */
    @Serializable
    @SerialName("refresh")
    public data class Refresh(
        val profile: ProfileId,
    ) : WatchRequest

    /**
     * Changes the [alert] after the time for the undo. The answer comes after the change, so the watch waits for it
     * longer than [UNDO_FOR].
     */
    @Serializable
    @SerialName("act")
    public data class Act(
        /** A new random name for each action, which [Undo] needs. */
        val id: String,
        val profile: ProfileId,
        val alert: Fingerprint,
        val action: NotificationAction,
        val lock: WatchLock,
    ) : WatchRequest

    /** Stops the [Act] with this [id], which then ends with [WatchAnswer.TakenBack]. */
    @Serializable
    @SerialName("undo")
    public data class Undo(
        val id: String,
    ) : WatchRequest

    public fun toBytes(): ByteArray = WatchFormat.encode(serializer(), this)
}
