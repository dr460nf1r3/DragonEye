package org.dr460nf1r3.dragoneye.core.auth.http

import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.credential.Credential
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

/** Sends each credential only to the Grafana of its profile. */
internal class GrafanaServer(
    private val transport: Transport,
) {
    suspend fun call(
        profile: Profile,
        request: ApiRequest,
        credential: Credential,
    ): Outcome<Answer> {
        val address = request.addressAt(profile.grafanaUrl)
        return if (address == null) {
            Outcome.Failure(StackError.Malformed("The address of Grafana is not a URL"))
        } else {
            transport.call(profile, request.signedFor(address, credential))
        }
    }
}
