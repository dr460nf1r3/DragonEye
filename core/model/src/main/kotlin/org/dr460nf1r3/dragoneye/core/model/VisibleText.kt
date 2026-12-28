package org.dr460nf1r3.dragoneye.core.model

import java.util.Locale

private const val SHOWN_CHARACTERS = 1_000
private const val READ_CHARACTERS = 5 * SHOWN_CHARACTERS
private const val ELLIPSIS = "…"
private const val EMPTY = "\"\""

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
 * The start of a name, a value or a query, which the user compares with another one or chooses. In contrast to
 * [visibleStart], it leaves nothing out: a code for a terminal and the white space at both ends are numbers too, and an
 * empty text is a pair of quotation marks.
 */
public fun visibleName(text: String): String {
    val start = limited(text, READ_CHARACTERS)
    val name = start.trimStart()
    val middle = name.trimEnd()
    val before = start.take(start.length - name.length)
    val shown = before.asNumbers() + withNumbers(middle) + name.drop(middle.length).asNumbers()
    return limited(shown.ifEmpty { EMPTY }, SHOWN_CHARACTERS + ELLIPSIS.length)
}

private fun withNumbers(text: String): String = text.replace(HIDDEN) { numberOf(it.value.codePointAt(0)) }

private fun String.asNumbers(): String = map { numberOf(it.code) }.joinToString("")

private fun numberOf(sign: Int): String =
    (if (Character.isBmpCodePoint(sign)) "\\u%04X" else "\\U%08X").format(Locale.ROOT, sign)
