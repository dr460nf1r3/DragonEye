package org.dr460nf1r3.dragoneye.core.model

import java.lang.Character.UnicodeScript
import java.text.Normalizer

// A sign without a picture does not end a word, because the user reads the letters on both sides as one.
private val WORD = Regex("""[\p{L}\p{M}\p{N}\p{Cf}]+""")
private val LETTER = Regex("""\p{L}""")
private val ALPHABETS = setOf(UnicodeScript.LATIN, UnicodeScript.CYRILLIC, UnicodeScript.GREEK)

// The idea and most letters are from the Unicode standard UTS 39. A letter with an accent counts as its base.
// They are numbers here, because nobody can review their pictures.
private const val CYRILLIC =
    "\u0410\u0412\u0415\u0405\u0406\u0408\u041A\u041C\u041D\u041E\u0420\u0421\u0422\u0423\u04AE\u0425" +
        "\u051A\u051C\u04C0\u0430\u0441\u0435\u0455\u0456\u0458\u04BB\u0501\u043E\u0440\u051B\u0443\u04AF" +
        "\u0445\u051D\u04CF"
private const val GREEK =
    "\u0391\u0392\u0395\u0396\u0397\u0399\u039A\u039C\u039D\u039F\u03A1\u03A4\u03A5\u03A7\u03F9\u03B1" +
        "\u03B3\u03B9\u03BD\u03BF\u03C1\u03C5\u03F2\u03F3"
private val IMITATIONS = (CYRILLIC + GREEK).toSet()

/**
 * Replaces each letter of Cyrillic and Greek that looks like a Latin one, but only in a word with letters of several
 * alphabets. A name in one alphabet thus stays readable.
 */
internal fun String.withoutImitations(write: (String) -> String): String =
    replace(WORD) { word ->
        if (word.value.isMixed()) {
            word.value.replace(LETTER) { if (it.value.isImitation()) write(it.value) else it.value }
        } else {
            word.value
        }
    }

private fun String.isMixed(): Boolean =
    LETTER
        .findAll(this)
        .mapNotNull { it.value.alphabet() }
        .distinct()
        .count() > 1

private fun String.alphabet(): UnicodeScript? = UnicodeScript.of(codePointAt(0)).takeIf(ALPHABETS::contains)

private fun String.isImitation(): Boolean = Normalizer.normalize(this, Normalizer.Form.NFD).first() in IMITATIONS
