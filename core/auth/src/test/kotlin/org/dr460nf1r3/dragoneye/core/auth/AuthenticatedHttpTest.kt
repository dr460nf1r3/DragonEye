package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Headers.Companion.headersOf
import okio.Buffer
import org.dr460nf1r3.dragoneye.core.auth.SimulatedStack.Companion.LOST_ANSWER
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeTransportTrust
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.TimeUnit

class AuthenticatedHttpTest {
    @get:Rule
    internal val stack = SimulatedStack()
    private val app by lazy { TestApp(stack) }

    @Test
    fun `sends the token and the encoded query to the Grafana of the profile`() =
        runTest {
            app.signIn()
            val request =
                ApiRequest(ApiRequest.Method.GET, "/api/a%2Fb", listOf("query" to "up{job=\"a b\"} & 1", "x" to "1"))

            val answer = app.http.send(stack.profile, request) as Outcome.Success

            assertEquals(200, answer.value.status)
            val received = stack.requests.last()
            assertEquals("/grafana/api/a%2Fb", received.url.encodedPath)
            assertEquals("up{job=\"a b\"} & 1", received.url.queryParameter("query"))
            assertEquals("1", received.url.queryParameter("x"))
        }

    @Test
    fun `sends the headers of the request next to the token`() =
        runTest {
            app.signIn()
            val headers = mapOf("X-Loki-Response-Encoding-Flags" to "categorize-labels")

            app.http.send(stack.profile, ApiRequest(ApiRequest.Method.GET, "/api/logs", headers = headers))

            val received = stack.requests.last().headers
            assertEquals("categorize-labels", received["X-Loki-Response-Encoding-Flags"])
            assertEquals(1, received.values("Authorization").size)
        }

    @Test
    fun `sends JSON, a form and an empty body`() =
        runTest {
            app.signIn()
            val bodies =
                listOf(RequestContent.Json("""{"a":"ä"}"""), RequestContent.Form(listOf("query" to "a&b=c")), null)

            bodies.forEach { app.http.send(stack.profile, ApiRequest(ApiRequest.Method.POST, "/api", body = it)) }
            app.http.send(stack.profile, ApiRequest(ApiRequest.Method.DELETE, "/api"))

            val received = stack.requestsTo("/grafana/api")
            assertEquals(listOf("""{"a":"ä"}""", "query=a%26b%3Dc", "", ""), received.map { it.body?.utf8().orEmpty() })
            assertEquals(listOf("POST", "POST", "POST", "DELETE"), received.map { it.method })
            val types = received.map { it.headers["Content-Type"].orEmpty().substringBefore(';') }
            assertEquals(listOf("application/json", "application/x-www-form-urlencoded"), types.take(2))
        }

    @Test
    fun `sends a query again if its answer is lost`() =
        runTest {
            app.signIn()
            assertTrue(app.get() is Outcome.Success)
            stack.override = { LOST_ANSWER.takeIf { stack.requestsTo("/grafana/api/ds/query").size == 1 } }

            val query = ApiRequest(ApiRequest.Method.POST, "/api/ds/query", isRead = true)
            assertTrue(app.http.send(stack.profile, query) is Outcome.Success)
        }

    @Test
    fun `does not follow a redirect`() =
        runTest {
            app.signIn()
            stack.override = { MockResponse(code = 302, headers = headersOf("Location", "${stack.base}/login")) }

            assertEquals(Outcome.Failure(StackError.RedirectedToLogin("localhost")), app.get())
            assertEquals(emptyList<Any>(), stack.requestsTo("/login"))
        }

    @Test
    fun `gives each status its meaning`() =
        runTest {
            app.signIn()
            val expected =
                listOf(
                    MockResponse(code = 403, body = """{"message":"No permission"}""") to
                        StackError.Forbidden("No permission"),
                    MockResponse(code = 403, body = "<html>") to StackError.Forbidden(null),
                    MockResponse(code = 404, body = """{"message":"Not found"}""") to StackError.NotFound,
                    MockResponse(code = 422, body = """{"status":"error","error":"bad range"}""") to
                        StackError.Server(422, "bad range"),
                    MockResponse(code = 502, body = "[]") to StackError.Server(502, null),
                )

            expected.forEach { (response, error) ->
                stack.override = { response }
                assertEquals(Outcome.Failure(error), app.get())
            }
        }

