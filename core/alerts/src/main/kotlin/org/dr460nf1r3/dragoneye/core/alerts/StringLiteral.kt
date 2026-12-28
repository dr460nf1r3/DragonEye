package org.dr460nf1r3.dragoneye.core.alerts

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException

private const val HEXADECIMAL = 16
private const val OCTAL = 8
private const val UNKNOWN = "\uFFFD"
private val HALVES = Character.MIN_SURROGATE.code..Character.MAX_SURROGATE.code

// The numbers are a byte, a character of Unicode, or a byte in the octal system up to 377.
private val PART =
    Regex("""\\(?:x([0-9a-fA-F]{2})|u([0-9a-fA-F]{4})|U([0-9a-fA-F]{8})|([0-3][0-7]{2})|([abfnrtv\\"']))|[^\\\n]+""")
private val CONTROLS =
    mapOf(
        "a" to "\u0007",
        "b" to "\b",
        "f" to "\u000C",
        "n" to "\n",
        "r" to "\r",
        "t" to "\t",
        "v" to "\u000B",
        "\\" to "\\",
    )

/** The [text] as a string of PromQL and LogQL, with its quotes. */
public fun literalOf(text: String): String {
    val escaped =
        text
            .replace(oldValue = "\\", newValue = "\\\\")
            .replace(oldValue = "\"", newValue = "\\\"")
            .replace(oldValue = "\n", newValue = "\\n")
    return "\"$escaped\""
}

/** The text in a string of PromQL or LogQL. Null if Prometheus and Loki refuse the string. */
public fun textOfLiteral(literal: String): String? {
    val quote = literal.take(1)
    val inside = literal.drop(1).dropLast(1)
    return when {
        literal.length < 2 || !literal.endsWith(quote) -> null
        quote == "`" -> inside.takeIf { quote !in it }
        quote == "\"" || quote == "'" -> unescaped(inside, quote)
        else -> null
    }
}

private fun unescaped(
    text: String,
    quote: String,
): String? {
    val parts = PART.findAll(text).toList()
    val bytes = parts.mapNotNull { bytesOf(it, quote) }
    val isComplete = parts.sumOf { it.value.length } == text.length && bytes.size == parts.size
    return if (isComplete) textOf(bytes) else null
}

private fun bytesOf(
    part: MatchResult,
    quote: String,
): ByteArray? {
    val (byte, short, long, octal, sign) = part.destructured
    return when {
        byte.isNotEmpty() -> byteArrayOf(byte.toInt(HEXADECIMAL).toByte())
        octal.isNotEmpty() -> byteArrayOf(octal.toInt(OCTAL).toByte())
        sign.isNotEmpty() -> (CONTROLS[sign] ?: quote.takeIf { it == sign })?.toByteArray()
        part.value.startsWith("\\") -> characterOf((short + long).toLong(HEXADECIMAL))
        else -> part.value.takeIf { quote !in it }?.toByteArray()
    }
}

// Half of a pair is not a character, and Prometheus puts the sign for an unknown one in its place.
private fun characterOf(code: Long): ByteArray? =
    code
        .takeIf { it <= Character.MAX_CODE_POINT }
        ?.let { if (it in HALVES) UNKNOWN else Character.toString(it.toInt()) }
        ?.toByteArray()

// An escape can be one byte of a character, so all bytes are joined before they are text again.
private fun textOf(bytes: List<ByteArray>): String? {
    val all = ByteBuffer.allocate(bytes.sumOf { it.size })
    bytes.forEach(all::put)
    return try {
        Charsets.UTF_8
            .newDecoder()
            .decode(all.flip())
            .toString()
    } catch (_: CharacterCodingException) {
        null
    }
}
