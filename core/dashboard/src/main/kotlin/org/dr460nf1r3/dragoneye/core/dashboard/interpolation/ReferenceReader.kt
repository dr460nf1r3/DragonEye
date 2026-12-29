package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

private const val NOTHING = -1

/**
 * Finds the references of a [text]. The text comes from the server, so the reader looks at each sign only a few times,
 * also if a reference has no end.
 *
 * Ported from the pattern `VARIABLE_REGEX` in `packages/scenes/src/variables/constants.ts` of Grafana Scenes 9.3.0
 * (Apache-2.0).
 */
internal class ReferenceReader(
    private val text: String,
) {
    /** How many signs the reader looked at. */
    var steps: Int = 0
        private set

    // The next place of a sign, which stays correct until the reader is behind it.
    private val places = mutableMapOf<Char, Int>()

    // The end of the path behind each bracket. Another reference can start in the text between two brackets.
    private val ends = mutableMapOf<Int, Int>()

    /** Null if no reference starts at the [index]. */
    fun read(index: Int): Found? =
        when {
            text.startsWith("\${", index) -> inBraces(index)
            text.startsWith("[[", index) -> inBrackets(index)
            text[index] == '$' -> wordAfter(index + 1)?.let { Found(Reference(it, null, null), index + 1 + it.length) }
            else -> null
        }

    private fun inBrackets(index: Int): Found? {
        val name = wordAfter(index + 2) ?: return null
        val afterName = index + 2 + name.length
        val format = if (text.getOrNull(afterName) == ':') wordAfter(afterName + 1) else null
        val end = afterName + (format?.run { length + 1 } ?: 0)
        return if (text.startsWith("]]", end)) Found(Reference(name, null, format), end + 2) else null
    }

    private fun inBraces(index: Int): Found? {
        val name = wordAfter(index + 2) ?: return null
        val afterName = index + 2 + name.length
        val afterPath = pathEnd(afterName)
        val close = if (text.getOrNull(afterPath) == ':') next('}', afterPath + 1) else afterPath
        val format = if (close > afterPath + 1) text.substring(startIndex = afterPath + 1, endIndex = close) else null
        return if (text.getOrNull(close) == '}' && (close == afterPath || format != null)) {
            Found(Reference(name, pathIn(start = afterName, end = afterPath), format), close + 1)
        } else {
            null
        }
    }

    private fun wordAfter(start: Int): String? {
        var end = start
        while (end < text.length && text[end].isWordSign()) end += 1
        steps += end - start + 1
        return text.substring(startIndex = start, endIndex = end).ifEmpty { null }
    }

    private fun pathEnd(start: Int): Int {
        val seen = mutableListOf<Int>()
        var end = start
        var after = partEnd(end)
        while (after != NOTHING && end !in ends) {
            seen += end
            end = after
            after = partEnd(end)
        }
        return (ends[end] ?: end).also { last -> seen.forEach { ends[it] = last } }
    }

    // The end of the part of a path that starts here, for example `.a.b`, `["a"]` or `[0]`.
    private fun partEnd(start: Int): Int {
        steps += 1
        val quote = text.getOrNull(start + 1)
        return when {
            text.getOrNull(start) == '.' -> {
                dotsEnd(start + 1)
            }

            text.getOrNull(start) != '[' -> {
                NOTHING
            }

            quote == '"' || quote == '\'' -> {
                next(quote, start + 2).let {
                    if (text.startsWith("]", it + 1)) it + 2 else NOTHING
                }
            }

            else -> {
                listOf(']', '"', '\'').minOf { next(it, start + 1) }.let {
                    if (text.startsWith("]", it)) it + 1 else NOTHING
                }
            }
        }
    }

    private fun dotsEnd(start: Int): Int {
        var end = start
        while (end < text.length && text[end] !in NOT_IN_A_PART) end += 1
        steps += end - start
        return if (end == start) NOTHING else end
    }

    // The length of the text if the sign does not come again.
    private fun next(
        sign: Char,
        from: Int,
    ): Int {
        val known = places[sign] ?: NOTHING
        if (known >= from) return known
        val found = text.indexOf(sign, from).let { if (it < 0) text.length else it }
        steps += found - from + 1
        places[sign] = found
        return found
    }

    private fun pathIn(
        start: Int,
        end: Int,
    ): FieldPath? {
        val parts = mutableListOf<String>()
        var index = start
        while (index < end) {
            val sign = text[index + 1]
            val after =
                when {
                    text[index] == '.' -> text.indexOf('[', index).takeIf { it in index..<end } ?: end
                    sign == '"' || sign == '\'' -> text.indexOf(sign, index + 2) + 2
                    else -> text.indexOf(']', index) + 1
                }
            val part = text.substring(startIndex = index + 1, endIndex = after)
            if (text[index] == '.') part.split('.').filterTo(parts) { it.isNotEmpty() } else parts += part.unquoted()
            index = after
        }
        steps += end - start
        return if (start == end) null else FieldPath(parts, hasBracket = text[start] == '[')
    }

    /** The [end] is the place after the reference. */
    data class Found(
        val reference: Reference,
        val end: Int,
    )

    private companion object {
        const val NOT_IN_A_PART = ":^{}[]"
    }
}

private fun String.unquoted(): String {
    val inner = dropLast(1)
    val isQuoted = inner.firstOrNull() == '"' || inner.firstOrNull() == '\''
    return if (isQuoted) inner.drop(1).dropLast(1) else inner
}

private fun Char.isWordSign(): Boolean = this in 'a'..'z' || this in 'A'..'Z' || this in '0'..'9' || this == '_'
