package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Headers.Companion.headersOf
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI
import java.net.URLDecoder
import java.security.Signature
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Base64
import java.util.concurrent.ConcurrentLinkedQueue

private const val FCM_ERROR = "type.googleapis.com/google.firebase.fcm.v1.FcmError"
private const val INSTALLATION = "cGhvbmUtMQ_installation"

class FcmSenderTest {
    private val endpoint = PushEndpoint.Fcm(INSTALLATION)
    private val message = PushMessage(PHONE, firing = listOf(Fingerprint("132905c2712edc7a")), resolved = emptyList())
    private val logger = FakeLogger()
    private val clock = MovingClock()
    private val server = MockWebServer()
    private val google = LocalGoogle()

    @Test
    fun `sends the message that the documentation describes`() =
        google {
            assertEquals(PushResult.Delivered, send(endpoint, message))

            val request = google.messages.single()
            assertEquals(
                "POST /v1/projects/dragoneye-alerts/messages:send",
                request.requestLine.substringBeforeLast(" "),
            )
            assertEquals("Bearer access-1", request.headers["Authorization"])
            assertEquals("application/json", request.headers["Content-Type"])
            val text =
                """{\"device\":\"${PHONE.value}\",\"firing\":[\"132905c2712edc7a\"],\"resolved\":[]}"""
            assertEquals(
                """{"message":{"fid":"$INSTALLATION","data":{"message":"$text"},""" +
                    """"android":{"priority":"HIGH","ttl":"86400s"}}}""",
                request.body?.utf8(),
            )
        }

    @Test
    fun `gets an access token with a signed request`() =
        google {
            send(endpoint, message)

            val request = google.logins.single()
            assertEquals("POST", request.method)
            assertEquals("application/x-www-form-urlencoded", request.headers["Content-Type"])
            val form =
                checkNotNull(request.body).utf8().split("&").associate { field ->
                    val (name, value) = field.split("=")
                    name to URLDecoder.decode(value, Charsets.UTF_8)
                }
            assertEquals(setOf("grant_type", "assertion"), form.keys)
            assertEquals("urn:ietf:params:oauth:grant-type:jwt-bearer", form["grant_type"])
            val (head, claims, signature) = form.getValue("assertion").split(".")
            assertEquals(mapOf("alg" to "RS256", "typ" to "JWT", "kid" to "key-1"), textsOf(head))
            val expected =
                mapOf(
                    "iss" to EMAIL,
                    "scope" to "https://www.googleapis.com/auth/firebase.messaging",
                    "aud" to "${server.url("/token")}",
                    "iat" to "${NOW.epochSecond}",
                    "exp" to "${NOW.epochSecond + 3600}",
                )
            assertEquals(expected, textsOf(claims))
            val check = Signature.getInstance("SHA256withRSA")
            check.initVerify(RSA_KEYS.public)
            check.update("$head.$claims".encodeToByteArray())
            assertTrue(check.verify(Base64.getUrlDecoder().decode(signature)))
        }

    @Test
    fun `keeps the access token until 5 minutes before its end`() =
        google {
            listOf(0L, 3_299L, 3_300L).forEach { second ->
                clock.now = NOW.plusSeconds(second)
                assertEquals(PushResult.Delivered, send(endpoint, message))
            }

            assertEquals(listOf("access-1", "access-1", "access-2"), google.usedTokens())
        }

    @Test
    fun `many devices share one access token`() =
        google {
            List(8) { async { send(endpoint, message) } }.awaitAll()

            assertEquals(1, google.logins.size)
            assertEquals(8, google.messages.size)
        }

    @Test
    fun `gets a new access token one time after a 401`() =
        google {
            google.answers += MockResponse(code = 401)
            assertEquals(PushResult.Delivered, send(endpoint, message))
            assertEquals(listOf("access-1", "access-2"), google.usedTokens())

            repeat(times = 2) { google.answers += MockResponse(code = 401) }
            assertEquals(PushResult.Refused(401), send(endpoint, message))
            assertEquals("access-2, then a new one", 4, google.messages.size)
        }

    /** Each device gets the 401 for the same token, and the second one must not throw the new token away. */
    @Test
    fun `devices with the same refused token get one new token`() =
        google {
            google.refused = "access-1"

            val results = List(8) { async { send(endpoint, message) } }.awaitAll()

            assertEquals(List(8) { PushResult.Delivered }, results)
            assertEquals(2, google.logins.size)
        }

    @Test
    fun `tells what the answer means for the device`() =
        google {
            val meanings =
                mapOf(
                    200 to PushResult.Delivered,
                    302 to PushResult.Refused(302),
                    400 to PushResult.Refused(400),
                    403 to PushResult.Refused(403),
                    404 to PushResult.Refused(404),
                    410 to PushResult.Refused(410),
                    429 to PushResult.Later(Duration.ofSeconds(60)),
                    500 to PushResult.Later(null),
                    503 to PushResult.Later(null),
                )
            google.answers += meanings.keys.map { MockResponse(code = it, headers = headersOf("Location", "/")) }

            assertEquals(meanings, meanings.mapValues { send(endpoint, message) })
            assertEquals("It follows no redirect", meanings.size, google.messages.size)
        }

    /** A wrong project also gives 404, and must not remove the devices of all users. */
    @Test
    fun `only an unregistered app is gone`() =
        google {
            val bodies =
                mapOf(
                    errorBody(type = FCM_ERROR, code = "UNREGISTERED") to PushResult.Gone,
                    errorBody(type = FCM_ERROR, code = "INTERNAL") to PushResult.Refused(404),
                    errorBody(type = "type.googleapis.com/google.rpc.ErrorInfo", code = "UNREGISTERED") to
                        PushResult.Refused(404),
                    """{"error":{"code":404,"message":"UNREGISTERED"}}""" to PushResult.Refused(404),
                    """{"error":"UNREGISTERED"}""" to PushResult.Refused(404),
                    "<html>UNREGISTERED</html>" to PushResult.Refused(404),
                )
            google.answers += bodies.keys.map { MockResponse(code = 404, body = it) }

            assertEquals(bodies, bodies.mapValues { send(endpoint, message) })
        }

