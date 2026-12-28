package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DEVICE = "8d8ac610-566d-4ef0-9c22-186b2a5ed793"
private const val LARGEST_PUSH = 4_096
private const val ENCRYPTION = 103

/** The relay and the app have separate updates. If one of these texts changes, an older one does not understand it. */
class WireFormatTest {
    private val unifiedPush =
        PushEndpoint.UnifiedPush(
            url = "https://push.example.org/up1",
            publicKey = "B".padEnd(length = 87, padChar = 'A'),
            auth = "A".repeat(22),
        )

    @Test
    fun `the message keeps its format`() {
        val message =
            PushMessage(DeviceId(DEVICE), firing = listOf(Fingerprint("a")), resolved = listOf(Fingerprint("b")))
        val text = """{"device":"$DEVICE","firing":["a"],"resolved":["b"]}"""

        assertEquals(text, message.toJson())
        assertEquals(message, PushMessage.parse(text))
        assertEquals(message, PushMessage.parse(text.dropLast(1) + ""","new":1}"""))
        listOf("", "{", "[]", "{}", "wake up").forEach { assertNull(it, PushMessage.parse(it)) }
    }

    /** A service refuses a message that is too large, and the operator would then hear nothing of a large outage. */
    @Test
    fun `a large message only has the first alerts and says so`() {
        val many = List(5_000) { Fingerprint("%016x".format(it)) }

        val message = PushMessage.naming(DeviceId(DEVICE), firing = many, resolved = many)
        val small = PushMessage.naming(DeviceId(DEVICE), firing = many.take(60), resolved = many.take(40))

        assertFalse(message.isComplete)
        assertEquals(many.take(PushMessage.MAX_ALERTS), message.firing)
        assertTrue(message.toJson().encodeToByteArray().size <= LARGEST_PUSH - ENCRYPTION)
        assertEquals(listOf(60, 40), listOf(small.firing.size, small.resolved.size))
        assertTrue(small.isComplete)
    }

    @Test
    fun `an endpoint keeps its format`() {
        val fcm = """{"type":"fcm","installation":"fid-1"}"""
        val keys = """"publicKey":"${unifiedPush.publicKey}","auth":"${unifiedPush.auth}""""
        val other = """{"type":"unifiedpush","url":"https://push.example.org/up1",$keys}"""

        assertEquals(fcm, Json.encodeToString<PushEndpoint>(PushEndpoint.Fcm("fid-1")))
        assertEquals(PushEndpoint.Fcm("fid-1"), Json.decodeFromString<PushEndpoint>(fcm))
        assertEquals(other, Json.encodeToString<PushEndpoint>(unifiedPush))
        assertEquals(unifiedPush, Json.decodeFromString<PushEndpoint>(other))
    }

    @Test
    fun `a registration keeps its format`() {
        val endpoint = """{"endpoint":{"type":"fcm","installation":"fid-1"}"""
        val matchers = """"matchers":[{"name":"team","value":"d.*","operation":"=~"}]"""
        val plain = DeviceRegistration(PushEndpoint.Fcm("fid-1"))
        val matcher = LabelMatcher(name = "team", value = "d.*", operation = LabelMatcher.Operation.MATCHES)
        val limited = plain.copy(matchers = listOf(matcher))

        assertEquals("$endpoint}", Json.encodeToString(plain))
        assertEquals("$endpoint,$matchers}", Json.encodeToString(limited))
        assertEquals(limited, Json.decodeFromString<DeviceRegistration>("$endpoint,$matchers}"))
    }

    @Test
    fun `the offer keeps its format`() {
        val app = FcmApp(projectId = "p", applicationId = "a", apiKey = "k", senderId = "s")
        val text = """{"vapidKey":"v","fcm":{"projectId":"p","applicationId":"a","apiKey":"k","senderId":"s"}}"""

        assertEquals(text, Json.encodeToString(PushOffer("v", app)))
        assertEquals(PushOffer("v", app), Json.decodeFromString<PushOffer>(text))
        assertEquals(PushOffer("v"), Json.decodeFromString<PushOffer>("""{"vapidKey":"v"}"""))
    }

    @Test
    fun `an endpoint without TLS or with a wrong key is not valid`() {
        assertTrue(unifiedPush.isValid)
        val addresses = listOf("http://push.example.org/up1", "https://a@push.example.org", "https:///up", "a b", "")
        addresses.forEach { assertFalse(it, unifiedPush.copy(url = it).isValid) }
        assertFalse(unifiedPush.copy(url = "https://push.example.org/" + "a".repeat(2_000)).isValid)
        listOf("", "A".repeat(87), unifiedPush.publicKey + "A", "B" + "*".repeat(86)).forEach {
            assertFalse(it, unifiedPush.copy(publicKey = it).isValid)
        }
        listOf("", "A".repeat(21), "+".repeat(22)).forEach { assertFalse(it, unifiedPush.copy(auth = it).isValid) }

        assertTrue(PushEndpoint.Fcm("cCw0_-1").isValid)
        listOf("", "a/b", "a".repeat(201)).forEach { assertFalse(it, PushEndpoint.Fcm(it).isValid) }
    }

    /** The HTTP client of the relay fails with an error of its own for a port that does not exist. */
    @Test
    fun `an endpoint needs a port that exists`() {
        listOf("", ":", ":1", ":65535").forEach { port ->
            assertTrue(port, unifiedPush.copy(url = "https://push.example.org$port/up1").isValid)
        }
        listOf(":0", ":65536", ":99999", ":99999999999").forEach { port ->
            assertFalse(port, unifiedPush.copy(url = "https://push.example.org$port/up1").isValid)
        }
    }

    /** Who knows an endpoint can send to the phone, so it must not be in a log. */
    @Test
    fun `an endpoint does not show its address`() {
        listOf(unifiedPush, PushEndpoint.Fcm("fid-1")).forEach { endpoint ->
            assertTrue("$endpoint", listOf("example", "fid-1", unifiedPush.auth).none { it in "$endpoint" })
        }
    }

    @Test
    fun `a device has a random ID`() {
        assertTrue(DeviceId.random().isValid)
        assertFalse(DeviceId.random() == DeviceId.random())
        listOf("", "../history", DEVICE.uppercase(), DEVICE + "0").forEach { assertFalse(it, DeviceId(it).isValid) }
    }
}
