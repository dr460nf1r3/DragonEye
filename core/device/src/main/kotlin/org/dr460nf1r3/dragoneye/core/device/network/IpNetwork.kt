package org.dr460nf1r3.dragoneye.core.device.network

import java.math.BigInteger
import java.net.InetAddress

/** The addresses that start with the first [prefixLength] bits of [start], which is a literal address. */
internal class IpNetwork(
    start: String,
    private val prefixLength: Int,
) {
    private val first = InetAddress.getByName(start)

    operator fun contains(address: InetAddress): Boolean =
        address.address.size == first.address.size && prefixOf(address) == prefixOf(first)

    private fun prefixOf(address: InetAddress): BigInteger {
        val bytes = address.address
        return BigInteger(1, bytes).shiftRight(bytes.size * Byte.SIZE_BITS - prefixLength)
    }
}
