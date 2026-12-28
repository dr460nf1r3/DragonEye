package org.dr460nf1r3.dragoneye.core.dashboard.regex

private const val BYTE_ORDER_MARK = '\ufeff'

internal val LINE_ENDS = SymbolSet(listOf('\n'..'\n', '\r'..'\r', '\u2028'..'\u2029'))
internal val DIGITS = SymbolSet(listOf('0'..'9'))
internal val WORD_SIGNS = SymbolSet(listOf('0'..'9', 'A'..'Z', '_'..'_', 'a'..'z'))

/** The white space and the line ends of ECMAScript. */
internal val SPACES =
    SymbolSet(
        (Char.MIN_VALUE..Char.MAX_VALUE)
            .filter { it in '\t'..'\r' || it == BYTE_ORDER_MARK || it in LINE_ENDS || it.isSpace }
            .map { it..it },
    )

private val Char.isSpace: Boolean get() = category == CharCategory.SPACE_SEPARATOR

internal class SymbolSet(
    val ranges: List<CharRange>,
) {
    /** Null if the set has several signs. */
    val single: Char? = ranges.singleOrNull()?.run { first.takeIf { it == last } }

    operator fun contains(symbol: Char): Boolean = ranges.any { symbol in it }

    fun inverted(): SymbolSet {
        val gaps = mutableListOf<CharRange>()
        var next = Char.MIN_VALUE.code
        ranges.sortedBy { it.first }.forEach { range ->
            if (range.first.code > next) gaps += next.toChar()..<range.first
            next = next.coerceAtLeast(range.last.code + 1)
        }
        if (next <= Char.MAX_VALUE.code) gaps += next.toChar()..Char.MAX_VALUE
        return SymbolSet(gaps)
    }

    /** With [isIgnoringCase], a sign is in the set if one with the same capital letter is. */
    fun toTest(
        isIgnoringCase: Boolean,
        isInverted: Boolean = false,
    ): SymbolTest =
        if (isIgnoringCase) {
            SymbolTest { symbol -> LetterCases.variantsOf(symbol).any(::contains) != isInverted }
        } else {
            SymbolTest { symbol -> contains(symbol) != isInverted }
        }
}
