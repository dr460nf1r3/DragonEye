package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile

private const val MARK = "…"
private val PORT = Regex("^:[0-9]")

/** The names of the servers of a profile, which do not leave the phone in any [spellingsOf] them. */
internal class OwnHosts(
    names: Set<String> = emptySet(),
) {
    private val hosts = names.mapTo(mutableSetOf(), ::hostOf)

    fun areIn(text: String): Boolean =
        hosts.isNotEmpty() &&
            (spellingsOf(text.trim()).any { hostOf(it) in hosts } || text.split(' ').any { it.hasHost() })

    /** The whole word goes, because an encoded address has no sure end. */
    fun hideIn(text: String): String =
        if (hosts.isEmpty()) text else text.split(' ').joinToString(" ") { if (it.hasHost()) MARK else it }

    private fun String.hasHost(): Boolean = spellingsOf(this).any { it == null || it.hasPlainHost() }

    private fun String.hasPlainHost(): Boolean =
        addressesIn(this).any { it in hosts } || namesIn(this).any { (name, range) -> isHost(name, range) }

    // A host of one word is often the name of a program, for example "grafana", so it needs a port or a "//".
    private fun String.isHost(
        name: String,
        range: IntRange,
    ): Boolean =
        hosts.any { host ->
            if ('.' in host) {
                ".$host." in ".$name."
            } else {
                name == host && (isAddressStart(range.first) || PORT.containsMatchIn(substring(range.last + 1)))
            }
        }

    private fun String.isAddressStart(start: Int): Boolean = take(start).run { endsWith("//") || endsWith("@") }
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
