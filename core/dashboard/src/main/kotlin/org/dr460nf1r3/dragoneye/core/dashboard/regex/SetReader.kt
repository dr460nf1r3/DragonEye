package org.dr460nf1r3.dragoneye.core.dashboard.regex

/** Reads the signs between two brackets. */
internal class SetReader(
    private val cursor: PatternCursor,
    private val escapes: EscapeReader,
    private val flags: PatternFlags,
) {
    fun next(): PatternNode {
        cursor.next()
        val isInverted = cursor.skip("^")
        val ranges = mutableSetOf<CharRange>()
        while (cursor.peek() != ']') {
            val first = escapes.member()
            val isRange = cursor.peek() == '-' && cursor.peek(1) != ']'
            ranges += if (isRange) cursor.skipTo(first).upTo(escapes.member()) else first.ranges
        }
        cursor.next()
        return PatternNode.Symbol(SymbolSet(ranges.toList()).toTest(flags.isIgnoringCase, isInverted))
    }

    // A class such as \d has no first and no last sign, so the hyphen next to it is a text.
    private fun SymbolSet.upTo(last: SymbolSet): List<CharRange> {
        val start = single
        val end = last.single
        return when {
            start == null || end == null -> ranges + last.ranges + listOf('-'..'-')
            start > end -> throw PatternProblem()
            else -> listOf(start..end)
        }
    }
}
