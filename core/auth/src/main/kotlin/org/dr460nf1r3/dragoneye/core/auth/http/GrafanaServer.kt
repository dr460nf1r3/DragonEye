package org.dr460nf1r3.dragoneye.core.auth.http

import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.StreamEvent
import org.dr460nf1r3.dragoneye.core.auth.credential.Credential
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/** Sends each credential only to the Grafana of its profile. */
internal class GrafanaServer(
    private val transport: Transport,
) {
    suspend fun call(
        profile: Profile,
        request: ApiRequest,
        credential: Credential,
    ): Outcome<Answer> =
        request.addressAt(profile.grafanaUrl, otherUrl = profile.relayUrl).then { address ->
            transport.call(profile, request.signedFor(address, credential::sign), isWrite = !request.isRead)
        }

    /** Returns when the connection ends, see [Transport.stream]. */
    suspend fun stream(
        profile: Profile,
        request: ApiRequest,
        credential: Credential,
        onEvent: suspend (StreamEvent) -> Unit,
    ): Outcome<SocketEnd> =
        request.addressAt(profile.grafanaUrl, otherUrl = profile.relayUrl).then { address ->
            transport.stream(profile, request.signedFor(address, credential::sign), onEvent)
        }
}
