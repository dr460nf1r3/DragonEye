package org.dr460nf1r3.dragoneye.relay

import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.io.encoding.Base64

private const val BYTES = 32

/** The token of one user. Its text form does not have the [value]. */
internal class RelayToken(
    val value: String,
) {
    /** The database has only this. The token is random, so a slow hash adds nothing. */
    val hash: String
        get() = MessageDigest.getInstance("SHA-256").digest(value.encodeToByteArray()).toHexString()

    companion object {
        private const val SCHEME = "Bearer "
        private val FORMAT = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

        fun random(): RelayToken = RelayToken(FORMAT.encode(ByteArray(BYTES).also(SecureRandom()::nextBytes)))

        /** Null if the [header] has no token. */
        fun inHeader(header: String?): RelayToken? =
            header?.takeIf { it.startsWith(SCHEME) }?.let { RelayToken(it.removePrefix(SCHEME)) }
    }
}
