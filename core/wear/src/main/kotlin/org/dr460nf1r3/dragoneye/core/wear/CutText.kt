package org.dr460nf1r3.dragoneye.core.wear

private val CONTROL = Regex("""\p{Cc}+""")
private val ADDRESS = Regex("[A-Za-z][A-Za-z0-9+.-]*://[^ ]+")
private const val MARK = "…"

/**
 * One line of at most [length] characters. JSON writes a control character with six bytes, and a watch cannot show it.
 * An emoji has two characters, and half of it is not valid. A URL can be the address of the server, which stays on the
 * phone, as the [hosts] do.
 */
internal fun String.cutTo(
    length: Int,
    hosts: OwnHosts,
): String {
    val line = hosts.hideIn(replace(CONTROL, " ").replace(ADDRESS, MARK)).trim()
    if (line.length <= length) return line
    val end = length - MARK.length
    return line.take(if (line[end - 1].isHighSurrogate()) end - 1 else end) + MARK
}
