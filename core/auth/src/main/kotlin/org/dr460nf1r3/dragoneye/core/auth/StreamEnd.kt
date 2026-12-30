package org.dr460nf1r3.dragoneye.core.auth

import org.dr460nf1r3.dragoneye.core.model.StackError

/** Why a stream has no more messages. */
public sealed interface StreamEnd {
    /** The server answered as to a normal request, with a status that [ApiResponse] can have. */
    public data class Refused(
        val response: ApiResponse,
    ) : StreamEnd

    /** The server closed the connection, with a code of RFC 6455 and its own text. */
    public data class Closed(
        val code: Int,
        val reason: String,
    ) : StreamEnd

    public data class Failed(
        val error: StackError,
    ) : StreamEnd
}
