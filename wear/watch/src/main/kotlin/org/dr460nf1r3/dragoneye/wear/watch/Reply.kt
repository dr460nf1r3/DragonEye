package org.dr460nf1r3.dragoneye.wear.watch

internal sealed interface Reply {
    @JvmInline
    value class Content(
        val bytes: ByteArray,
    ) : Reply

    data class Failed(
        val code: Int?,
    ) : Reply
}
