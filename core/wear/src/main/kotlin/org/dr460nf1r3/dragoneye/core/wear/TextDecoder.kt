package org.dr460nf1r3.dragoneye.core.wear

import java.text.Normalizer
import java.util.Base64

// Nobody writes a text with more of them, and a decoder can make some from a text that is not encoded.
private const val MAX_FORMS = 64

private const val HEX = 16

// The mark and two digits.
private const val ENCODED_BYTE = 3

private val INVISIBLE = Regex("""\p{Cf}+""")
private val PERCENT = Regex("(?:%[0-9A-Fa-f][0-9A-Fa-f])+")
private val QUOTED = Regex("(?:=[0-9A-Fa-f][0-9A-Fa-f])+")
private val ESCAPE = Regex("""\\(?:[uU]([0-9A-Fa-f]{4})|[xX]([0-9A-Fa-f]{2}))""")
private val ENTITY =
    Regex("&(?:#([0-9]{1,7})|#[xX]([0-9A-Fa-f]{1,6})|(amp|period|sol|colon));", RegexOption.IGNORE_CASE)

// Four letters have three bytes. The second form ends at each sign that can also be a part of an address.
private const val GROUP = 4
private val BASE64 = Regex("[A-Za-z0-9+/_-]{6,}")
private val BASE64_LETTERS = Regex("[A-Za-z0-9]{6,}")

private val NAMED = mapOf("amp" to "&", "period" to ".", "sol" to "/", "colon" to ":")

/**
 * The [text] and each form of it that a decoder can make, in lower case. The last one is null if there are more of them
 * than anybody writes, so nobody knows what the text says.
 */
internal fun spellingsOf(text: String): Sequence<String?> =
    sequence {
        val forms = mutableListOf(text.readable())
        val known = forms.toMutableSet()
        var next = 0
        while (next < forms.size && next < MAX_FORMS) {
            val form = forms[next++]
            yield(form.lowercase())
            forms += form.decoded().map { it.readable() }.filter(known::add)
        }
        if (next < forms.size) yield(null)
    }

private fun String.decoded(): List<String> {
    val plain = withoutEscapes()
    return listOf(plain, plain.bytesFrom(QUOTED)) + fromBase64()
}

// Nobody knows where the encoded text starts, because a part of an address before it has the same letters.
private fun String.fromBase64(): List<String> =
    List(GROUP) { start -> BASE64.findAll(this).joinToString(" ") { it.value.drop(start).decodeBase64() } } +
        BASE64_LETTERS.findAll(this).joinToString(" ") { it.value.decodeBase64() }

private fun String.decodeBase64(): String {
    val whole = if (length % GROUP == 1) dropLast(1) else this
    val letters = whole.replace(oldChar = '+', newChar = '-').replace(oldChar = '/', newChar = '_')
    return Base64.getUrlDecoder().decode(letters).decodeToString()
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
        else -> NAMED.getValue(name.lowercase())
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

/** The [readable] text in the case of a name. */
internal fun String.plain(): String = readable().lowercase()

// Unicode has wide forms of letters and dots, and characters that nobody sees. Base64 needs the case of the letters.
internal fun String.readable(): String =
    Normalizer
        .normalize(replace(INVISIBLE, replacement = ""), Normalizer.Form.NFKC)
        .replace(oldChar = '\u3002', newChar = '.')
