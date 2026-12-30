package org.dr460nf1r3.dragoneye.core.auth

public sealed interface StreamEvent {
    /** The server accepted the connection. */
    public data object Open : StreamEvent

    public data class Message(
        val text: String,
    ) : StreamEvent

    public data class Ended(
        val reason: StreamEnd,
    ) : StreamEvent
}