    @Test
    fun `gives the body of a failed query`() =
        runTest {
            app.signIn()
            stack.override = { MockResponse(code = 400, body = """{"results":{}}""") }

            assertEquals(Outcome.Success(ApiResponse(400, """{"results":{}}""")), app.get())
        }

    @Test
    fun `a file keeps each of its bytes`() =
        runTest {
            app.signIn()
            val bytes = ByteArray(256) { it.toByte() }
            stack.override = { Buffer().write(bytes).use { file -> MockResponse.Builder().body(file).build() } }

            val answer = app.http.send(stack.profile, fileRequest(byteLimit = 256)) as Outcome.Success

            assertArrayEquals(bytes, answer.value.body.toByteArray(Charsets.ISO_8859_1))
        }

    @Test
    fun `a file above the limit is a failure`() =
        runTest {
            app.signIn()
            stack.override = { MockResponse(code = 200, body = "0123456789") }

            val answer = app.http.send(stack.profile, fileRequest(byteLimit = 9))

            assertEquals(Outcome.Failure(StackError.Malformed("The file has more than 9 bytes")), answer)
        }

    private fun fileRequest(byteLimit: Long) =
        ApiRequest(ApiRequest.Method.GET, "/public/img/a.png", byteLimit = byteLimit)

    @Test
    fun `an unreachable server is not a certificate error`() =
        runTest {
            val gone = stack.profile.copy(grafanaUrl = "https://localhost:1")
            app.signIn(gone)

            assertEquals(Outcome.Failure(StackError.Unreachable), app.get(profile = gone))
        }

    @Test
    fun `names the missing permission when the local network is the cause`() =
        runTest {
            app.signIn()
            app.localNetwork.blockedHosts += "localhost"

            assertTrue(app.get() is Outcome.Success)
            val gone = stack.profile.copy(grafanaUrl = "https://localhost:1")
            app.signIn(gone)
            assertEquals(Outcome.Failure(StackError.LocalNetworkBlocked), app.get(profile = gone))
        }

    @Test
    fun `a certificate of an unknown authority or of another host is not trusted`() =
        runTest {
            app.signIn()
            val distrusting = TestApp(stack, FakeTransportTrust(stack.otherTrustManager), app.storage)
            val otherName =
                stack.profile.copy(grafanaUrl = stack.base.replace(oldValue = "localhost", newValue = "127.0.0.1"))

            assertEquals(Outcome.Failure(StackError.UntrustedCertificate), distrusting.get())
            app.signIn(otherName)
            assertEquals(Outcome.Failure(StackError.UntrustedCertificate), app.get(profile = otherName))
        }

    @Test
    fun `trusts the certificates of the user only if the profile says so`() =
        runTest {
            val trust = FakeTransportTrust(stack.otherTrustManager, systemAndUser = stack.trustManager)
            val withUserStore = TestApp(stack, trust)
            val trusting = stack.profile.copy(areUserCertificatesTrusted = true)

            assertEquals(
                Outcome.Failure(StackError.UntrustedCertificate),
                withUserStore.sessions.beginLogin(stack.profile),
            )
            assertTrue(withUserStore.sessions.beginLogin(trusting) is Outcome.Success)
        }

    @Test
    fun `never sends the token without encryption`() =
        runTest {
            MockWebServer().use { plain ->
                plain.start()
                val unencrypted = stack.profile.copy(grafanaUrl = "http://localhost:${plain.port}")
                app.signIn(unencrypted)

                val answer = app.get(profile = unencrypted)

                assertEquals(Outcome.Failure(StackError.Unreachable), answer)
                assertEquals(0, plain.requestCount)
            }
        }

    @Test
    fun `gives a typed error for a Grafana address that is not a URL`() =
        runTest {
            val invalid = stack.profile.copy(grafanaUrl = "grafana")
            app.signIn(invalid)

            val answer = app.get(profile = invalid)

            assertTrue("$answer", (answer as? Outcome.Failure)?.error is StackError.Malformed)
        }

    @Test
    fun `does not block the thread of the caller while a body arrives`() {
        runBlocking {
            app.signIn()
            val slow = MockResponse.Builder().body("{}").bodyDelay(500, TimeUnit.MILLISECONDS)
            stack.override = { slow.build() }

            val call = launch { app.get() }
            delay(200)

            assertFalse("The body blocked the caller", call.isCompleted)
        }
    }
}
