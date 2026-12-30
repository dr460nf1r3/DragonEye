package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Opens a WebSocket with the token or the password of the user. The caller never sees it. */
public interface AuthenticatedStream {
    /**
     * Each collection opens a connection, and its end closes the connection. The last event is a [StreamEvent.Ended],
     * also when the user signs out or another one signs in. A message that the caller did not read yet stops the
     * connection, so a slow caller slows the server and needs no memory. The [request] is a GET without a body.
     */
    public fun open(
        profile: Profile,
        request: ApiRequest,
    ): Flow<StreamEvent>
}
