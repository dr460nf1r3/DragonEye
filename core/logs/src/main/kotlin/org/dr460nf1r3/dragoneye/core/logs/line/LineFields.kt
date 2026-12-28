package org.dr460nf1r3.dragoneye.core.logs.line

/** Loki refuses a longer line by default. */
internal const val LONGEST_LINE_WITH_FIELDS = 256 * 1024

/**
 * The fields of a [line] that is a JSON object or has pairs of logfmt, in the order of the line. Any other line and a
 * line above 256 Ki characters have none. The time that this takes grows only with the length of the line.
 */
public fun fieldsOf(line: String): List<LineField> =
    if (line.length > LONGEST_LINE_WITH_FIELDS) {
        emptyList()
    } else {
        jsonFields(line) ?: LogfmtReader(line).fields()
    }
