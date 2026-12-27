package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse.BodyHandlers
import java.security.GeneralSecurityException
import java.time.Clock
import java.time.Duration

/** Sends a Web Push message to the server of the distributor that the user chose. It never follows a redirect. */
class UnifiedPushSender(
    private val key: SigningKey,
    private val clock: Clock,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : PushSender {
    override val way: PushWay = PushWay.UNIFIED_PUSH

    private val cipher = WebPushCipher()
    private val client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build()

    override suspend fun send(
        endpoint: PushEndpoint,
        message: PushMessage,
    ): PushResult =
        if (endpoint is PushEndpoint.UnifiedPush) {
            encrypt(message, endpoint)?.let { sendTo(endpoint, it) } ?: PushResult.Gone
        } else {
            PushResult.Refused(status = null)
        }

    // Null if the phone gave a broken key, so nobody can ever send to this device.
    private fun encrypt(
        message: PushMessage,
        endpoint: PushEndpoint.UnifiedPush,
    ): ByteArray? =
        try {
            cipher.encrypt(message.toJson().encodeToByteArray(), endpoint)
        } catch (_: GeneralSecurityException) {
            null
        }

    // A fault of the signature is one of the relay, and the devices must survive it.
    private suspend fun sendTo(
        endpoint: PushEndpoint.UnifiedPush,
        body: ByteArray,
    ): PushResult =
        try {
            val request = requestFor(endpoint, body)
            runInterruptible(dispatcher) { client.send(request, BodyHandlers.discarding()) }.toPushResult()
        } catch (_: GeneralSecurityException) {
            PushResult.Refused(status = null)
        } catch (_: IOException) {
            PushResult.Later(after = null)
        }

    private fun requestFor(
        endpoint: PushEndpoint.UnifiedPush,
        body: ByteArray,
    ): HttpRequest {
        val address = URI(endpoint.url)
        val expiry = clock.instant() + SIGNATURE_LIFE
        val claims = """{"aud":"${address.scheme}://${address.authority}","exp":${expiry.epochSecond}}"""
        return HttpRequest
            .newBuilder(address)
            .timeout(TIMEOUT)
            .header("Authorization", "vapid t=${key.sign(claims)}, k=${key.publicKey}")
            .header("Content-Encoding", "aes128gcm")
            .header("TTL", "${MESSAGE_LIFE.toSeconds()}")
            .header("Urgency", "high")
            .POST(BodyPublishers.ofByteArray(body))
            .build()
    }

    private companion object {
        val TIMEOUT: Duration = Duration.ofSeconds(10)

        /** RFC 8292 permits 24 hours, and the clock of the other server can be different. */
        val SIGNATURE_LIFE: Duration = Duration.ofHours(12)
    }
}
