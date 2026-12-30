package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.CompletableDeferred
import java.net.InetAddress
import java.net.Socket
import javax.net.SocketFactory

/** Tells a test that the client closed a connection, which a server that did not answer yet cannot see. */
internal class WatchedSockets : SocketFactory() {
    val closed = CompletableDeferred<Unit>()

    override fun createSocket(): Socket =
        object : Socket() {
            override fun close() {
                super.close()
                closed.complete(Unit)
            }
        }

    override fun createSocket(
        host: String,
        port: Int,
    ): Socket = error("OkHttp connects the socket itself")

    override fun createSocket(
        host: String,
        port: Int,
        localHost: InetAddress,
        localPort: Int,
    ): Socket = error("OkHttp connects the socket itself")

    override fun createSocket(
        host: InetAddress,
        port: Int,
    ): Socket = error("OkHttp connects the socket itself")

    override fun createSocket(
        address: InetAddress,
        port: Int,
        localAddress: InetAddress,
        localPort: Int,
    ): Socket = error("OkHttp connects the socket itself")
}
