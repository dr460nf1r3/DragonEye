package org.dr460nf1r3.dragoneye.core.auth.http

import okhttp3.ResponseBody
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

/** Goes with a request to the connection as its tag. */
internal data class ByteLimit(
    val bytes: Long,
)

/** A failure if the body has more bytes than the [limit]. It does not read further than that. */
internal fun ResponseBody.textWithin(limit: ByteLimit): Outcome<String> =
    source().use { source ->
        if (source.request(limit.bytes + 1)) {
            Outcome.Failure(StackError.Malformed("The file has more than ${limit.bytes} bytes"))
        } else {
            Outcome.Success(source.readString(Charsets.ISO_8859_1))
        }
    }
