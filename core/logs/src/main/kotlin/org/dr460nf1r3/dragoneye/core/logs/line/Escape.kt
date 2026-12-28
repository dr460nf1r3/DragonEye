package org.dr460nf1r3.dragoneye.core.logs.line

private const val HEX = 16
private const val HEX_DIGITS = 4

/** An unknown escape stays as it is, because a path of Windows often has a backslash that is not escaped. */
internal fun unescaped(text: String): String =
    buildString {
        var index = 0
        while (index < text.length) {
            val escape = if (text[index] == '\\') escapeAt(text, index + 1) else null
            append(escape?.character ?: text[index])
            index += escape?.length ?: 1
        }
    }

private data class Escape(
    val character: Char,
    val length: Int,
)

private fun escapeAt(
    text: String,
    index: Int,
): Escape? =
    when (val code = text.getOrNull(index)) {
        '"', '\\' -> Escape(character = code, length = 2)
        'n' -> Escape(character = '\n', length = 2)
        't' -> Escape(character = '\t', length = 2)
        'r' -> Escape(character = '\r', length = 2)
        'u' -> hexAt(text, index + 1)?.let { Escape(character = it.toChar(), length = 2 + HEX_DIGITS) }
        else -> null
    }

private fun hexAt(
    text: String,
    index: Int,
): Int? =
    text
        .substring(startIndex = index, endIndex = (index + HEX_DIGITS).coerceAtMost(text.length))
        .takeIf { digits -> digits.length == HEX_DIGITS && digits.all { it.digitToIntOrNull(HEX) != null } }
        ?.toInt(HEX)
