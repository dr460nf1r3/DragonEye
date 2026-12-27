package org.dr460nf1r3.dragoneye.core.auth.oidc

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.auth.credential.Secret
import org.dr460nf1r3.dragoneye.core.auth.http.parseJsonOrNull
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import java.time.Duration
import java.time.Instant
import java.util.Base64

/** The claims of an ID token that prove that it is the answer to one login. */
@Serializable
internal class IdentityClaims(
    @SerialName("iss")
    private val issuer: String,
    @SerialName("sub")
    val subject: String,
    @SerialName("aud")
    @Serializable(AudienceSerializer::class)
    private val audience: List<String>,
    @SerialName("exp")
    private val endSeconds: Double,
    private val nonce: Secret? = null,
) {
    val end: Instant
        get() = Instant.ofEpochSecond(endSeconds.toLong())

    fun areFor(login: PendingLogin): Boolean =
        issuer == login.issuer && nonce == login.nonce && login.client.clientId in audience

    /** The rules of OpenID Connect for the ID token of a renewal, which has no nonce. */
    fun continues(
        earlier: IdentityClaims,
        client: LoginMethod.Oidc,
    ): Boolean = issuer == earlier.issuer && subject == earlier.subject && client.clientId in audience

    fun isExpired(now: Instant): Boolean = now >= end + POSSIBLE_CLOCK_ERROR

    /** An audience with one client can be a text instead of a list. */
    private object AudienceSerializer : JsonTransformingSerializer<List<String>>(serializer<List<String>>()) {
        override fun transformDeserialize(element: JsonElement): JsonElement =
            element as? JsonArray ?: JsonArray(listOf(element))
    }

    companion object {
        private val POSSIBLE_CLOCK_ERROR = Duration.ofMinutes(5)

        /** Null if [idToken] is not a JWT with these claims. */
        fun parse(idToken: Secret): IdentityClaims? = claimsOf(idToken, serializer<IdentityClaims>())
    }
}

/** Null if [idToken] is not a JWT with the claims of the [format]. */
internal fun <T> claimsOf(
    idToken: Secret,
    format: DeserializationStrategy<T>,
): T? =
    try {
        val payload = idToken.value.split('.').getOrElse(1) { "" }
        Base64
            .getUrlDecoder()
            .decode(payload)
            .decodeToString()
            .parseJsonOrNull(format)
    } catch (_: IllegalArgumentException) {
        null
    }
