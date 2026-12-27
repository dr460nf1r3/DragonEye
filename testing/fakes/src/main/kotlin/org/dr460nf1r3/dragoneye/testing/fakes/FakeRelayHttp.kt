package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.RelayHttp
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

/** A relay with the answers of [http], which also records the requests. Without a relay URL there is none. */
class FakeRelayHttp(
    val http: FakeAuthenticatedHttp,
) : RelayHttp {
    override suspend fun send(
        profile: Profile,
        request: ApiRequest,
    ): Outcome<ApiResponse> =
        if (profile.relayUrl == null) Outcome.Failure(StackError.NotFound) else http.send(profile, request)
}
