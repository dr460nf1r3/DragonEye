package org.dr460nf1r3.dragoneye.core.model

import java.net.URI
import java.net.URISyntaxException

private const val USUAL_PORT = 443

/** What decides who gets a credential. */
public data class HttpsServer(
    val host: String,
    val port: Int,
) {
    public companion object {
        /** Null if the [address] is not only the HTTPS address of a server, with or without a path. */
        public fun parse(address: String): HttpsServer? =
            try {
                URI(address).takeIf { it.isPlainHttps() }?.run {
                    HttpsServer(host = host.lowercase(), port = port.takeIf { it > 0 } ?: USUAL_PORT)
                }
            } catch (_: URISyntaxException) {
                null
            }

        private fun URI.isPlainHttps(): Boolean =
            scheme.equals("https", ignoreCase = true) &&
                !host.isNullOrEmpty() &&
                listOf(userInfo, query, fragment).all { it == null }
    }
}
