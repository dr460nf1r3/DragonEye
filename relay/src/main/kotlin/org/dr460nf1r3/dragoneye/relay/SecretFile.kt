package org.dr460nf1r3.dragoneye.relay

import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermission.OTHERS_READ
import java.nio.file.attribute.PosixFilePermission.OTHERS_WRITE
import kotlin.io.path.getPosixFilePermissions
import kotlin.io.path.readText

private val EVERYBODY = setOf(OTHERS_READ, OTHERS_WRITE)

/** A group can have access, because Alertmanager and the relay read the same file as different users. */
internal fun readSecretFile(file: Path): String {
    require(file.getPosixFilePermissions().none { it in EVERYBODY }) {
        "Each user of this machine can access $file. Run: chmod o= $file"
    }
    return file.readText()
}
