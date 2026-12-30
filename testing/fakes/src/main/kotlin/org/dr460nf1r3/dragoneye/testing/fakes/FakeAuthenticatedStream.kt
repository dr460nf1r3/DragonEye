package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedStream
import org.dr460nf1r3.dragoneye.core.auth.StreamEvent
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Each connection that a test opens has the same [events]. */
class FakeAuthenticatedStream : AuthenticatedStream {
    val requests = mutableListOf<ApiRequest>()
    var events: List<StreamEvent> = emptyList()

    override fun open(
        profile: Profile,
        request: ApiRequest,
    ): Flow<StreamEvent> {
        requests += request
        return events.asFlow()
    }
}
