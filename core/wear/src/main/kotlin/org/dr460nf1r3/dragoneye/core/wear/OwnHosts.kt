package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile

private const val MARK = "…"
private const val NAME = "A-Za-z0-9_-"
private const val PATH = "(?:/[^ ]*)?"

/** The names of the servers of a profile, which do not leave the phone. */
internal class OwnHosts(
    private val names: Set<String> = emptySet(),
) {
    private val addresses = names.map(::addressOf)

    fun areIn(text: String): Boolean =
        names.any { it.equals(text.trim(), ignoreCase = true) } || addresses.any { it.containsMatchIn(text) }

    fun hideIn(text: String): String = addresses.fold(text) { left, address -> left.replace(address, MARK) }
}

internal val Profile.hosts: OwnHosts
    get() {
        val urls = listOfNotNull(grafanaUrl, relayUrl, (login as? LoginMethod.Oidc)?.issuer)
        return OwnHosts(urls.map(::hostOf).filterTo(mutableSetOf()) { it.isNotEmpty() })
    }

private fun hostOf(url: String): String {
    val server = url.substringAfter("://").takeWhile { it !in "/?#" }.substringAfterLast('@')
    return if (server.startsWith("[")) server.substringBefore(']') + "]" else server.substringBefore(':')
}

// A host of one word is often the name of a program, for example "grafana", so in a text it needs its port.
private fun addressOf(host: String): Regex {
    val wholeName = "(?<![$NAME])${Regex.escape(host)}(?![$NAME])"
    return if ('.' in host || ':' in host) {
        Regex("$wholeName(?::[0-9]+)?$PATH", RegexOption.IGNORE_CASE)
    } else {
        Regex("$wholeName:[0-9]+$PATH", RegexOption.IGNORE_CASE)
    }
}
