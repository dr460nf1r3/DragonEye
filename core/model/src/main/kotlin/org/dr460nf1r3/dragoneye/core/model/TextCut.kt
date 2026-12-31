package org.dr460nf1r3.dragoneye.core.model

import java.nio.ByteBuffer
import java.security.MessageDigest

internal const val SHOWN_CHARACTERS = 1_000
internal const val ELLIPSIS = "…"
private const val CHECKSUM_BYTES = 4

/**
 * At most [longest] characters of the [picture] of a [text]. The length and the checksum show a difference behind the
 * cut.
 */
internal fun cut(
    picture: String,
    text: String,
    longest: Int,
): String =
    if (picture.length <= longest) {
        picture
    } else {
        limited(picture, longest + ELLIPSIS.length) + " [${text.length} ${checksum(text)}]"
    }

// UTF-8 has the same bytes for each half of a character, so this reads the text as it is in memory.
private fun checksum(text: String): String {
    val bytes = ByteBuffer.allocate(text.length * Char.SIZE_BYTES).apply { asCharBuffer().put(text) }.array()
    return MessageDigest.getInstance("SHA-256").digest(bytes).toHexString(endIndex = CHECKSUM_BYTES)
}
