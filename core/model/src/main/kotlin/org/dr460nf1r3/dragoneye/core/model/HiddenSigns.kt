package org.dr460nf1r3.dragoneye.core.model

import java.util.Locale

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

/**
 * Each sign that nobody sees or that turns the text around it. It can make two names look equal. This is the only such
 * rule of the app, so each function for a text of a server uses it.
 */
internal val HIDDEN_SIGN = Regex("$WITHOUT_PICTURE|$JOINER|$SELECTOR")

/** For a text that the app refuses instead of showing its hidden signs. Line breaks and tabs are none. */
public fun hasHiddenSign(text: String): Boolean = HIDDEN_SIGN.containsMatchIn(text)

internal fun withNumbers(text: String): String = text.replace(HIDDEN_SIGN) { it.value.asNumber() }

internal fun String.asNumber(): String = numberOf(codePointAt(0))

internal fun numberOf(sign: Int): String =
    (if (Character.isBmpCodePoint(sign)) "\\u%04X" else "\\U%08X").format(Locale.ROOT, sign)
