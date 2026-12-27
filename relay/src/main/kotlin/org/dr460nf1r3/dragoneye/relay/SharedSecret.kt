package org.dr460nf1r3.dragoneye.relay

import java.nio.file.Path
import java.security.MessageDigest

/** A secret of the operator that a client sends as a bearer token. */
class SharedSecret(
    private val value: String,
) {
    init {
        require(value.length >= MINIMUM) { "A secret of the relay needs $MINIMUM characters or more" }
    }

    /**
     * Takes the same time for each wrong secret, so the time does not tell how much of it is correct. This is the only
     * comparison of the [value], and `SecretComparisonTest` refuses another one.
     */
    fun accepts(header: String?): Boolean =
        MessageDigest.isEqual("Bearer $value".encodeToByteArray(), header.orEmpty().encodeToByteArray())

    fun isSameAs(other: SharedSecret): Boolean = accepts("Bearer ${other.value}")

    companion object {
        private const val MINIMUM = 32

        fun read(file: Path): SharedSecret = SharedSecret(readSecretFile(file).trim())
    }
}
