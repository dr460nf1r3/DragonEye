package org.dr460nf1r3.dragoneye.core.transform.standard

import java.text.Normalizer

// The order that Unicode gives these signs, all of them before the digits.
private const val SIGNS = " _-,;:!?.'\"()[]{}@*/\\&#%`^+<=>|~$"
private const val LAST_ASCII = '\u007f'
private val MARKS = Regex("""\p{Mn}+""")

/**
 * A text whose plain order is that of `Intl.Collator` with the sensitivity `base`, so upper case and accents make no
 * difference. The collator of Java has another order for spaces and signs than the one of Android.
 */
internal fun sortText(text: String): String {
    val letters =
        if (text.all {
                it <= LAST_ASCII
            }
        ) {
            text
        } else {
            Normalizer.normalize(text, Normalizer.Form.NFD).replace(MARKS, "")
        }
    return String(CharArray(letters.length) { letters[it].sortSign() })
}

private fun Char.sortSign(): Char {
    val place = SIGNS.indexOf(this)
    return if (place < 0) lowercaseChar() else Char(place + 1)
}
