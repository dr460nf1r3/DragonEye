package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.LOST_ANSWER
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeTransportTrust
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.net.InetAddress

private const val SILENCE = "/api/datasources/proxy/uid/alertmanager/api/v2/silence/1"

/** The server has the second address of its host. What the first one does must not change the meaning of the error. */
class TwoAddressesTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val first = InetAddress.getByName("127.0.0.2")
    private val client =
        OkHttpClient
            .Builder()
            .dns(Dns { listOf(first, InetAddress.getByName("127.0.0.1")) })
            .build()
    private val app by lazy { TestApp(stack, client = client) }

    @Test
    fun `a write is lost at the second address after the first one refused the connection`() =
        runTest {
            app.signIn()

            assertEquals(Outcome.Failure(StackError.AnswerLost), loseAnswerOfNewConnection())
            assertEquals(1, stack.requestsTo("/grafana$SILENCE").size)
        }

    @Test
    fun `a write is lost at the second address although the first one has a wrong certificate`() =
        runTest {
            app.signIn()
            MockWebServer().use { impostor ->
                impostor.useHttps(identityOfAnother().sslSocketFactory())
                impostor.start(first, stack.base.toHttpUrl().port)

                assertEquals(Outcome.Failure(StackError.AnswerLost), loseAnswerOfNewConnection())
                assertEquals("The wrong server got the write", 0, impostor.requestCount)
            }
            assertEquals(1, stack.requestsTo("/grafana$SILENCE").size)
        }

    @Test
    fun `a certificate error is reported when another address of the host does not answer`() =
        runTest {
            app.signIn()
            val distrusting =
                TestApp(
                    stack = stack,
                    trust = FakeTransportTrust(stack.otherTrustManager),
                    storage = app.storage,
                    client = client,
                )
            val untrusted = Outcome.Failure(StackError.UntrustedCertificate)

            assertEquals(untrusted, distrusting.get())
            assertEquals("No server has the write", untrusted, distrusting.expire())
            assertEquals(0, stack.requestsTo("/grafana$SILENCE").size)
        }

    private suspend fun loseAnswerOfNewConnection(): Outcome<ApiResponse> {
        client.connectionPool.evictAll()
        stack.grafanaOverride = LOST_ANSWER
        return app.expire()
    }

    private suspend fun TestApp.expire() = http.send(stack.profile, ApiRequest(ApiRequest.Method.DELETE, SILENCE))

    private fun identityOfAnother(): HandshakeCertificates {
        val certificate = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
        return HandshakeCertificates.Builder().heldCertificate(certificate).build()
    }
}
