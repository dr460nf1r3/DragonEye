package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.RelayHttp
import org.dr460nf1r3.dragoneye.core.auth.RelayTokens
import org.dr460nf1r3.dragoneye.core.auth.credential.Secret
import org.dr460nf1r3.dragoneye.core.auth.credential.withBearer
import org.dr460nf1r3.dragoneye.core.auth.http.Answer
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.auth.http.addressAt
import org.dr460nf1r3.dragoneye.core.auth.http.signedFor
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.net.HttpURLConnection

/** Knows nothing about the sessions, so the login of Grafana cannot reach the relay. */
internal class RelayConnection(
    private val vault: SessionVault,
    private val transport: Transport,
) : RelayHttp,
    RelayTokens {
    override fun isSaved(profile: Profile): Flow<Boolean> =
        vault.logins.map { it.relayOf(profile) != null }.distinctUntilChanged()

    override suspend fun save(
        profile: Profile,
        pasted: String,
    ): Outcome<Unit> =
        urlOf(profile).then { url ->
            val token = Secret.parse(pasted)
            if (token == null) NOT_A_TOKEN else change { it + (profile.id to StoredRelay(url, token)) }
        }

    override suspend fun delete(profile: ProfileId): Outcome<Unit> = change { it - profile }

    override suspend fun send(
        profile: Profile,
        request: ApiRequest,
    ): Outcome<ApiResponse> =
        urlOf(profile).then { url ->
            val relay = vault.read().relayOf(profile)
            if (relay ==
                null
            ) {
                NO_TOKEN
            } else {
                sendTo(url = url, token = relay.token, profile = profile, request = request)
            }
        }

    private suspend fun sendTo(
        url: String,
        token: Secret,
        profile: Profile,
        request: ApiRequest,
    ): Outcome<ApiResponse> =
        request.addressAt(url, otherUrl = profile.grafanaUrl).then { address ->
            val signed = request.signedFor(address) { it.withBearer(token) }
            transport.call(profile, signed, isWrite = !request.isRead).then(::responseOf)
        }

    private fun urlOf(profile: Profile): Outcome<String> = profile.relayUrl?.let { Outcome.Success(it) } ?: NO_RELAY

    private suspend fun change(edit: (Map<ProfileId, StoredRelay>) -> Map<ProfileId, StoredRelay>): Outcome<Unit> =
        vault.update { it.copy(relays = edit(it.relays)) }.then { Outcome.Success(Unit) }

    private fun StoredLogins.relayOf(profile: Profile): StoredRelay? =
        relays[profile.id]?.takeIf { it.url == profile.relayUrl }

    private fun responseOf(answer: Answer): Outcome<ApiResponse> =
        if (answer.status == HttpURLConnection.HTTP_UNAUTHORIZED) {
            Outcome.Failure(StackError.Forbidden(answer.field("message")))
        } else {
            answer.toResponse()
        }

    private companion object {
        val NO_RELAY = Outcome.Failure(StackError.NotFound)
        val NO_TOKEN = Outcome.Failure(StackError.Forbidden("The app has no token for this relay"))
        val NOT_A_TOKEN = Outcome.Failure(StackError.Malformed("The text cannot be a token"))
    }
}
