package org.dr460nf1r3.dragoneye.core.wear

private const val GROUPS = 8
private const val HEX = 16
private const val BYTE = 256
private const val BYTES_V4 = 4
private const val MAPPED = 0xffff

// The groups in front of the mark of an IPv4 address.
private const val ZEROS = 5
private val GROUP = Regex("[0-9a-f]{1,4}")
private val DOTTED = Regex("[0-9]{1,3}")

/**
 * The [text] as an IPv6 address with all of its groups, or as the IPv4 address that it stands for. Null if it is
 * neither. A class of Java would ask the DNS for a name.
 */
internal fun addressOf(text: String): String? {
    if (':' !in text) return null
    val sides = text.split("::")
    val groups = sides.map { side -> if (side.isEmpty()) emptyList() else side.split(':').flatMap(::groupsOf) }
    val given = groups.sumOf { it.size }
    val all =
        when {
            sides.size == 1 && given == GROUPS -> groups.first()
            sides.size == 2 && given < GROUPS -> groups.first() + List(GROUPS - given) { 0 } + groups.last()
            else -> null
        }
    return all?.takeIf { INVALID !in it }?.let(::nameOf)
}

private const val INVALID = -1

// The last four bytes can have the form of an IPv4 address.
private fun groupsOf(part: String): List<Int> {
    val bytes = part.split('.')
    return when {
        GROUP.matches(part) -> {
            listOf(part.toInt(HEX))
        }

        bytes.size == BYTES_V4 && bytes.all { DOTTED.matches(it) && it.toInt() < BYTE } -> {
            bytes.map { it.toInt() }.chunked(2) { (high, low) -> high * BYTE + low }
        }

        else -> {
            listOf(INVALID)
        }
    }
}

private fun nameOf(groups: List<Int>): String {
    val isMapped = groups.take(ZEROS).all { it == 0 } && groups[ZEROS] == MAPPED
    return if (isMapped) {
        groups.takeLast(2).flatMap { listOf(it / BYTE, it % BYTE) }.joinToString(".")
    } else {
        groups.joinToString(":") { it.toString(HEX) }
    }
}
