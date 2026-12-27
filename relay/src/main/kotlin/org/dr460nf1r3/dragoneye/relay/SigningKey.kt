package org.dr460nf1r3.dragoneye.relay

import java.security.KeyFactory
import java.security.PrivateKey
import java.security.interfaces.ECPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64

/** The VAPID key of RFC 8292. It proves to a push service that a message is from the relay of the phone. */
class SigningKey private constructor(
    /** The point in base64url, as a phone and a push service get it. */
    val publicKey: String,
    private val privateKey: PrivateKey,
) {
    /** A JSON web token with ES256. */
    internal fun sign(claims: String): String =
        jsonWebToken(
            header = """{"typ":"JWT","alg":"ES256"}""",
            claims = claims,
            algorithm = "SHA256withECDSAinP1363Format",
            key = privateKey,
        )

    /** The public and the private part for the database. */
    internal fun toTexts(): Pair<String, String> = publicKey to BASE64_URL.encodeToString(privateKey.encoded)

    companion object {
        fun generate(): SigningKey {
            val keys = generateKeys()
            return SigningKey(BASE64_URL.encodeToString((keys.public as ECPublicKey).toBytes()), keys.private)
        }

        internal fun parse(
            public: String,
            private: String,
        ): SigningKey {
            val content = PKCS8EncodedKeySpec(Base64.getUrlDecoder().decode(private))
            return SigningKey(public, KeyFactory.getInstance("EC").generatePrivate(content))
        }
    }
}
