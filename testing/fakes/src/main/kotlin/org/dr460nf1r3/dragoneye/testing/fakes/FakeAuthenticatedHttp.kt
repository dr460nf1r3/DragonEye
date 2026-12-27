package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Records each request and gives the [answer] of the test. */
class FakeAuthenticatedHttp(
    var answer: suspend (ApiRequest) -> Outcome<ApiResponse>,
) : AuthenticatedHttp {
    val requests = mutableListOf<ApiRequest>()

    override suspend fun send(
        profile: Profile,
        request: ApiRequest,
    ): Outcome<ApiResponse> {
        requests += request
        return answer(request)
    }
}
