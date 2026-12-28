package org.dr460nf1r3.dragoneye.core.device

import java.security.MessageDigest

/** Stands for a [text] that must not be on the disk, for example a login name. */
internal fun digestOf(text: String): String =
    MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).toHexString()
