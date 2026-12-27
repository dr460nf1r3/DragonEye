package org.dr460nf1r3.dragoneye.core.logs.logql

import org.dr460nf1r3.dragoneye.core.alerts.isRegex
import org.dr460nf1r3.dragoneye.core.alerts.literalOf

/** Searches the [text] in each line. */
public data class LineFilter(
    val text: String,
    val operation: Operation = Operation.CONTAINS,
) {
    /** False if the text must be a regular expression and is none. */
    val isValid: Boolean
        get() = !operation.isRegex || isRegex(text)

    /** The notation of LogQL. */
    override fun toString(): String = "${operation.symbol} ${literalOf(text)}"

    public enum class Operation(
        public val symbol: String,
        public val isRegex: Boolean,
    ) {
        CONTAINS(symbol = "|=", isRegex = false),
        CONTAINS_NOT(symbol = "!=", isRegex = false),

        /** The regular expression can match any part of the line. */
        MATCHES(symbol = "|~", isRegex = true),
        MATCHES_NOT(symbol = "!~", isRegex = true),
    }
}