    @Test
    fun `waits as long as Google wants`() =
        google {
            google.answers +=
                listOf(429 to "120", 429 to "5", 503 to "90").map { (code, seconds) ->
                    MockResponse(code = code, headers = headersOf("Retry-After", seconds))
                }

            val waits = List(3) { send(endpoint, message) }

            assertEquals(listOf(120L, 5L, 90L).map { PushResult.Later(Duration.ofSeconds(it)) }, waits)
        }

    @Test
    fun `sends nothing without an access token`() =
        google {
            val meanings =
                listOf(
                    MockResponse(code = 400, body = """{"error":"invalid_grant"}""") to PushResult.Refused(400),
                    MockResponse(code = 404) to PushResult.Refused(404),
                    MockResponse(code = 503, headers = headersOf("Retry-After", "30")) to
                        PushResult.Later(Duration.ofSeconds(30)),
                    MockResponse(body = "<html>") to PushResult.Later(null),
                    MockResponse(body = """{"access_token":"a\nb","expires_in":3600}""") to PushResult.Later(null),
                )
            google.loginAnswers += meanings.map { it.first }

            assertEquals(meanings.map { it.second }, meanings.map { send(endpoint, message) })
            assertEquals(0, google.messages.size)
            assertEquals("One line for each refused key", 2, logger.lines.size)
            assertEquals("It asks again", PushResult.Delivered, send(endpoint, message))
        }

    @Test
    fun `tries again later if Google stalls its answer`() =
        google(isStalled = true) {
            google.loginAnswers += stalledAnswer()

            assertEquals(PushResult.Later(null), send(endpoint, message))
        }

    @Test
    fun `tries again later without a connection`() =
        google {
            send(endpoint, message)
            server.close()

            assertEquals(PushResult.Later(null), send(endpoint, message))
            clock.now = NOW + Duration.ofDays(1)
            assertEquals(PushResult.Later(null), send(endpoint, message))
        }

    @Test
    fun `sends nothing to a device of UnifiedPush`() =
        google {
            assertEquals(PushResult.Refused(null), send(SUBSCRIPTION, message))
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `the log has no secret`() =
        google {
            google.loginAnswers += MockResponse(code = 401, body = "access-0")
            google.answers += listOf(401, 401, 404, 429, 500).map { MockResponse(code = it, body = INSTALLATION) }
            repeat(times = 5) { send(endpoint, message) }

            assertTrue("${logger.lines}", "status 401" in "${logger.lines}")
            val secrets = listOf("access-", INSTALLATION, "132905c2712edc7a", PHONE.value, "eyJ", PEM_LINES[1])
            secrets.forEach { assertFalse(it, it in "${logger.lines}") }
        }

    private fun google(
        isStalled: Boolean = false,
        test: suspend FcmSenderScene.() -> Unit,
    ) = runTest {
        server.use {
            server.dispatcher = google
            server.start()
            val sender =
                FcmSender(
                    account = serviceAccount("${server.url("/token")}"),
                    clock = clock,
                    logger = logger,
                    address = URI("http://localhost:${server.port}"),
                    dispatcher = dispatcherFor(isStalled),
                )
            FcmSenderScene(sender, scope = this).test()
        }
    }

    private fun errorBody(
        type: String,
        code: String,
    ) = """{"error":{"code":404,"message":"Not found.","status":"NOT_FOUND",""" +
        """"details":[{"@type":"type.googleapis.com/google.rpc.Help","links":[]},""" +
        """{"@type":"$type","errorCode":"$code"}]}}"""

    private fun textsOf(part: String) =
        Json
            .parseToJsonElement(Base64.getUrlDecoder().decode(part).decodeToString())
            .jsonObject
            .mapValues { it.value.jsonPrimitive.content }

    private class FcmSenderScene(
        sender: FcmSender,
        scope: CoroutineScope,
    ) : PushSender by sender,
        CoroutineScope by scope

    /** Gives a new access token for each login, and takes each message without another answer. */
    private class LocalGoogle : Dispatcher() {
        val logins = ConcurrentLinkedQueue<RecordedRequest>()
        val messages = ConcurrentLinkedQueue<RecordedRequest>()
        val loginAnswers = ConcurrentLinkedQueue<MockResponse>()
        val answers = ConcurrentLinkedQueue<MockResponse>()

        @Volatile
        var refused = ""

        fun usedTokens() = messages.map { it.headers["Authorization"].orEmpty().removePrefix("Bearer ") }

        override fun dispatch(request: RecordedRequest): MockResponse =
            if (request.url.encodedPath == "/token") {
                logins += request
                loginAnswers.poll() ?: MockResponse(
                    body = """{"access_token":"access-${logins.size}","expires_in":3600,"token_type":"Bearer"}""",
                )
            } else {
                messages += request
                val isRefused = request.headers["Authorization"] == "Bearer $refused"
                if (isRefused) MockResponse(code = 401) else answers.poll() ?: MockResponse(body = "{}")
            }
    }

    private class MovingClock : Clock() {
        var now: Instant = NOW

        override fun instant(): Instant = now

        override fun getZone(): ZoneId = ZoneOffset.UTC

        override fun withZone(zone: ZoneId): Clock = this
    }
}
