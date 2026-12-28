package org.dr460nf1r3.dragoneye.core.auth.network

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.UnknownHostException

private const val LOCAL_NAME = ".local"

/**
 * The hosts that Android counts as the local network. A home server often has a public name with a private address, so
 * [resolve] looks up the name.
 */
public class LocalHosts(
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val resolve: (String) -> List<InetAddress> = { InetAddress.getAllByName(it).toList() },
) {
    /** The [host] can be a name or an address, also an IPv6 address with the brackets and the interface of a URL. */
    public suspend operator fun contains(host: String): Boolean {
        val name = host.removeSurrounding(prefix = "[", suffix = "]").substringBefore('%').removeSuffix(".")
        return name.endsWith(LOCAL_NAME, ignoreCase = true) || withContext(dispatcher) { hasPrivateAddress(name) }
    }

    private fun hasPrivateAddress(name: String): Boolean =
        try {
            resolve(name).any { address -> address.isPrivate() }
        } catch (_: UnknownHostException) {
            false
        }

    private fun InetAddress.isPrivate(): Boolean =
        isSiteLocalAddress || isLinkLocalAddress || this in SHARED_BY_CARRIERS || this in UNIQUE_LOCAL

    private companion object {
        val SHARED_BY_CARRIERS = IpNetwork("100.64.0.0", prefixLength = 10)
        val UNIQUE_LOCAL = IpNetwork("fc00::", prefixLength = 7)
    }
}
