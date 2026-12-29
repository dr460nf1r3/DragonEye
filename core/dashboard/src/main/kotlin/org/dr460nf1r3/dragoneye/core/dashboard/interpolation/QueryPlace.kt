package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

private const val STAR = '*'
private const val SLASH = '/'
private const val DASH = '-'

/**
 * The place in a query that a writer has reached. It knows only so much of each language as it needs to find the
 * strings and the comments.
 */
internal class QueryPlace(
    private val language: QueryLanguage,
) {
    // PromQL also ends a comment at a carriage return, and LogQL does not.
    // Ported from `isEndOfLine` in `promql/parser/lex.go` of Prometheus 3.16.0 (Apache-2.0).
    private val lineEnds = if (language == QueryLanguage.PROMQL) "\r\n" else "\n"

    // The mode `GoTokens` in `pkg/logql/syntax/query_scanner.go` of Loki 3.7.11 also skips the comments with a slash.
    private val hasSlashes = language == QueryLanguage.SQL || language == QueryLanguage.LOGQL

    private var part = Part.CODE
    private var quote = '"'
    private var isEscaped = false

    // The two signs before this place in the same part. A comment can start with several ones.
    private var last = ' '
    private var beforeLast = ' '

    // True for the sign that starts or ends a part. It cannot also be a part of the next mark, as in `/*/`.
    private var isAtStart = false

    /** The form of the string around this place. Null outside of a string. */
    val form: StringForm? get() = if (part == Part.STRING) language.formOf(quote) else null

    /** True in a comment, where no string can start. */
    val isInComment: Boolean get() = part == Part.LINE_COMMENT || part == Part.BLOCK_COMMENT

    /** True in a comment of a data source that only a line end can end. */
    val isInLine: Boolean get() = part == Part.LINE_COMMENT && language != QueryLanguage.SQL

    fun pass(text: String) {
        text.forEach(::pass)
    }

    private fun pass(sign: Char) {
        when (part) {
            Part.CODE -> start(sign)
            Part.STRING -> continueString(sign)
            Part.LINE_COMMENT -> if (sign in lineEnds) enter(Part.CODE)
            Part.BLOCK_COMMENT -> if (last == STAR && sign == SLASH) enter(Part.CODE)
        }
        beforeLast = last
        last = if (isAtStart) ' ' else sign
        isAtStart = false
    }

    private fun start(sign: Char) {
        if (sign == '"' || sign == '\'' || sign == '`') {
            quote = sign
            enter(Part.STRING)
        } else if (startsLine(sign)) {
            enter(Part.LINE_COMMENT)
        } else if (hasSlashes && last == SLASH && sign == STAR) {
            enter(Part.BLOCK_COMMENT)
        }
    }

    private fun startsLine(sign: Char): Boolean {
        val isAfterDashes = last == DASH && beforeLast == DASH && sign.isWhitespace() && sign != '\n'
        val isAfterSlash = last == SLASH && sign == SLASH
        return when (language) {
            QueryLanguage.PROMQL -> sign == '#'
            QueryLanguage.LOGQL -> sign == '#' || isAfterSlash
            QueryLanguage.SQL -> sign == '#' || isAfterDashes || isAfterSlash
            QueryLanguage.MATH -> false
        }
    }

    private fun continueString(sign: Char) {
        when {
            isEscaped -> isEscaped = false
            sign == '\\' && language.formOf(quote).hasEscapes -> isEscaped = true
            sign == quote -> enter(Part.CODE)
        }
    }

    private fun enter(next: Part) {
        part = next
        isEscaped = false
        isAtStart = true
    }

    private enum class Part { CODE, STRING, LINE_COMMENT, BLOCK_COMMENT }
}
