package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.test.runTest
import okhttp3.Call
import okhttp3.Connection
import okhttp3.EventListener
import okhttp3.OkHttpClient
import okhttp3.Protocol
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList

/** The server stops while the client starts a write on a connection that it already has. */
class ClosedConnectionTest {
    @get:Rule
    internal val stack = SimulatedStack(Protocol.HTTP_2)

    @Test
    fun `a write that the closed connection did not take is not lost`() =
        runTest {
            val client = OkHttpClient.Builder().eventListener(EndOfServer()).build()
            val app = TestApp(stack, client = client).signIn()
            app.get()

            val write = ApiRequest(ApiRequest.Method.DELETE, "/api/user/stars/dashboard/uid/node")
            assertEquals(Outcome.Failure(StackError.Unreachable), app.http.send(stack.profile, write))
        }

    private inner class EndOfServer : EventListener() {
        private val connections = CopyOnWriteArrayList<Connection>()

        override fun connectionAcquired(
            call: Call,
            connection: Connection,
        ) {
            connections += connection
        }

        override fun requestHeadersStart(call: Call) {
            if (call.request().method == "DELETE") {
                stack.stopGrafana()
                while (!connections.map(Connection::socket).all(Socket::isClosed)) Thread.onSpinWait()
            }
        }
    }
}
