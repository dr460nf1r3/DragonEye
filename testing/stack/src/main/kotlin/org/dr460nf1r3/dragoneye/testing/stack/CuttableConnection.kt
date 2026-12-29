package org.dr460nf1r3.dragoneye.testing.stack

import okhttp3.ConnectionPool
import okhttp3.Dns
import okhttp3.OkHttpClient
import java.net.UnknownHostException

/** The connection of one phone to the test stack. A test can cut it, and the stack and the other tests run on. */
class CuttableConnection {
    @Volatile
    private var isCut = false
    private val pool = ConnectionPool()

    val client: OkHttpClient =
        TestStack.client().run { newBuilder().connectionPool(pool).dns(cuttable(dns)).build() }

    /** Also closes the open connections, or the next request would use one of them. */
    fun cut() {
        isCut = true
        pool.evictAll()
    }

    fun repair() {
        isCut = false
    }

    // A phone without a connection also fails at the look for the address.
    private fun cuttable(dns: Dns) = Dns { host -> if (isCut) throw UnknownHostException(host) else dns.lookup(host) }
}
