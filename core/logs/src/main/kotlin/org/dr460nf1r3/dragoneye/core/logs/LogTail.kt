package org.dr460nf1r3.dragoneye.core.logs

/** What a live tail gives. */
public sealed interface LogTail {
    /** The server accepted the tail. */
    public data object Open : LogTail

    public data class Lines(
        /** The newest line is the first one. An earlier element can have newer lines. */
        val lines: List<LogLine>,
        /** Lines that the server left out, because the app was too slow for them. */
        val dropped: DroppedLines? = null,
    ) : LogTail

    /** The last element. */
    public data class Ended(
        val reason: TailEnd,
    ) : LogTail
}
