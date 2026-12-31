package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile

private const val MARK = "…"
private val PORT = Regex(":[0-9]")

/** The names of the servers of a profile, which do not leave the phone in any [spellingsOf] them. */
internal class OwnHosts(
    names: Set<String> = emptySet(),
) {
    private val hosts = names.mapTo(mutableSetOf()) { addressV4Of(it.plain()) ?: hostOf(it) }

    fun areIn(text: String): Boolean {
        val line = text.firstPart().trim()
        return hosts.isNotEmpty() &&
            (spellingsOf(line).any { hostOf(it) in hosts } || wordsOf(line).any { it.hasHost() })
    }

    /** The whole word goes, because an encoded address has no sure end. */
    fun hideIn(text: String): String =
        if (hosts.isEmpty()) {
            text
        } else {
            wordsOf(text).joinToString(" ") { if (it.hasHost()) MARK else it.parts.joinToString(" ") }
        }

    private fun Word.hasHost(): Boolean =
        spellingsOf(parts.joinToString("")).any { it == null || it.hasPlainHost() || hasLettersOfHost(it) }

    // Another single letter can stand before or after the ones of the host.
    private fun Word.hasLettersOfHost(spelling: String): Boolean = isSpaced && hosts.any { '.' in it && it in spelling }

    private fun String.hasPlainHost(): Boolean =
        addressesIn(this).any { it in hosts } ||
            namesIn(this).any { (name, range) -> hasHostWithDot(name) || isHostWithMark(name, range) }

    private fun hasHostWithDot(name: String): Boolean = hosts.any { '.' in it && ".$it." in ".$name." }

    // A host of one word is often the name of a program, for example "grafana", and an address of two or three numbers
    // can be a version. Both need a port or a "//".
    private fun String.isHostWithMark(
        name: String,
        range: IntRange,
    ): Boolean = isAddressAt(range) && listOf(name, addressV4Of(name)).any { it in hosts }

    private fun String.isAddressAt(range: IntRange): Boolean {
        val start = range.first
        return startsWith("//", start - 2) || startsWith("@", start - 1) || PORT.matchesAt(this, range.last + 1)
    }
}

internal val Profile.hosts: OwnHosts
    get() {
        val urls = listOfNotNull(grafanaUrl, relayUrl, (login as? LoginMethod.Oidc)?.issuer)
        return OwnHosts(urls.map(::serverOf).filterTo(mutableSetOf()) { it.isNotEmpty() })
    }

private fun serverOf(url: String): String {
    val server = url.substringAfter("://").takeWhile { it !in "/?#" }.substringAfterLast('@')
    return if (server.startsWith("[")) server.substringBefore(']') + "]" else server.substringBefore(':')
}
