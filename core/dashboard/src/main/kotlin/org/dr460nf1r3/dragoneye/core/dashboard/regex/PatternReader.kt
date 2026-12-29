package org.dr460nf1r3.dragoneye.core.dashboard.regex

// Each level needs the stack of the thread.
private const val MAX_DEPTH = 200

/**
 * Reads a pattern with the grammar of ECMAScript 2025 for a pattern without the flags `u` and `v`, which Grafana does
 * not permit. This includes the additions of its annex B for web browsers.
 */
internal class PatternReader(
    pattern: String,
    private val flags: PatternFlags,
    groups: PatternGroups,
) {
    private val cursor = PatternCursor(pattern)
    private val escapes = EscapeReader(cursor, groups)
    private val sets = SetReader(cursor, escapes, flags)
    private var opened = 0
    private var depth = 0

    fun read(): PatternNode = choice().also { if (!cursor.isAtEnd) throw PatternProblem() }

    private fun choice(): PatternNode {
        if (++depth > MAX_DEPTH) throw PatternProblem()
        val options = mutableListOf(sequence())
        while (cursor.skip("|")) options += sequence()
        depth--
        return options.singleOrNull() ?: PatternNode.Choice(options)
    }

    private fun sequence(): PatternNode {
        val parts = mutableListOf<PatternNode>()
        while (!cursor.isAtEnd && cursor.peek() != '|' && cursor.peek() != ')') parts += repeated()
        return PatternNode.Sequence(parts)
    }

    private fun repeated(): PatternNode {
        val first = opened + 1
        val content = part()
        val times = cursor.times() ?: return content
        val isRepeatable = content !is PatternNode.Edge && (content as? PatternNode.Look)?.isAhead != false
        if (!isRepeatable) throw PatternProblem()
        return PatternNode.Repeat(content, times, groups = first..opened)
    }

    private fun part(): PatternNode =
        when (cursor.peek()) {
            '^' -> cursor.skipTo(PatternNode.Edge(startTest(flags.isMultiline)))
            '$' -> cursor.skipTo(PatternNode.Edge(endTest(flags.isMultiline)))
            '.' -> cursor.skipTo(anySign())
            '(' -> group()
            '[' -> sets.next()
            '\\' -> escaped()
            '*', '+', '?' -> throw PatternProblem()
            '{' -> if (cursor.times() == null) literal(cursor.next()) else throw PatternProblem()
            else -> literal(cursor.next())
        }

    private fun anySign(): PatternNode {
        val excluded = if (flags.hasDotForLineEnds) SymbolSet(emptyList()) else LINE_ENDS
        return PatternNode.Symbol(excluded.toTest(isIgnoringCase = false, isInverted = true))
    }

    private fun group(): PatternNode {
        val node =
            when {
                cursor.skip("(?:") -> choice()
                cursor.skip("(?=") -> PatternNode.Look(choice(), isAhead = true, isNegative = false)
                cursor.skip("(?!") -> PatternNode.Look(choice(), isAhead = true, isNegative = true)
                cursor.skip("(?<=") -> PatternNode.Look(choice(), isAhead = false, isNegative = false)
                cursor.skip("(?<!") -> PatternNode.Look(choice(), isAhead = false, isNegative = true)
                cursor.skip("(?<") -> named()
                cursor.skip("(?") -> throw PatternProblem()
                else -> cursor.skip("(").run { numbered() }
            }
        if (!cursor.skip(")")) throw PatternProblem()
        return node
    }

    private fun named(): PatternNode {
        cursor.skip("${cursor.nameAhead()}>")
        return numbered()
    }

    private fun numbered(): PatternNode {
        val number = ++opened
        return PatternNode.Group(number, choice())
    }

    private fun escaped(): PatternNode =
        when (val escape = escapes.next()) {
            is Escape.Border -> PatternNode.Edge(borderTest(escape.isInverted))
            is Escape.Group -> PatternNode.Reference(escape.number)
            is Escape.Set -> PatternNode.Symbol(escape.symbols.toTest(flags.isIgnoringCase))
        }

    private fun literal(sign: Char) = PatternNode.Symbol(SymbolSet(listOf(sign..sign)).toTest(flags.isIgnoringCase))
}
