package org.dr460nf1r3.dragoneye.core.auth.oidc

import kotlinx.serialization.serializer
import okhttp3.HttpUrl
import okhttp3.Request
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.auth.credential.OidcTokens
import org.dr460nf1r3.dragoneye.core.auth.credential.Secret
import org.dr460nf1r3.dragoneye.core.auth.credential.withBearer
import org.dr460nf1r3.dragoneye.core.auth.http.Answer
import org.dr460nf1r3.dragoneye.core.auth.http.OneShotBody
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.auth.http.toForm
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.time.Instant

/** The calls to the endpoints of an issuer. */
internal class OidcServer(
    private val transport: Transport,
) {
    val discovery = OidcDiscovery(transport)

    suspend fun exchange(
        login: PendingLogin,
        code: Secret,
    ): Outcome<TokenAnswer> =
        requestTokens(
            login.profile,
            login.client,
            mapOf(
                "grant_type" to "authorization_code",
                "code" to code.value,
                "code_verifier" to login.verifier.value,
                "redirect_uri" to login.client.redirect.address,
            ),
        )

    /** Gives [StackError.SignedOut] if the server does not accept the [refreshToken] any more. */
    suspend fun refresh(
        profile: Profile,
        client: LoginMethod.Oidc,
        refreshToken: Secret,
    ): Outcome<TokenAnswer> =
        requestTokens(profile, client, mapOf("grant_type" to "refresh_token", "refresh_token" to refreshToken.value))

    /**
     * The TLS connection to the token endpoint proves who made the ID token, so its signature is not checked.
     * The user info only adds to the ID token. A provider can have no such endpoint, have it on a third
     * server, or refuse an access token that is for another service.
     */
    suspend fun identify(
        login: PendingLogin,
        answer: TokenAnswer,
        now: Instant,
    ): Outcome<UserIdentity> {
        val claims = answer.identity?.let(IdentityClaims::parse)
        val known = answer.identity?.let { claimsOf(it, serializer<UserClaims>()) }
        return when {
            claims == null || known == null || !claims.areFor(login) -> {
                Outcome.Failure(StackError.Malformed("The provider gave no ID token for this login"))
            }

            claims.isExpired(now) -> {
                Outcome.Failure(StackError.Malformed("The ID token is expired. Is the clock of this device correct?"))
            }

            else -> {
                complete(known, login, answer)
            }
        }
    }

    private suspend fun complete(
        known: UserClaims,
        login: PendingLogin,
        answer: TokenAnswer,
    ): Outcome<UserIdentity> =
        discovery.endpoints(login.profile, login.client).then { server ->
            val info = server.ownUserInfo?.let { userInfo(login.profile, it, answer) } ?: known
            if (info.subject == known.subject) {
                Outcome.Success(info.orFrom(known).toIdentity())
            } else {
                Outcome.Failure(StackError.Malformed("The user info is not for the user of the ID token"))
            }
        }

    private suspend fun userInfo(
        profile: Profile,
        address: HttpUrl,
        answer: TokenAnswer,
    ): UserClaims? {
        val request =
            Request
                .Builder()
                .url(address)
                .withBearer(answer.accessToken)
                .build()
        return (transport.read(profile, request, serializer<UserClaims>()) as? Outcome.Success)?.value
    }

    /** Does nothing if there is no refresh token or if the server has no endpoint for it. */
    suspend fun revoke(
        profile: Profile,
        tokens: OidcTokens,
    ): Outcome<Unit> =
        discovery.endpoints(profile, tokens.client).then { server ->
            if (server.revocation == null || tokens.refreshToken == null) {
                Outcome.Success(Unit)
            } else {
                post(
                    profile = profile,
                    client = tokens.client,
                    address = server.revocation,
                    fields = mapOf("token" to tokens.refreshToken.value),
                ).then { answer ->
                    if (answer.isSuccess) Outcome.Success(Unit) else answer.toFailure()
                }
            }
        }

    private suspend fun requestTokens(
        profile: Profile,
        client: LoginMethod.Oidc,
        grant: Map<String, String>,
    ): Outcome<TokenAnswer> =
        discovery.endpoints(profile, client).then { server ->
            post(profile = profile, client = client, address = server.token, fields = grant).then { answer ->
                when {
                    answer.isSuccess -> answer.parse(serializer<TokenAnswer>())
                    answer.field("error") == "invalid_grant" -> Outcome.Failure(StackError.SignedOut)
                    else -> answer.toFailure()
                }
            }
        }

    private suspend fun post(
        profile: Profile,
        client: LoginMethod.Oidc,
        address: HttpUrl,
        fields: Map<String, String>,
    ): Outcome<Answer> {
        val form = OneShotBody((fields + ("client_id" to client.clientId)).toList().toForm())
        return transport.call(
            profile,
            Request
                .Builder()
                .url(address)
                .post(form)
                .build(),
        )
    }
}
