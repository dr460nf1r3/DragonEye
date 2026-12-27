package org.dr460nf1r3.dragoneye.relay

import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermission.OTHERS_READ
import java.nio.file.attribute.PosixFilePermission.OTHERS_WRITE
import java.security.MessageDigest
import kotlin.io.path.getPosixFilePermissions
import kotlin.io.path.readText

/** A secret of the operator that a client sends as a bearer token. */
class SharedSecret(
    private val value: String,
) {
    init {
        require(value.length >= MINIMUM) { "A secret of the relay needs $MINIMUM characters or more" }
    }

    /** Takes the same time for each wrong secret, so the time does not tell how much of it is correct. */
    fun accepts(header: String?): Boolean =
        MessageDigest.isEqual("Bearer $value".encodeToByteArray(), header.orEmpty().encodeToByteArray())

    fun isSameAs(other: SharedSecret): Boolean = accepts("Bearer ${other.value}")

    companion object {
        private const val MINIMUM = 32
        private val EVERYBODY = setOf(OTHERS_READ, OTHERS_WRITE)

        /** A group can have access, because Alertmanager and the relay read the same file as different users. */
        fun read(file: Path): SharedSecret {
            require(file.getPosixFilePermissions().none { it in EVERYBODY }) {
                "Each user of this machine can access $file. Run: chmod o= $file"
            }
            return SharedSecret(file.readText().trim())
        }
    }
}
