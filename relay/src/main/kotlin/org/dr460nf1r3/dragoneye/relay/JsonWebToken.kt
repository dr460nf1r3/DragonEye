package org.dr460nf1r3.dragoneye.relay

import java.security.PrivateKey
import java.security.Signature

/** Signs the [claims] as in RFC 7515. The [algorithm] is the name in the JDK for the `alg` of the [header]. */
internal fun jsonWebToken(
    header: String,
    claims: String,
    algorithm: String,
    key: PrivateKey,
): String {
    val text = listOf(header, claims).joinToString(".") { BASE64_URL.encodeToString(it.encodeToByteArray()) }
    val signature =
        Signature.getInstance(algorithm).run {
            initSign(key)
            update(text.encodeToByteArray())
            sign()
        }
    return "$text.${BASE64_URL.encodeToString(signature)}"
}
