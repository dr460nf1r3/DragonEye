package org.dr460nf1r3.dragoneye.core.model

import java.text.Normalizer
import java.util.Locale

private const val SHOWN_CHARACTERS = 1_000
private const val READ_CHARACTERS = 5 * SHOWN_CHARACTERS
private const val ELLIPSIS = "…"
private const val EMPTY = "\"\""
private const val LITERAL_EMPTY = """\"\""""

private const val CONTROL_SEQUENCE = """(?:\u001B\[|\u009B)[0-?]*[ -/]*[@-~]"""
private const val SYSTEM_COMMAND = """\u001B\][^\u0007\u001B]*(?:\u0007|\u001B\\)"""
private const val SHORT_SEQUENCE = """\u001B[ -/]*[0-Z\\^-~]"""
private val TERMINAL_CODE = Regex("$CONTROL_SEQUENCE|$SYSTEM_COMMAND|$SHORT_SEQUENCE")

// Some signs of the category "format" have a picture, for example the ones of Arabic numbers.
private const val NOT_HIDDEN = """[\n\r\t\u0600-\u0605\u06DD\u070F\u0890\u0891\u08E2\u200C\u200D]"""
private const val BLANK =
    """\u034F\u115F\u1160\u17B4\u17B5\u180B-\u180F\u2065\u2800\u3164\uFFA0\uFFF0-\uFFF8\x{E0000}-\x{E0FFF}"""
private const val WITHOUT_PICTURE = """(?!$NOT_HIDDEN)[\p{Cc}\p{Cf}\p{Cs}\p{Zl}\p{Zp}$BLANK]"""

// Emojis and the scripts after U+058F need these signs. The alphabets before it do not.
private const val JOINABLE = """[^\u0000-\u058F\u2000-\u200F]"""
private const val JOINER = """(?<!$JOINABLE)[\u200C\u200D]|[\u200C\u200D](?!$JOINABLE)"""
private const val SELECTABLE = """[^\u0000-\u00A8\u00AA-\u00AD\u00AF-\u058F\u2000-\u200F\uFE00-\uFE0F]"""
private const val SELECTOR = """(?<!$SELECTABLE)[\uFE00-\uFE0F](?!\u20E3)"""
private val HIDDEN = Regex("$WITHOUT_PICTURE|$JOINER|$SELECTOR")

private val NOT_ASCII = Regex("""[^\u0000-\u007F]""")
private val DASH = Regex("""[\u2010-\u2015\u2043\u2212\uFE58\uFE63\uFF0D]""")

// The conjoining letters of Hangul are no marks, but a normalization composes them too.
private val MARK = Regex("""[\p{M}\u1100-\u11FF]""")

/**
 * A text of a server that the user reads to find a fault, for example a line of a log. The codes for a terminal are
 * removed. A character that nobody sees or that turns the text is shown as its number, so it cannot hide or change
 * what the line says. [serverText] removes such characters, for a text that only has to be readable.
 */
public fun visibleText(text: String): String = withNumbers(text.replace(TERMINAL_CODE, ""))

/** The start of a [visibleText], because the layout of a text with a megabyte would stop the app. */
public fun visibleStart(text: String): String =
    limited(visibleText(limited(text, READ_CHARACTERS)), SHOWN_CHARACTERS + ELLIPSIS.length)

/**
 * The start of a name or a value, which the user compares with another one or chooses, so two different ones look
 * different. In contrast to [visibleStart], a code for a terminal and each white space are numbers too, except the
 * U+0020 between two words. The same applies to each dash except the one of ASCII, and to the signs that a
 * normalization (NFC) changes, for example an accent after its letter. A backslash is doubled, an empty text is a pair
 * of quotation marks, and a cut has the length of the whole text.
 *
 * Some differences stay hidden: other letters and signs with the same picture, for example of two scripts, a joiner or
 * a variation selector where an emoji or a script needs it, and what is behind the cut if the length is equal.
 */
public fun visibleName(text: String): String {
    val start = limited(text, READ_CHARACTERS)
    val picture =
        when (start) {
            "" -> {
                EMPTY
            }

            EMPTY -> {
                LITERAL_EMPTY
            }

            else -> {
                val words = start.trim()
                val before = start.takeWhile { it.isWhitespace() }
                val after = start.drop(before.length + words.length)
                val shown = words.replace(oldValue = "\\", newValue = "\\\\").withSpacesAsNumbers(except = " ")
                before.withSpacesAsNumbers() + withNumbers(shown.withTwinsAsNumbers()) + after.withSpacesAsNumbers()
            }
        }
    return cut(picture = picture, text = text)
}

/**
 * The start of a query. The white space at its ends has no effect and is not there. A line break, a tab and a backslash
 * stay as they are, because they belong to the language of the query. Everything else is as in [visibleName].
 */
public fun visibleQuery(text: String): String {
    val query = text.trim()
    val start = limited(query, READ_CHARACTERS).replace(oldValue = "\r\n", newValue = "\n")
    return cut(picture = withNumbers(start.withSpacesAsNumbers(except = " \n\t").withTwinsAsNumbers()), text = query)
}

private fun withNumbers(text: String): String = text.replace(HIDDEN) { it.value.asNumber() }

private fun String.withSpacesAsNumbers(except: String = ""): String =
    map { if (it.isWhitespace() && it !in except) numberOf(it.code) else "$it" }.joinToString("")

private fun String.withTwinsAsNumbers(): String {
    val single =
        replace(DASH) { it.value.asNumber() }.replace(NOT_ASCII) {
            if (it.value.isNormal()) it.value else it.value.asNumber()
        }
    return if (single.isNormal()) single else single.replace(MARK) { it.value.asNumber() }
}

private fun String.isNormal(): Boolean = Normalizer.isNormalized(this, Normalizer.Form.NFC)

private fun String.asNumber(): String = numberOf(codePointAt(0))

private fun cut(
    picture: String,
    text: String,
): String =
    if (picture.length <= SHOWN_CHARACTERS) {
        picture
    } else {
        limited(picture, SHOWN_CHARACTERS + ELLIPSIS.length) + " [${text.length}]"
    }

private fun numberOf(sign: Int): String =
    (if (Character.isBmpCodePoint(sign)) "\\u%04X" else "\\U%08X").format(Locale.ROOT, sign)
