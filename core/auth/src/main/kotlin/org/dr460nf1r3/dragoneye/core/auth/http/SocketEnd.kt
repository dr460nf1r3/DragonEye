package org.dr460nf1r3.dragoneye.core.auth.http

/** How a server ended a WebSocket. */
internal sealed interface SocketEnd {
    /** The connection never opened, because the server sent an [answer] to the request. */
    data class Refused(
        val answer: Answer,
    ) : SocketEnd

    data class Closed(
        val code: Int,
        val reason: String,
    ) : SocketEnd
}
