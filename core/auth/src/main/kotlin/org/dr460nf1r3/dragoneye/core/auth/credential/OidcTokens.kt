package org.dr460nf1r3.dragoneye.core.auth.credential

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.Request
import org.dr460nf1r3.dragoneye.core.auth.oidc.IdentityClaims
import org.dr460nf1r3.dragoneye.core.auth.oidc.TokenAnswer
import org.dr460nf1r3.dragoneye.core.model.BearerToken
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import java.time.Duration
import java.time.Instant

private val RENEWAL_MARGIN = Duration.ofMinutes(1)

/**
 * The only credential that the app can renew. The tokens are only for the issuer and the client of [client]. The
 * [bearer] is the token for Grafana. Without a [refreshToken] the session lasts until Grafana refuses the
 * bearer. Without a known end of the bearer, the app renews it when Grafana refuses it.
 */
@Serializable
@SerialName("oidc")
internal data class OidcTokens(
    val client: LoginMethod.Oidc,
    val bearer: Secret,
    val refreshToken: Secret?,
    @Serializable(InstantSerializer::class)
    val renewAt: Instant,
) : Credential {
    override fun sign(request: Request.Builder): Request.Builder = request.withBearer(bearer)

    override fun isFor(method: LoginMethod): Boolean = method == client

    override fun isSendable(): Boolean = bearer.isSendable

    override fun isValidAt(now: Instant): Boolean = refreshToken == null || now < renewAt
}

/**
 * Null if the [answer] has no token for Grafana that continues this session. A server that does not rotate the refresh
 * token does not send it again.
 */
internal fun OidcTokens.renewed(
    answer: TokenAnswer,
    now: Instant,
): OidcTokens? =
    answer
        .toTokens(client, now)
        ?.takeIf { client.bearer == BearerToken.ACCESS || it.hasNewIdentityOf(this) }
        ?.let { it.copy(refreshToken = it.refreshToken ?: refreshToken) }

private fun OidcTokens.hasNewIdentityOf(before: OidcTokens): Boolean {
    val old = IdentityClaims.parse(before.bearer)
    return bearer != before.bearer && old != null && IdentityClaims.parse(bearer)?.continues(old, client) == true
}

/** Null if Grafana needs the ID token, but the answer has none that is valid at [now]. */
internal fun TokenAnswer.toTokens(
    client: LoginMethod.Oidc,
    now: Instant,
): OidcTokens? =
    when (client.bearer) {
        BearerToken.ACCESS -> {
            val end = lifetimeSeconds?.let(now::plusSeconds)
            tokensWith(client, accessToken, renewAt = end?.let { renewalBefore(it, now) } ?: Instant.MAX)
        }

        BearerToken.ID -> {
            val end = identity?.let(IdentityClaims::parse)?.takeUnless { it.isExpired(now) }?.end
            end?.let { tokensWith(client, identity, renewAt = renewalBefore(it, now)) }
        }
    }

private fun TokenAnswer.tokensWith(
    client: LoginMethod.Oidc,
    bearer: Secret,
    renewAt: Instant,
): OidcTokens = OidcTokens(client = client, bearer = bearer, refreshToken = refreshToken, renewAt = renewAt)

private fun renewalBefore(
    end: Instant,
    now: Instant,
): Instant = end - minOf(a = RENEWAL_MARGIN, b = Duration.between(now, end).dividedBy(2))
