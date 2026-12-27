package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.credential.Credential
import org.dr460nf1r3.dragoneye.core.auth.http.GrafanaServer
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.net.HttpURLConnection

internal val OTHER_LOGIN_METHOD = StackError.Malformed("The profile has another login method")

/** The login without a browser. Grafana says who the user is before the app stores the credential. */
internal class DirectLogin(
    private val vault: SessionVault,
    private val grafana: GrafanaServer,
) {
    suspend fun signIn(
        profile: Profile,
        credential: Credential,
    ): LoginResult {
        val outcome =
            if (credential.isFor(profile.login)) {
                verify(profile, credential)
            } else {
                Outcome.Failure(OTHER_LOGIN_METHOD)
            }
        return when (outcome) {
            is Outcome.Success -> outcome.value
            is Outcome.Failure -> LoginResult.Failed(outcome.error)
        }
    }

    private suspend fun verify(
        profile: Profile,
        credential: Credential,
    ): Outcome<LoginResult> =
        grafana.call(profile, WHO_AM_I, credential).then { answer ->
            when {
                answer.status == HttpURLConnection.HTTP_UNAUTHORIZED -> {
                    Outcome.Success(LoginResult.WrongCredentials)
                }

                answer.isSuccess -> {
                    answer.parse(serializer<GrafanaUser>()).then { user ->
                        save(StoredSession(profile, user.toIdentity(), credential))
                    }
                }

                else -> {
                    answer.toFailure()
                }
            }
        }

    private suspend fun save(session: StoredSession): Outcome<LoginResult> =
        vault.add(session).then { Outcome.Success(LoginResult.SignedIn) }

    private companion object {
        /** Grafana answers it for a user and for a service account. */
        val WHO_AM_I = ApiRequest(ApiRequest.Method.GET, "/api/user")
    }
}
