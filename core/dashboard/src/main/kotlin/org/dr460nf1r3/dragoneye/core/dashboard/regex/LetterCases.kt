package org.dr460nf1r3.dragoneye.core.dashboard.regex

private const val ASCII_END = 0x80

/** Which letters are the same for the flag `i`, by the operation Canonicalize of ECMAScript without the flag `u`. */
internal object LetterCases {
    private val variants: Map<Char, List<Char>> by lazy {
        (Char.MIN_VALUE..Char.MAX_VALUE).groupBy(::capitalOf).filterValues { it.size > 1 }
    }

    // A letter such as ß, whose capital has two signs, stays as it is. An ASCII letter never equals another one.
    fun capitalOf(symbol: Char): Char {
        val capital = symbol.uppercase().singleOrNull() ?: symbol
        return if (symbol.code >= ASCII_END && capital.code < ASCII_END) symbol else capital
    }

    fun variantsOf(symbol: Char): List<Char> = variants[capitalOf(symbol)] ?: listOf(symbol)
}
