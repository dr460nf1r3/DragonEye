package org.dr460nf1r3.dragoneye.core.auth.http

import org.dr460nf1r3.dragoneye.core.auth.StreamEvent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import java.io.IOException

/** What the thread of a WebSocket gives to the caller. */
internal sealed interface Frame {
    data class Event(
        val event: StreamEvent,
    ) : Frame

    data class End(
        val result: Outcome<SocketEnd>,
    ) : Frame

    data class Broken(
        val exception: IOException,
    ) : Frame
}
