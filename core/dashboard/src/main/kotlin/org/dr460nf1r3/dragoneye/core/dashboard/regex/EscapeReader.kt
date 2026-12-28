package org.dr460nf1r3.dragoneye.core.dashboard.regex

private const val BACKSLASH = '\\'
private const val HEX = 16
private const val OCTAL = 8

// A control sign has the last five bits of its letter.
private const val CONTROL_BITS = 0x1f

private val HEX_CODE = Regex("""x([0-9A-Fa-f]{2})|u([0-9A-Fa-f]{4})""")
private val OCTAL_CODE = Regex("""[0-3][0-7]{0,2}|[4-7][0-7]?""")
private val CONTROL = Regex("""c([A-Za-z])""")
private val CONTROL_IN_SET = Regex("""c([A-Za-z0-9_])""")
private val NUMBER = Regex("""[1-9][0-9]*""")

private val CLASSES =
    mapOf(
        'd' to DIGITS,
        'D' to DIGITS.inverted(),
        's' to SPACES,
        'S' to SPACES.inverted(),
        'w' to WORD_SIGNS,
        'W' to WORD_SIGNS.inverted(),
    )

private val SIGNS = mapOf('f' to '\u000c', 'n' to '\n', 'r' to '\r', 't' to '\t', 'v' to '\u000b')

internal class EscapeReader(
    private val cursor: PatternCursor,
    private val groups: PatternGroups,
) {
    /** The escape at the cursor, outside of a set. */
    fun next(): Escape {
        cursor.next()
        return when {
            cursor.skip("b") -> Escape.Border(isInverted = false)
            cursor.skip("B") -> Escape.Border(isInverted = true)
            groups.names.isNotEmpty() && cursor.skip("k") -> named()
            else -> numbered() ?: Escape.Set(symbols(CONTROL))
        }
    }

    /** One sign or class of a set. */
    fun member(): SymbolSet {
        val sign = cursor.next()
        return when {
            sign != BACKSLASH -> setOf(sign)
            cursor.skip("b") -> setOf('\b')
            else -> symbols(CONTROL_IN_SET)
        }
    }

    private fun named(): Escape {
        if (!cursor.skip("<")) throw PatternProblem()
        val name = cursor.nameAhead()
        cursor.skip("$name>")
        return Escape.Group(groups.names[name] ?: throw PatternProblem())
    }

    // A number without a group is the code of a sign.
    private fun numbered(): Escape? {
        val number = cursor.ahead(NUMBER)?.toIntOrNull()?.takeIf { it <= groups.count } ?: return null
        cursor.skip(NUMBER)
        return Escape.Group(number)
    }

    private fun symbols(control: Regex): SymbolSet {
        val code = cursor.skip(HEX_CODE)?.run { groupValues.drop(1).first(String::isNotEmpty).toInt(HEX) }
        val octal = if (code == null) cursor.skip(OCTAL_CODE)?.run { value.toInt(OCTAL) } else null
        val letter = if (code ?: octal == null) cursor.skip(control)?.run { groupValues.last().single().code } else null
        val found = code ?: octal ?: letter?.and(CONTROL_BITS)
        return if (found == null) plain() else setOf(found.toChar())
    }

    // The backslash is a text before a "c" that has no letter, and the "c" comes next.
    private fun plain(): SymbolSet {
        if (cursor.peek() == 'c') return setOf(BACKSLASH)
        val sign = cursor.next()
        if (sign == 'k' && groups.names.isNotEmpty()) throw PatternProblem()
        return CLASSES[sign] ?: setOf(SIGNS[sign] ?: sign)
    }

    private fun setOf(sign: Char) = SymbolSet(listOf(sign..sign))
}
