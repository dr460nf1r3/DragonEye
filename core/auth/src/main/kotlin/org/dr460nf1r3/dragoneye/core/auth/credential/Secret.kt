package org.dr460nf1r3.dragoneye.core.auth.credential

import kotlinx.serialization.Serializable
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** A token, a password or a random value of a login. It hides itself in the text form of each class that has it. */
@JvmInline
@Serializable
internal value class Secret(
    val value: String,
) {
    /** OkHttp throws for a header with another character. */
    val isSendable: Boolean get() = HEADER_TEXT.matches(value)

    /** The value in a form that identifies it but does not give it away. */
    fun digest(): String = encode(MessageDigest.getInstance("SHA-256").digest(value.encodeToByteArray()))

    override fun toString(): String = "(secret)"

    companion object {
        private const val RANDOM_BYTES = 32
        private val random = SecureRandom()
        private val HEADER_TEXT = Regex("[!-~]+")

        /** Null if [pasted] cannot be a token. */
        fun parse(pasted: String): Secret? = Secret(pasted.trim()).takeIf { it.isSendable }

        fun random(): Secret = Secret(encode(ByteArray(RANDOM_BYTES).also(random::nextBytes)))

        private fun encode(bytes: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
}
