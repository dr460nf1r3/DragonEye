package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** How the user signs in to the Grafana of a profile. The file of the profiles has the serial names. */
@Serializable
public sealed interface LoginMethod {
    /** A login in the browser at a provider of OpenID Connect, which knows the app as a public client. */
    @Serializable
    @SerialName("oidc")
    public data class Oidc(
        val issuer: String,
        val clientId: String,
        /** Sent as the scope of the login. */
        val scopes: List<String> = DEFAULT_SCOPES,
        /** More parameters of the authorization request, for example `audience` or `resource`. */
        val parameters: Map<String, String> = emptyMap(),
        /** The token that Grafana gets. Some providers give an access token that is not a JWT. */
        val bearer: BearerToken = BearerToken.ACCESS,
        /** Some providers only know one of the two forms. */
        val redirect: RedirectUri = RedirectUri.SINGLE_SLASH,
    ) : LoginMethod {
        public companion object {
            public val DEFAULT_SCOPES: List<String> = listOf("openid", "profile", "email", "groups", "offline_access")
        }
    }

    /** The name and the password of a user that Grafana knows. */
    @Serializable
    @SerialName("password")
    public data object Password : LoginMethod

    /** The token of a Grafana service account. */
    @Serializable
    @SerialName("serviceAccount")
    public data object ServiceAccount : LoginMethod
}
