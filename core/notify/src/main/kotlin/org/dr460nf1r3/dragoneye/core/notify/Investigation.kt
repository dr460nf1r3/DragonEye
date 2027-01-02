package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Duration
import java.time.Instant

/** The work of the assistant for one alert group. */
@Serializable
public data class Investigation(
    /** The alerts of the group at the start, the worst one first. The list is never empty. */
    val alerts: List<Alert>,
    /** When the app put the work into the queue. */
    @Serializable(InstantSerializer::class)
    val queuedAt: Instant,
    val state: InvestigationState = InvestigationState.Waiting,
    /** The chat in which the user can go on. Null before the start. The store of the chats does not have to have it. */
    val chat: String? = null,
) {
    public companion object {
        /** An attempt that runs for longer has no result any more. */
        public val TIME_LIMIT: Duration = Duration.ofMinutes(3)
    }
}
