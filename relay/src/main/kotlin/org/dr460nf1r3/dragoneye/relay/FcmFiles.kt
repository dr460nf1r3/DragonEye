package org.dr460nf1r3.dragoneye.relay

import java.nio.file.Path

/** The two files of the operator's Firebase project. Only the one of the [serviceAccount] is a secret. */
data class FcmFiles(
    val serviceAccount: Path,
    val app: Path,
)
