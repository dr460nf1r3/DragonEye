package org.dr460nf1r3.dragoneye.core.wear

private const val PARTS = 4
private const val BYTE_BITS = 8
private const val BYTE = 256
private const val HEX = 16
private const val OCTAL = 8
private const val HEX_MARK = "0x"

/**
 * The [text] as an IPv4 address of four decimal parts. Null if it is none. As in a URL, each part can be hexadecimal
 * or octal, and the last one also has the bytes of the parts that are missing.
 */
internal fun addressV4Of(text: String): String? {
    val parts = text.split('.')
    val numbers = parts.mapNotNull(::numberOf)
    val limit = 1L shl BYTE_BITS * (PARTS + 1 - parts.size).coerceAtLeast(0)
    val isAddress =
        numbers.size == parts.size && parts.size <= PARTS && numbers.dropLast(1).all { it < BYTE } &&
            numbers.last() < limit
    if (!isAddress) return null
    val first = numbers.dropLast(1).mapIndexed { place, part -> part shl bitsAfter(place) }
    val address = first.sum() + numbers.last()
    return (0..<PARTS).joinToString(".") { place -> "${(address shr bitsAfter(place)) % BYTE}" }
}

/** One number for all bytes, or one for each. Another form can be a version or a measured value too. */
internal fun String.isSurelyV4(): Boolean = count { it == '.' }.let { it == 0 || it == PARTS - 1 }

private fun bitsAfter(place: Int) = BYTE_BITS * (PARTS - 1 - place)

private fun numberOf(part: String): Long? =
    when {
        !part.all { it.isLetterOrDigit() } -> null
        part.startsWith(HEX_MARK) -> part.removePrefix(HEX_MARK).toLongOrNull(HEX)
        part.length > 1 && part.startsWith("0") -> part.toLongOrNull(OCTAL)
        else -> part.toLongOrNull()
    }
