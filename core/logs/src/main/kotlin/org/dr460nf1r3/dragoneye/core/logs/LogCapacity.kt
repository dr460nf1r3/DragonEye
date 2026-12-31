package org.dr460nf1r3.dragoneye.core.logs

private const val MAX_LINES = 10_000
private const val MAX_CHARACTERS = 16_000_000

/** How much a [LogPaging] can hold. More lines need too much memory. */
public data class LogCapacity(
    val lines: Int,
    /** Loki can give lines with 256 KB, and 10,000 of them do not fit in the memory of a phone. */
    val characters: Int,
) {
    public companion object {
        /** For the only list of a screen. */
        public val WHOLE: LogCapacity = LogCapacity(lines = MAX_LINES, characters = MAX_CHARACTERS)

        /** For each of two lists that a screen shows together. */
        public val HALF: LogCapacity = LogCapacity(lines = MAX_LINES / 2, characters = MAX_CHARACTERS / 2)
    }
}
