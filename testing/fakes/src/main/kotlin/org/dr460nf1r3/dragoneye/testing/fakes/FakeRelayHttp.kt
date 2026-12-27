package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.RelayHttp
import org.dr460nf1r3.dragoneye.core.model.Profile

/** A relay with the answers of [http], which also records the requests. */
class FakeRelayHttp(
    val http: FakeAuthenticatedHttp,
) : RelayHttp {
    override suspend fun send(
        profile: Profile,
        request: ApiRequest,
    ) = http.send(profile, request)
}
