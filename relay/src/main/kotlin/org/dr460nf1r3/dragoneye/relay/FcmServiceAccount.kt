package org.dr460nf1r3.dragoneye.relay

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.net.URI
import java.net.URISyntaxException
import java.nio.file.Path
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.spec.PKCS8EncodedKeySpec
import java.time.Duration
import java.time.Instant
import java.util.Base64

/** The account of the relay in the Firebase project of the operator. Its key can send to each phone of the project. */
internal class FcmServiceAccount(
    val projectId: String,
    val tokenUri: URI,
    private val email: String,
    private val keyId: String,
    private val key: PrivateKey,
) {
    /** The request of RFC 7523 for an access token. Google permits no longer life than one hour. */
    fun assertion(now: Instant): String {
        val header =
            mapOf(
                "alg" to JsonPrimitive("RS256"),
                "typ" to JsonPrimitive("JWT"),
                "kid" to JsonPrimitive(keyId),
            )
        val claims =
            mapOf(
                "iss" to JsonPrimitive(email),
                "scope" to JsonPrimitive("https://www.googleapis.com/auth/firebase.messaging"),
                "aud" to JsonPrimitive("$tokenUri"),
                "iat" to JsonPrimitive(now.epochSecond),
                "exp" to JsonPrimitive((now + LIFE).epochSecond),
            )
        return jsonWebToken(
            header = "${JsonObject(header)}",
            claims = "${JsonObject(claims)}",
            algorithm = "SHA256withRSA",
            key = key,
        )
    }

    @Serializable
    private class Content(
        @SerialName("project_id") private val projectId: String,
        @SerialName("private_key_id") private val keyId: String,
        @SerialName("private_key") private val key: String,
        @SerialName("client_email") private val email: String,
        @SerialName("token_uri") private val tokenUri: String,
    ) {
        fun httpsTokenUri(): URI? =
            try {
                URI(tokenUri).takeIf { it.scheme == "https" && it.host != null && it.userInfo == null }
            } catch (_: URISyntaxException) {
                null
            }

        fun toAccount(address: URI): FcmServiceAccount? =
            try {
                val bytes = Base64.getMimeDecoder().decode(key.replace(PEM_MARK, ""))
                FcmServiceAccount(
                    projectId = projectId,
                    tokenUri = address,
                    email = email,
                    keyId = keyId,
                    key = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(bytes)),
                ).takeIf { PROJECT_ID.matches(projectId) }
            } catch (_: IllegalArgumentException) {
                null
            } catch (_: GeneralSecurityException) {
                null
            }
    }

    companion object {
        private val LIFE: Duration = Duration.ofHours(1)
        private val PROJECT_ID = Regex("[a-z0-9.:-]+")
        private val PEM_MARK = Regex("-----[A-Z ]+-----")
        private val JSON = Json { ignoreUnknownKeys = true }

        /** The errors have no cause, because a parser quotes the text that it cannot read. */
        fun read(file: Path): FcmServiceAccount {
            val content = parse(readSecretFile(file))
            val problem = "$file is not the key of a service account"
            requireNotNull(content) { problem }
            val address = content.httpsTokenUri()
            requireNotNull(address) { "The token_uri in $file must be a URL with https, without a user name" }
            val account = content.toAccount(address)
            return requireNotNull(account) { problem }
        }

        private fun parse(text: String): Content? =
            try {
                JSON.decodeFromString<Content>(text)
            } catch (_: IllegalArgumentException) {
                null
            }
    }
}
