package org.dr460nf1r3.dragoneye.core.auth.oidc

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** The parts of the OpenID configuration of a server that the login uses. */
@Serializable
internal data class ServerMetadata(
    val issuer: String,
    @SerialName("authorization_endpoint")
    @Serializable(HttpsUrlSerializer::class)
    val authorization: HttpUrl,
    @SerialName("token_endpoint")
    @Serializable(HttpsUrlSerializer::class)
    val token: HttpUrl,
    @SerialName("userinfo_endpoint")
    @Serializable(HttpsUrlSerializer::class)
    private val userInfo: HttpUrl? = null,
    @SerialName("revocation_endpoint")
    @Serializable(HttpsUrlSerializer::class)
    val revocation: HttpUrl? = null,
    @SerialName("authorization_response_iss_parameter_supported")
    val hasIssuerInRedirect: Boolean = false,
) {
    /**
     * The user info endpoint, or null if it is not on the server of the issuer or of the token endpoint. The app sends
     * the access token there, and a third server must not get it.
     */
    val ownUserInfo: HttpUrl?
        get() = userInfo?.takeIf { it.isAt(token) || it.isAt(issuer.toHttpUrlOrNull()) }
}

private fun HttpUrl.isAt(other: HttpUrl?): Boolean =
    other != null && scheme == other.scheme && host == other.host && port == other.port
