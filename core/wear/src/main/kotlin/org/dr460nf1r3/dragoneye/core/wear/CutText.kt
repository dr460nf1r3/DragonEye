package org.dr460nf1r3.dragoneye.core.wear

private val GAP = Regex("""[\p{Cc}\p{Z}]+""")
private val ADDRESS = Regex("[A-Za-z][A-Za-z0-9+.-]*://[^ ]+")
private const val MARK = "…"

// Much more than the longest text on the watch, so the search for a host ends soon.
private const val MAX_READ = 4_000

/** One line without the rest of a very long text. The last word goes too, because it can be a part of a host. */
internal fun String.firstPart(): String =
    if (length <= MAX_READ) {
        replace(GAP, " ")
    } else {
        take(MAX_READ).replace(GAP, " ").substringBeforeLast(' ', missingDelimiterValue = "") + " $MARK"
    }

/**
 * One line of at most [length] characters. JSON writes a control character with six bytes, and a watch cannot show it.
 * An emoji has two characters, and half of it is not valid. A URL can be the address of the server, which stays on the
 * phone, as the [hosts] do.
 */
internal fun String.cutTo(
    length: Int,
    hosts: OwnHosts,
): String {
    val line = hosts.hideIn(firstPart().replace(ADDRESS, MARK)).trim()
    if (line.length <= length) return line
    val end = length - MARK.length
    return line.take(if (line[end - 1].isHighSurrogate()) end - 1 else end) + MARK
}
