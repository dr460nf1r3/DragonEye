package org.dr460nf1r3.dragoneye.core.auth.session

import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.http.Answer
import org.dr460nf1r3.dragoneye.core.auth.http.GrafanaServer
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import java.net.HttpURLConnection

/**
 * Sends a request again when Grafana refuses the credential and the session has another one. If Grafana also refuses
 * a renewed token, its configuration is wrong. Another login does not help then, so the caller gets the status and not
 * `SignedOut`.
 */
internal class SessionHttp(
    private val grafana: GrafanaServer,
    private val credentials: SessionCredentials,
) : AuthenticatedHttp {
    override suspend fun send(
        profile: Profile,
        request: ApiRequest,
    ): Outcome<ApiResponse> = sendAs(profile, request).then(::responseOf)

    private suspend fun sendAs(
        profile: Profile,
        request: ApiRequest,
    ): Outcome<Answer> =
        credentials.current(profile).then { credential ->
            grafana.call(profile, request, credential).then { answer ->
                if (answer.status == HttpURLConnection.HTTP_UNAUTHORIZED) {
                    credentials.replacing(credential, profile).then { grafana.call(profile, request, it) }
                } else {
                    Outcome.Success(answer)
                }
            }
        }

    private fun responseOf(answer: Answer): Outcome<ApiResponse> =
        if (answer.isSuccess || answer.status == HttpURLConnection.HTTP_BAD_REQUEST) {
            Outcome.Success(ApiResponse(answer.status, answer.body))
        } else {
            answer.toFailure()
        }
}
