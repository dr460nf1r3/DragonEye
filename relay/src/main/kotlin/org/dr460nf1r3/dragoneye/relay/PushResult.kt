package org.dr460nf1r3.dragoneye.relay

import java.time.Duration

/** What the answer of a push service means for the message and its device. */
sealed interface PushResult {
    data object Delivered : PushResult

    /** The endpoint does not exist any more, and never will again. */
    data object Gone : PushResult

    /** The service can take the message later. The time is null if the service did not name one. */
    data class Later(
        val after: Duration?,
    ) : PushResult

    /** The same message would fail again. Without a [status] the relay did not send it. */
    data class Refused(
        val status: Int?,
    ) : PushResult
}
