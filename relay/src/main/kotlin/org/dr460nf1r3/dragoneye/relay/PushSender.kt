package org.dr460nf1r3.dragoneye.relay

import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import org.dr460nf1r3.dragoneye.core.notify.PushWay

/** Sends one message to one push service, one time. [AlertFanOut] decides what happens after a failure. */
interface PushSender {
    val way: PushWay

    suspend fun send(
        endpoint: PushEndpoint,
        message: PushMessage,
    ): PushResult
}
