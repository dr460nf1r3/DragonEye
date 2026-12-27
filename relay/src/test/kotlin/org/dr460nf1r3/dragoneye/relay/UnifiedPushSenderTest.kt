package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Headers.Companion.headersOf
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigInteger
import java.security.KeyFactory
import java.security.Signature
import java.security.interfaces.ECPrivateKey
import java.security.spec.ECPrivateKeySpec
import java.time.Duration
import java.util.Base64

class UnifiedPushSenderTest {
    private val message = PushMessage(PHONE, firing = emptyList(), resolved = emptyList())
    private val key = SigningKey.generate()
    private val sender = UnifiedPushSender(key, CLOCK)

    @Test
    fun `sends an encrypted message with the headers of Web Push`() =
        server { endpoint ->
            enqueue(MockResponse(code = 201))

            assertEquals(PushResult.Delivered, sender.send(endpoint, message))

            val request = takeRequest()
            assertEquals("POST /up1", "${request.method} ${request.url.encodedPath}")
            val names = listOf("Content-Encoding", "TTL", "Urgency")
            assertEquals(listOf("aes128gcm", "86400", "high"), names.map { request.headers[it] })
            assertEquals(
                "salt, size, key, text, padding mark and tag",
                86L + message.toJson().length + 17,
                request.bodySize,
            )
        }

    /** A distributor such as the one of Mozilla refuses a message without this signature. */
    @Test
    fun `signs the origin of the push service for half a day`() =
        server { endpoint ->
            enqueue(MockResponse(code = 201))

            sender.send(endpoint, message)

            val header = checkNotNull(takeRequest().headers["Authorization"])
            val (token, public) = checkNotNull(Regex("vapid t=(.+), k=(.+)").matchEntire(header)).destructured
            assertEquals(key.publicKey, public)
            val (head, claims, signature) = token.split(".")
            assertEquals("ES256", jsonOf(head).getValue("alg").jsonPrimitive.content)
            val expected = mapOf("aud" to "http://localhost:$port", "exp" to "${NOW.epochSecond + 12 * 60 * 60}")
            assertEquals(expected, jsonOf(claims).mapValues { it.value.jsonPrimitive.content })
            val check = Signature.getInstance("SHA256withECDSAinP1363Format")
            check.initVerify(pointOf(public))
            check.update("$head.$claims".encodeToByteArray())
            assertTrue(check.verify(Base64.getUrlDecoder().decode(signature)))
        }

    @Test
    fun `tells what the answer means for the device`() =
        server { endpoint ->
            val meanings =
                mapOf(
                    200 to PushResult.Delivered,
                    302 to PushResult.Refused(302),
                    403 to PushResult.Refused(403),
                    404 to PushResult.Gone,
                    410 to PushResult.Gone,
                    413 to PushResult.Refused(413),
                    429 to PushResult.Later(null),
                    507 to PushResult.Later(null),
                )
            meanings.keys.forEach { enqueue(MockResponse(code = it, headers = headersOf("Location", "/"))) }

            assertEquals(meanings, meanings.mapValues { sender.send(endpoint, message) })
            assertEquals("It follows no redirect", meanings.size, requestCount)
        }

    @Test
    fun `waits as long as the push service wants`() =
        server { endpoint ->
            listOf("120", "Sun, 27 Dec 2026 07:00:00 GMT", "-1").forEach {
                enqueue(MockResponse(code = 429, headers = headersOf("Retry-After", it)))
            }

            val waits = List(3) { sender.send(endpoint, message) }

            assertEquals(listOf(Duration.ofMinutes(2), null, null).map(PushResult::Later), waits)
        }

    /** `HttpRequest.timeout` ends with the headers, so it does not end this answer. */
    @Test
    fun `does not wait for the body of an answer`() =
        server { endpoint ->
            enqueue(stalledAnswer(code = 201))
            enqueue(stalledAnswer(code = 503, headers = headersOf("Retry-After", "30")))

            val results = List(2) { sender.send(endpoint, message) }

            assertEquals(listOf(PushResult.Delivered, PushResult.Later(Duration.ofSeconds(30))), results)
        }

    @Test
    fun `tries again later without a connection`() =
        server { endpoint ->
            close()

            assertEquals(PushResult.Later(null), sender.send(endpoint, message))
        }

    /** Nobody can encrypt for such a key, so the device never gets a message. */
    @Test
    fun `a device with a broken key is gone`() =
        server { endpoint ->
            val broken = endpoint.copy(publicKey = "B" + "A".repeat(86))

            assertEquals(PushResult.Gone, sender.send(broken, message))
            assertEquals(PushResult.Refused(null), sender.send(PushEndpoint.Fcm("fid"), message))
        }

    /** The key of the relay is in each message, so its fault would remove the devices of all users. */
    @Test
    fun `a device stays when the relay cannot sign`() =
        server { endpoint ->
            val curve = (generateKeys().private as ECPrivateKey).params
            val zero = KeyFactory.getInstance("EC").generatePrivate(ECPrivateKeySpec(BigInteger.ZERO, curve))
            val broken = SigningKey.parse(public = key.publicKey, private = BASE64_URL.encodeToString(zero.encoded))

            assertEquals(PushResult.Refused(null), UnifiedPushSender(broken, CLOCK).send(endpoint, message))
            assertEquals(0, requestCount)
        }

    private fun server(test: suspend MockWebServer.(PushEndpoint.UnifiedPush) -> Unit) =
        runTest {
            MockWebServer().use { server ->
                server.start()
                server.test(SUBSCRIPTION.copy(url = "http://localhost:${server.port}/up1"))
            }
        }

    private fun jsonOf(part: String) =
        Json.parseToJsonElement(Base64.getUrlDecoder().decode(part).decodeToString()).jsonObject
}
