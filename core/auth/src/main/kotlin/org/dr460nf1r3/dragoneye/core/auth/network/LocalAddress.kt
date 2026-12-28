package org.dr460nf1r3.dragoneye.core.auth.network

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.InetAddress

private val SHARED_BY_CARRIERS = IpNetwork("100.64.0.0", prefixLength = 10)
private val UNIQUE_LOCAL = IpNetwork("fc00::", prefixLength = 7)

private const val PARTS = 4

/**
 * Whether a [site], which can have a port, is an address of the local network or of this phone. A name is not looked up
 * and never counts as one, so this needs no network.
 */
public fun isLocalAddress(site: String): Boolean {
    val address = if (site.startsWith("[")) sixthVersionOf(site) else fourthVersionOf(site.substringBefore(':'))
    return address?.run { isPrivate() || isLoopbackAddress || isAnyLocalAddress } ?: false
}

// Java looks up each text that is not a correct address, so the parser of the addresses reads it first.
private fun sixthVersionOf(site: String): InetAddress? =
    "http://$site/".toHttpUrlOrNull()?.run { if (':' in host) InetAddress.getByName(host) else fourthVersionOf(host) }

// A browser also accepts an address with fewer parts, whose last one stands for all bytes that are left, for example
// `127.1`. A part with a zero at its start is octal for a browser and decimal for others, so no address has one here.
private fun fourthVersionOf(host: String): InetAddress? {
    val parts = host.split('.').map { text -> text.toLongOrNull()?.takeIf { "$it" == text } ?: -1 }
    val lastBits = (PARTS + 1 - parts.size) * Byte.SIZE_BITS
    val isCorrect =
        parts.size <= PARTS && parts.dropLast(1).all { it in 0..UByte.MAX_VALUE.toLong() } &&
            parts.last() in 0..<(1L shl lastBits)
    return if (isCorrect) addressOf(parts, lastBits) else null
}

private fun addressOf(
    parts: List<Long>,
    lastBits: Int,
): InetAddress {
    val number =
        parts.dropLast(1).fold(0L) { sum, part -> (sum shl Byte.SIZE_BITS) + part }.shl(lastBits) + parts.last()
    val bytes = ByteArray(PARTS) { index -> (number shr (PARTS - 1 - index) * Byte.SIZE_BITS).toByte() }
    return InetAddress.getByAddress(bytes)
}

internal fun InetAddress.isPrivate(): Boolean =
    isSiteLocalAddress || isLinkLocalAddress || this in SHARED_BY_CARRIERS || this in UNIQUE_LOCAL
