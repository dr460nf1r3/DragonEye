package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.health.RelayStatus
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import org.dr460nf1r3.dragoneye.testing.stack.NtfyPhone
import org.dr460nf1r3.dragoneye.testing.stack.StackAlert
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.eventually
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** The phone is a real one for the relay and for ntfy. */
class PushStackTest {
    private val alert = StackAlert()
    private val device = DeviceId.random()
    private val phone = NtfyPhone()

    @After
    fun leave() {
        alert.resolve()
        call("DELETE", body = null)
    }

    @Test
    fun `an alert reaches the phone through ntfy without its name`() =
        runTest {
            val body = Json.encodeToString<PushEndpoint>(phone.endpoint).toRequestBody("application/json".toMediaType())
            assertEquals(204, call("PUT", body))
            assertNotEquals("The status does not count the phone", 0, devicesInStatus() ?: 0)

            alert.fire()
            val print = eventually(read = { alert.fingerprint()?.let(::Fingerprint) }) { true }
            val start = eventually(read = { phone.messageAbout(print) { it.firing } }) { true }
            alert.resolve()
            val end = eventually(read = { phone.messageAbout(print) { it.resolved } }) { true }

            assertEquals(listOf(device, device), listOf(start, end).map { PushMessage.parse(it)?.device })
            assertFalse(alert.name in start)
        }

    private fun devicesInStatus(): Int? {
        val request =
            Request
                .Builder()
                .url("${TestStack.relayUrl}${RelayStatus.PATH}")
                .header(name = "Authorization", value = "Bearer ${TestStack.relayToken}")
                .build()
        val answer = TestStack.client().newCall(request).execute()
        return Json.decodeFromString<RelayStatus>(answer.use { it.body.string() }).devices
    }

    private fun call(
        method: String,
        body: RequestBody?,
    ): Int {
        val request =
            Request
                .Builder()
                .url("${TestStack.relayUrl}${DeviceId.PATH}/${device.value}")
                .header(name = "Authorization", value = "Bearer ${TestStack.relayToken}")
                .method(method, body)
                .build()
        return TestStack
            .client()
            .newCall(request)
            .execute()
            .use { it.code }
    }
}
