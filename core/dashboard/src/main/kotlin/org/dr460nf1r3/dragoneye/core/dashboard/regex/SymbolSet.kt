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

    // Without an overlap and in order, so a set with many signs is as fast as one with a few.
    private val merged: List<CharRange> = ranges.merged()

    operator fun contains(symbol: Char): Boolean =
        merged.binarySearch { range -> if (symbol in range) 0 else range.first.compareTo(symbol) } >= 0

    fun inverted(): SymbolSet {
        val starts = listOf(Char.MIN_VALUE.code) + merged.map { it.last.code + 1 }
        val ends = merged.map { it.first.code } + (Char.MAX_VALUE.code + 1)
        val gaps = starts.zip(ends).filter { (start, end) -> start < end }
        return SymbolSet(gaps.map { (start, end) -> start.toChar()..(end - 1).toChar() })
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

private fun List<CharRange>.merged(): List<CharRange> {
    val merged = mutableListOf<CharRange>()
    sortedBy { it.first }.forEach { range ->
        val last = merged.lastOrNull()
        if (last == null || range.first > last.last) {
            merged += range
        } else if (range.last > last.last) {
            merged[merged.lastIndex] = last.first..range.last
        }
    }
    return merged
}
