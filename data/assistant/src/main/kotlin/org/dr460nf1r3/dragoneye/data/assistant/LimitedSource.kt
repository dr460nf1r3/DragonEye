package org.dr460nf1r3.dragoneye.data.assistant

import okio.Buffer
import okio.ForwardingSource
import okio.Source

/** Stops an answer that would need too much memory. The bytes count after the compression. */
internal class LimitedSource(
    source: Source,
    private var left: Long,
) : ForwardingSource(source) {
    override fun read(
        sink: Buffer,
        byteCount: Long,
    ): Long {
        val count = super.read(sink, byteCount)
        left -= count.coerceAtLeast(0)
        if (left < 0) throw AnswerTooLargeException()
        return count
    }
}
