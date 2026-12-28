package org.dr460nf1r3.dragoneye.core.auth.network

import java.net.InetAddress

private val SHARED_BY_CARRIERS = IpNetwork("100.64.0.0", prefixLength = 10)
private val UNIQUE_LOCAL = IpNetwork("fc00::", prefixLength = 7)

// Java looks up a name for each other text, which needs the network.
private const val PART = "(25[0-5]|2[0-4][0-9]|1?[0-9]?[0-9])"
private val WITH_FOUR_PARTS = Regex("""($PART\.){3}$PART""")

/**
 * Whether a [site], which can have a port, is an address of the local network or of this phone. A name is not looked up
 * and never counts as one.
 */
public fun isLocalAddress(site: String): Boolean {
    val address = if (site.startsWith("[")) site.substringBeforeLast(']').drop(1) else site.substringBefore(':')
    val isLiteral = ':' in address || WITH_FOUR_PARTS.matches(address)
    return isLiteral && InetAddress.getByName(address).run { isPrivate() || isLoopbackAddress || isAnyLocalAddress }
}

internal fun InetAddress.isPrivate(): Boolean =
    isSiteLocalAddress || isLinkLocalAddress || this in SHARED_BY_CARRIERS || this in UNIQUE_LOCAL
