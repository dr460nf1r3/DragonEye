package org.dr460nf1r3.dragoneye.core.auth.http

import okhttp3.ResponseBody
import java.nio.charset.Charset

/** Goes with a request to the connection as its tag. The [charset] replaces the one of the answer. */
internal data class ByteLimit(
    val bytes: Long,
    val charset: Charset? = null,
) {
    companion object {
        /** The parser needs some times this size, and Android gives an app 256 MB on many phones. */
        val ANSWER = ByteLimit(16L * 1024 * 1024)

        /** Some messages of a WebSocket can wait at the same time, so one of them has less place than an answer. */
        val MESSAGE = ByteLimit(ANSWER.bytes / 2)
    }
}

/**
 * Null if the body has more bytes than the [limit]. An answer can have no header with its size, or a larger size after
 * gzip, so the read has the limit too.
 */
internal fun ResponseBody.textWithin(limit: ByteLimit): String? {
    if (contentLength() > limit.bytes) return null
    val charset = limit.charset ?: contentType()?.charset() ?: Charsets.UTF_8
    return source().use { if (it.request(limit.bytes + 1)) null else it.readString(charset) }
}
