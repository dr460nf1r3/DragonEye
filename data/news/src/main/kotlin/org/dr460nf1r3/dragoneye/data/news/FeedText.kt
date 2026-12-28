package org.dr460nf1r3.dragoneye.data.news

import java.nio.charset.Charset
import java.nio.charset.IllegalCharsetNameException
import java.nio.charset.UnsupportedCharsetException
import java.time.DateTimeException
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

private const val START = 200
private const val DECLARATION = "<?xml"
private const val LARGEST_CODE_POINT = 0x10FFFF
private const val HEXADECIMAL = 16
private val ENCODING = Regex("""^\s*<\?xml[^>]*encoding\s*=\s*["']([\w.:-]+)["']""")

// The bytes of each mark as characters of ISO 8859-1.
private val MARKS =
    mapOf(
        "\u00EF\u00BB\u00BF" to Charsets.UTF_8,
        "\u00FE\u00FF" to Charsets.UTF_16BE,
        "\u00FF\u00FE" to Charsets.UTF_16LE,
    )

// An open tag hides the rest, as in a browser. Without it, the search for the end starts again at each tag.
private val INVISIBLE = Regex("""(?is)<(script|style)\b.*?(</\1\s*>|\z)|<!--.*?(-->|\z)""")
private val BREAK = Regex("""(?i)</?(p|br|div|li|ul|ol|tr|td|h[1-6]|blockquote|pre)\b[^>]*(>|$)""")
private val TAG = Regex("""</?[a-zA-Z!][^>]*(>|$)""")
private val ENTITY = Regex("""&(#[xX]?[0-9a-fA-F]+|[a-zA-Z]+);""")

// A half of a character is no text, and a parser can make one from a wrong number.
private val SPACE = Regex("""[\s\p{Cntrl}\p{Cs}\u00a0]+""")

private val DATES = listOf(DateTimeFormatter.RFC_1123_DATE_TIME, DateTimeFormatter.ISO_OFFSET_DATE_TIME)

private val NAMED_ENTITIES =
    mapOf(
        "amp" to "&",
        "lt" to "<",
        "gt" to ">",
        "quot" to "\"",
        "apos" to "'",
        "nbsp" to " ",
        "lsquo" to "‘",
        "rsquo" to "’",
        "ldquo" to "“",
        "rdquo" to "”",
        "bdquo" to "„",
        "laquo" to "«",
        "raquo" to "»",
        "hellip" to "…",
        "ndash" to "–",
        "mdash" to "—",
        "bull" to "•",
        "middot" to "·",
        "copy" to "©",
        "reg" to "®",
        "trade" to "™",
        "euro" to "€",
        "auml" to "ä",
        "ouml" to "ö",
        "uuml" to "ü",
        "Auml" to "Ä",
        "Ouml" to "Ö",
        "Uuml" to "Ü",
        "szlig" to "ß",
    )

/** The text of an answer. Its byte order mark is the strongest, then the server, then the document itself. */
internal fun decoded(
    bytes: ByteArray,
    declared: Charset?,
): String {
    val start = String(bytes.copyOf(minOf(a = bytes.size, b = START)), Charsets.ISO_8859_1)
    val marked = MARKS.entries.find { (mark, _) -> start.startsWith(mark) }?.value
    return String(bytes, marked ?: declared ?: named(start) ?: Charsets.UTF_8).removePrefix("\uFEFF")
}

// A document whose first line is readable here has one byte for each of these characters, also if it names UTF-16.
private fun named(start: String): Charset? {
    val charset = ENCODING.find(start)?.run { charsetOf(groupValues.last()) } ?: return null
    return charset.takeIf { String(DECLARATION.toByteArray(Charsets.ISO_8859_1), it) == DECLARATION }
}

private fun charsetOf(name: String): Charset? =
    try {
        Charset.forName(name)
    } catch (_: IllegalCharsetNameException) {
        null
    } catch (_: UnsupportedCharsetException) {
        null
    }

/**
 * The text of a page without its tags, in one line. Scripts and styles are no text.
 *
 * Ported from public/app/plugins/panel/news/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun plainText(markup: String): String =
    markup
        .replace(INVISIBLE, " ")
        .replace(BREAK, " ")
        .replace(TAG, "")
        .replace(ENTITY) { entity -> characterOf(entity.groupValues.last()) ?: entity.value }
        .replace(SPACE, " ")
        .trim()

private fun characterOf(entity: String): String? {
    val number =
        when {
            entity.startsWith("#x", ignoreCase = true) -> entity.drop(2).toIntOrNull(HEXADECIMAL)
            entity.startsWith("#") -> entity.drop(1).toIntOrNull()
            else -> return NAMED_ENTITIES[entity]
        }
    return number?.takeIf { it in 1..LARGEST_CODE_POINT }?.let { String(Character.toChars(it)) }
}

/** RSS and Atom have different notations. Null if the [text] has neither. */
internal fun feedDate(text: String): Instant? =
    DATES.firstNotNullOfOrNull { format ->
        try {
            OffsetDateTime.parse(text, format).toInstant()
        } catch (_: DateTimeException) {
            null
        }
    }
