package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeTransportTrust
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NetworkStateTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val app by lazy { TestApp(stack) }
    private val write = ApiRequest(ApiRequest.Method.PUT, "/api/user/stars")

    @Test
    fun `without a network a write does not leave the phone`() =
        runTest {
            app.signIn()
            app.network.change(NetworkState.NONE)

            assertEquals(failure(NetworkState.NONE), app.http.send(stack.profile, write))
            assertEquals(emptyList<Any>(), stack.requestsTo("/grafana/api/user/stars"))
        }

    /** A server in the home network works without internet, and Android can be wrong. */
    @Test
    fun `the state stops no read, and it stops a write only without any network`() =
        runTest {
            app.signIn()
            NetworkState.entries.forEach { state ->
                app.network.change(state)
                assertTrue("$state", app.get() is Outcome.Success)
                val isSent = app.http.send(stack.profile, write) is Outcome.Success
                assertEquals("$state", state != NetworkState.NONE, isSent)
            }
        }

    @Test
    fun `the state gives the reason of a failure`() =
        runTest {
            val gone = stack.profile.copy(grafanaUrl = "https://localhost:1")
            app.signIn(gone)
            val reasons =
                NetworkState.entries.associateWith { state ->
                    app.network.change(state)
                    app.get(profile = gone)
                }

            val expected = NetworkState.entries.associateWith(::failure)
            assertEquals(expected + (NetworkState.CONNECTED to Outcome.Failure(StackError.Unreachable)), reasons)
        }

    /** The page answers in the name of the server, with a certificate of its own. */
    @Test
    fun `a wrong certificate behind a sign-in page is not a fault of the server`() =
        runTest {
            app.signIn()
            val distrusting = TestApp(stack, FakeTransportTrust(stack.otherTrustManager), app.storage)
            assertEquals(Outcome.Failure(StackError.UntrustedCertificate), distrusting.get())

            distrusting.network.change(NetworkState.SIGN_IN_PAGE)
            assertEquals(failure(NetworkState.SIGN_IN_PAGE), distrusting.get())
        }

    private fun failure(state: NetworkState) = Outcome.Failure(StackError.NoNetwork(state))
}
