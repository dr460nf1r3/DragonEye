package org.dr460nf1r3.dragoneye.relay

import com.google.crypto.tink.apps.webpush.WebPushHybridDecrypt
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import org.dr460nf1r3.dragoneye.testing.stack.StackAlert
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.eventually
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey
import java.util.Base64
import java.util.UUID

/**
 * The test is the phone. It decrypts with Tink, so an error of the relay in the format cannot hide itself. The
 * phone also gets the alerts of the tests that run at the same time.
 */
class PushStackTest {
    private val alert = StackAlert()
    private val device = DeviceId.random()
    private val topic = "up${UUID.randomUUID().toString().filter(Char::isLetterOrDigit)}"
    private val keys = generateKeys()
    private val auth = ByteArray(16) { it.toByte() }
    private val endpoint =
        PushEndpoint.UnifiedPush(
            url = "${TestStack.ntfyUrl}/$topic?up=1",
            publicKey = BASE64_URL.encodeToString((keys.public as ECPublicKey).toBytes()),
            auth = BASE64_URL.encodeToString(auth),
        )

    @After
    fun leave() {
        alert.resolve()
        call("DELETE", body = null)
    }

    @Test
    fun `an alert reaches the phone through ntfy without its name`() =
        runTest {
            val body = Json.encodeToString<PushEndpoint>(endpoint).toRequestBody("application/json".toMediaType())
            assertEquals(204, call("PUT", body))
            val status = Json.decodeFromString<RelayStatus>(answerOf(RelayStatus.PATH) { get() }.second)
            assertTrue("$status", status.devices?.let { it >= 1 } == true)
            assertEquals(emptyList<String>(), status.failingTasks)

            alert.fire()
            val print = eventually(read = { alert.fingerprint()?.let(::Fingerprint) }) { true }
            val (start, firing) = eventually(read = { messageAbout(print) { it.firing } }) { true }
            alert.resolve()
            val (_, resolved) = eventually(read = { messageAbout(print) { it.resolved } }) { true }

            assertEquals(listOf(device, device), listOf(firing.device, resolved.device))
            assertFalse(alert.name in start)
        }

    private fun messageAbout(
        alert: Fingerprint,
        list: (PushMessage) -> List<Fingerprint>,
    ): Pair<String, PushMessage>? =
        messages()
            .map { it to checkNotNull(PushMessage.parse(it)) }
            .find { (_, message) -> alert in list(message) }

    private fun messages(): List<String> {
        val request = Request.Builder().url("${TestStack.ntfyUrl}/$topic/json?poll=1").build()
        val lines =
            TestStack
                .client()
                .newCall(request)
                .execute()
                .use { it.body.string().lines() }
        return lines.filter(String::isNotEmpty).map { line ->
            val message = Json.parseToJsonElement(line).jsonObject.getValue("message")
            decrypt(Base64.getDecoder().decode(message.jsonPrimitive.content))
        }
    }

    private fun decrypt(body: ByteArray): String =
        WebPushHybridDecrypt
            .Builder()
            .withAuthSecret(auth)
            .withRecipientPublicKey(keys.public as ECPublicKey)
            .withRecipientPrivateKey(keys.private as ECPrivateKey)
            .build()
            .decrypt(body, null)
            .decodeToString()

    private fun call(
        method: String,
        body: RequestBody?,
    ): Int = answerOf("${DeviceId.PATH}/${device.value}") { method(method, body) }.first

    private fun answerOf(
        path: String,
        method: Request.Builder.() -> Request.Builder,
    ): Pair<Int, String> {
        val request =
            Request
                .Builder()
                .url(TestStack.relayUrl + path)
                .header(name = "Authorization", value = "Bearer ${TestStack.relayToken}")
                .method()
                .build()
        return TestStack
            .client()
            .newCall(request)
            .execute()
            .use { it.code to it.body.string() }
    }
}
