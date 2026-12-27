package org.dr460nf1r3.dragoneye.core.auth.oidc

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl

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
    val userInfo: HttpUrl? = null,
    @SerialName("revocation_endpoint")
    @Serializable(HttpsUrlSerializer::class)
    val revocation: HttpUrl? = null,
    @SerialName("authorization_response_iss_parameter_supported")
    val hasIssuerInRedirect: Boolean = false,
)
