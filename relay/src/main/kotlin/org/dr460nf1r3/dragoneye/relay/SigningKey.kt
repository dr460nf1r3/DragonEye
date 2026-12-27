package org.dr460nf1r3.dragoneye.relay

import java.security.KeyFactory
import java.security.PrivateKey
import java.security.Signature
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
    internal fun sign(claims: String): String {
        val text = "${encode(HEADER)}.${encode(claims)}"
        val signature =
            Signature.getInstance("SHA256withECDSAinP1363Format").run {
                initSign(privateKey)
                update(text.encodeToByteArray())
                sign()
            }
        return "$text.${BASE64_URL.encodeToString(signature)}"
    }

    /** The public and the private part for the database. */
    internal fun toTexts(): Pair<String, String> = publicKey to BASE64_URL.encodeToString(privateKey.encoded)

    private fun encode(text: String) = BASE64_URL.encodeToString(text.encodeToByteArray())

    companion object {
        private const val HEADER = """{"typ":"JWT","alg":"ES256"}"""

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
