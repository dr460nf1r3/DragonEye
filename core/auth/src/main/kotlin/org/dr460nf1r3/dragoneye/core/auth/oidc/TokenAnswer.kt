package org.dr460nf1r3.dragoneye.core.auth.oidc

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.credential.Secret

@Serializable
internal data class TokenAnswer(
    @SerialName("access_token")
    val accessToken: Secret,
    @SerialName("refresh_token")
    val refreshToken: Secret? = null,
    @SerialName("expires_in")
    val lifetimeSeconds: Long? = null,
    @SerialName("id_token")
    val identity: Secret? = null,
)
