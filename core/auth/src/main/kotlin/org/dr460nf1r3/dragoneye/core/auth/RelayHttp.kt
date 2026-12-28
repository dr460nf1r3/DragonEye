package org.dr460nf1r3.dragoneye.core.auth

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Sends a request to the relay of a profile, with the token of the relay and never with the login of Grafana. */
public interface RelayHttp {
    /**
     * Gives the same answers as [AuthenticatedHttp]. A profile without a relay gives `NotFound`. A token that is
     * missing or that the relay refuses gives `Forbidden`, because a new login does not help.
     */
    public suspend fun send(
        profile: Profile,
        request: ApiRequest,
    ): Outcome<ApiResponse>
}
