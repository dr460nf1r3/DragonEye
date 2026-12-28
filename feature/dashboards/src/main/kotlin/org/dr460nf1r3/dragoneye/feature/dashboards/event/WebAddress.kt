package org.dr460nf1r3.dragoneye.feature.dashboards.event

private val ADDRESS = Regex("""https?://[^\p{Z}\p{Cc}<>"]+""", RegexOption.IGNORE_CASE)
private const val END_OF_SENTENCE = ".,;:!?'"

/** The places of the web addresses in a text of another user. Nothing else in it can open. */
internal fun webAddressesIn(text: String): List<IntRange> =
    ADDRESS.findAll(text).map { it.range.first until it.range.first + it.value.withoutEnd().length }.toList()

// A sentence or a bracket around an address is not a part of it.
private fun String.withoutEnd(): String {
    var address = trimEnd { it in END_OF_SENTENCE }
    while (address.endsWith(')') && address.count { it == ')' } > address.count { it == '(' }) {
        address = address.dropLast(1).trimEnd { it in END_OF_SENTENCE }
    }
    return address
}
