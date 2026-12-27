package org.dr460nf1r3.dragoneye.core.auth

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Sends a request with the access token of the user. The caller never sees the token. */
public interface AuthenticatedHttp {
    /** A status that [ApiResponse] does not have becomes a failure. The call does not follow a redirect. */
    public suspend fun send(
        profile: Profile,
        request: ApiRequest,
    ): Outcome<ApiResponse>
}
