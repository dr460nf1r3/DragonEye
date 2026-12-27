package org.dr460nf1r3.dragoneye.core.query.lezer

private const val BASE = 46
private const val START = 32
private const val QUOTE = 34
private const val BACKSLASH = 92
private const val BIG_VALUE = '~'

/**
 * The first number is the length. The text has neither a quote nor a backslash, and a digit from the upper half ends a
 * number.
 * Ported from `src/decode.ts` of `@lezer/lr` 1.4.10 (MIT).
 */
internal fun decodeTable(text: String): IntArray {
    val numbers = mutableListOf<Int>()
    var value = 0
    text.forEach { character ->
        val digit = digitOf(character)
        when {
            character == BIG_VALUE -> numbers += END
            digit >= BASE -> numbers += value + digit - BASE
            else -> value = (value + digit) * BASE
        }
        if (character == BIG_VALUE || digit >= BASE) value = 0
    }
    return numbers.drop(1).toIntArray().also { check(it.size == numbers.first()) { "The table is not complete" } }
}

private fun digitOf(character: Char): Int {
    val code = character.code
    val gaps = listOf(QUOTE, BACKSLASH).count { code >= it }
    return code - gaps - START
}
