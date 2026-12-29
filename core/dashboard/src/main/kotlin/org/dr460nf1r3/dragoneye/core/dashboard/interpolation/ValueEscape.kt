package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import java.net.URLDecoder
import java.net.URLEncoder

private const val BACKSLASH = """\"""
private const val QUOTE = "\""
private val PATTERN_SIGN = Regex("""[\\^$*+?.()|\[\]\{\}/]""")

// The white space is the one of `\s` in JavaScript.
private val LUCENE_SIGN = Regex("""[!*+\-=<>&|()\[\]\{\}^~?:\\/"\t\n\x0B\f\r\p{Z}\uFEFF]""")

// The other codes contain the sign `&`, so it must be the first one.
private val HTML_CODES = mapOf("&" to "&amp;", "<" to "&lt;", ">" to "&gt;", "'" to "&#39;", QUOTE to "&quot;")

// The signs that `encodeURI` keeps and `encodeURIComponent` does not keep.
private val KEPT_IN_LINK = listOf(";", "/", "?", ":", "@", "&", "=", "+", "$", ",", "#").associateBy(::encode)

/** Ported from packages/grafana-data/src/text/string.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun escapePattern(value: String): String = PATTERN_SIGN.replace(value) { sign -> "\\${sign.value}" }

/** Lucene must not see a number as a text, so a number stays as it is. */
internal fun escapeLucene(value: String): String =
    if (value.toDoubleOrNull() == null) LUCENE_SIGN.replace(value) { sign -> "\\${sign.value}" } else value

/** Ported from packages/grafana-data/src/text/sanitize.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun escapeHtml(value: String): String =
    HTML_CODES.entries.fold(value) { text, (sign, code) -> text.replace(sign, newValue = code) }

/** The [value] as a string between the [quote]. Grafana does not escape a backslash and a line end here. */
internal fun quoted(
    value: String,
    quote: Char,
): String {
    val codes = mapOf('\\' to """\\""", quote to "\\$quote", '\n' to """\n""", '\r' to """\r""")
    return value.map { codes[it] ?: "$it" }.joinToString("", prefix = "$quote", postfix = "$quote")
}

internal fun escapeSql(value: String): String =
    value.replace("'", newValue = "''").replace(QUOTE, newValue = BACKSLASH + QUOTE)

// `URLEncoder` is for forms and differs from `encodeURIComponent`, which Grafana uses, in these signs.
internal fun encode(value: String): String =
    URLEncoder
        .encode(value, Charsets.UTF_8)
        .replace("+", newValue = "%20")
        .replace("*", newValue = "%2A")
        .replace("%7E", newValue = "~")

/** For a complete link, so the signs between its parts stay. */
internal fun encodeLink(value: String): String =
    KEPT_IN_LINK.entries.fold(encode(value)) { text, (code, sign) -> text.replace(code, newValue = sign) }

/** The text itself if it has a `%` that is no code. Each user who can write a link can write such a text. */
internal fun decode(text: String): String =
    try {
        URLDecoder.decode(text, Charsets.UTF_8)
    } catch (_: IllegalArgumentException) {
        text
    }
