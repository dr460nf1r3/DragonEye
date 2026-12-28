package org.dr460nf1r3.dragoneye.relay

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistration
import org.dr460nf1r3.dragoneye.testing.stack.TestStack

/** A phone of the user of the [token]. Each answer is the status and the body. */
internal class RelayClient(
    private val token: String,
) {
    fun get(path: String): Pair<Int, String> = answerOf(path) { get() }

    fun post(
        path: String,
        body: String,
    ): Pair<Int, String> = answerOf(path) { post(jsonOf(body)) }

    fun register(
        device: DeviceId,
        registration: DeviceRegistration,
    ): Int =
        answerOf("${DeviceRegistration.PATH}/${device.value}") { put(jsonOf(Json.encodeToString(registration))) }.first

    fun remove(device: DeviceId): Int = answerOf("${DeviceId.PATH}/${device.value}") { delete() }.first

    private fun jsonOf(text: String) = text.toRequestBody("application/json".toMediaType())

    private fun answerOf(
        path: String,
        method: Request.Builder.() -> Request.Builder,
    ): Pair<Int, String> {
        val request =
            Request
                .Builder()
                .url(TestStack.relayUrl + path)
                .header(name = "Authorization", value = "Bearer $token")
                .method()
                .build()
        return TestStack
            .client()
            .newCall(request)
            .execute()
            .use { it.code to it.body.string() }
    }
}
