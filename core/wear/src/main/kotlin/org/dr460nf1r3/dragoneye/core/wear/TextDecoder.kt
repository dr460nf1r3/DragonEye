package org.dr460nf1r3.dragoneye.core.wear

import java.text.Normalizer

private const val MAX_FORMS = 8
private const val HEX = 16

// The mark and two digits.
private const val ENCODED_BYTE = 3

private val INVISIBLE = Regex("""\p{Cf}+""")
private val PERCENT = Regex("(?:%[0-9A-Fa-f][0-9A-Fa-f])+")
private val QUOTED = Regex("(?:=[0-9A-Fa-f][0-9A-Fa-f])+")
private val ESCAPE = Regex("""\\(?:u([0-9A-Fa-f]{4})|x([0-9A-Fa-f]{2}))""")
private val ENTITY = Regex("&(?:#([0-9]{1,7})|#[xX]([0-9A-Fa-f]{1,6})|(amp|period|sol|colon));")
private val NAMED = mapOf("amp" to "&", "period" to ".", "sol" to "/", "colon" to ":")

/**
 * The [text] and each form of it that a decoder can make, in lower case. The last one is null if there are more of them
 * than anybody writes, so nobody knows what the text says.
 */
internal fun spellingsOf(text: String): Sequence<String?> =
    decoded(text) { it.withoutEscapes() } + decoded(text) { it.withoutEscapes().bytesFrom(QUOTED) }

private fun decoded(
    text: String,
    decode: (String) -> String,
): Sequence<String?> {
    val forms = generateSequence(text.plain()) { form -> decode(form).plain().takeIf { it != form } }
    return forms.take(MAX_FORMS) + forms.drop(MAX_FORMS).take(1).map { null }
}

private fun String.withoutEscapes(): String =
    bytesFrom(PERCENT)
        .replace(ENTITY, ::characterOf)
        .replace(ESCAPE) { found ->
            characterOf(
                found.groupValues
                    .drop(1)
                    .joinToString("")
                    .toInt(HEX),
            )
        }

private fun characterOf(entity: MatchResult): String {
    val (decimal, hex, name) = entity.destructured
    return when {
        decimal.isNotEmpty() -> characterOf(decimal.toInt())
        hex.isNotEmpty() -> characterOf(hex.toInt(HEX))
        else -> NAMED.getValue(name)
    }
}

private fun characterOf(code: Int): String =
    if (Character.isValidCodePoint(code)) String(Character.toChars(code)) else ""

// The lambda gives plain text, so a "$" in it is no group.
private fun String.bytesFrom(encoded: Regex): String =
    replace(encoded) { found ->
        val bytes = found.value.chunked(ENCODED_BYTE) { byte -> byte.substring(1).toInt(HEX).toByte() }
        bytes.toByteArray().decodeToString()
    }

// Unicode has wide forms of letters and dots, and characters that nobody sees.
internal fun String.plain(): String =
    Normalizer
        .normalize(replace(INVISIBLE, replacement = ""), Normalizer.Form.NFKC)
        .replace(oldChar = '\u3002', newChar = '.')
        .lowercase()
