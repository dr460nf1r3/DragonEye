package org.dr460nf1r3.dragoneye.core.auth.session

import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.http.Answer
import org.dr460nf1r3.dragoneye.core.auth.http.GrafanaServer
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.net.HttpURLConnection

/**
 * Sends a request again when Grafana refuses the credential and the session has another one. If Grafana also refuses
 * a renewed token, its configuration is wrong. Another login does not help then, so the caller gets the status and not
 * `SignedOut`.
 *
 * The user can sign out while a read is on its way. Its answer is then for nobody, so no caller can show or keep it.
 * An error is also not for the next user, because a caller deletes data after a refusal. Without a next user, the error
 * can be the reason for the end of the session. If the phone cannot read who is signed in, nobody gets the answer.
 */
internal class SessionHttp(
    private val grafana: GrafanaServer,
    private val credentials: SessionCredentials,
) : AuthenticatedHttp {
    override suspend fun send(
        profile: Profile,
        request: ApiRequest,
    ): Outcome<ApiResponse> =
        credentials.userOf(profile).then { user ->
            val answer = sendAs(profile, request).then { it.toResponse() }
            if (request.isRead) answer.unlessLate(user, credentials.userOf(profile)) else answer
        }

    private fun Outcome<ApiResponse>.unlessLate(
        user: String?,
        now: Outcome<String?>,
    ): Outcome<ApiResponse> =
        now.then { next ->
            val isLate = next != user && (this is Outcome.Success || next != null)
            if (isLate) Outcome.Failure(StackError.SignedOut) else this
        }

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
}
