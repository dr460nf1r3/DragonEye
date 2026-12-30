package org.dr460nf1r3.dragoneye.core.logs

import org.dr460nf1r3.dragoneye.core.model.StackError

/** Why a live tail has no more lines. */
public sealed interface TailEnd {
    /** The server permits each tail only for some time, and the next one can follow at once. */
    public data object TimeIsUp : TailEnd

    /** The server permits only some tails at the same time. */
    public data object TooManyTails : TailEnd

    /** Something between the app and the server does not forward WebSockets. */
    public data object NoWebSocket : TailEnd

    public data class Failed(
        val error: StackError,
    ) : TailEnd
}
