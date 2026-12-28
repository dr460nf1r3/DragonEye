package org.dr460nf1r3.dragoneye.testing.stack

import com.google.crypto.tink.apps.webpush.WebPushHybridDecrypt
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import java.util.UUID

private const val COORDINATE = 32
private const val UNCOMPRESSED: Byte = 4

/**
 * A phone with a distributor at the ntfy of the stack. It decrypts with Tink, so an error of the relay in the format
 * cannot hide itself. It also gets the alerts of the tests that run at the same time.
 */
class NtfyPhone {
    private val topic = "up${UUID.randomUUID().toString().filter(Char::isLetterOrDigit)}"
    private val auth = ByteArray(16) { it.toByte() }
    private val keys =
        KeyPairGenerator.getInstance("EC").run {
            initialize(ECGenParameterSpec("secp256r1"))
            generateKeyPair()
        }

    val endpoint: PushEndpoint.UnifiedPush =
        PushEndpoint.UnifiedPush(
            url = "${TestStack.ntfyUrl}/$topic?up=1",
            publicKey = textOf(byteArrayOf(UNCOMPRESSED) + pointOf(keys.public as ECPublicKey)),
            auth = textOf(auth),
        )

    /** The first message with the [alert] in this [list], or null until the relay sent it. */
    fun messageAbout(
        alert: Fingerprint,
        list: (PushMessage) -> List<Fingerprint>,
    ): String? = messages().find { alert in list(checkNotNull(PushMessage.parse(it))) }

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

    private fun pointOf(key: ECPublicKey) = bytesOf(key.w.affineX) + bytesOf(key.w.affineY)

    private fun bytesOf(coordinate: BigInteger): ByteArray {
        val bytes = coordinate.toByteArray().takeLast(COORDINATE).toByteArray()
        return ByteArray(COORDINATE - bytes.size) + bytes
    }

    private fun textOf(bytes: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
}
