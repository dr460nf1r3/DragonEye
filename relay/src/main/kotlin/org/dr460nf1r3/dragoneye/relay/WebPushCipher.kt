package org.dr460nf1r3.dragoneye.relay

import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import java.nio.ByteBuffer
import java.security.KeyPair
import java.security.SecureRandom
import java.security.interfaces.ECPublicKey
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts for one phone with RFC 8291, so the push service cannot read the message. Each key needs only one step of
 * HKDF, because none is longer than one hash.
 */
internal class WebPushCipher(
    private val newKeys: () -> KeyPair = ::generateKeys,
    private val newSalt: () -> ByteArray = { ByteArray(SALT).also(SecureRandom()::nextBytes) },
) {
    /** Fails with a [java.security.GeneralSecurityException] if the phone gave a broken key. */
    fun encrypt(
        text: ByteArray,
        endpoint: PushEndpoint.UnifiedPush,
    ): ByteArray {
        val phone = pointOf(endpoint.publicKey)
        val keys = newKeys()
        val salt = newSalt()
        val relayPoint = (keys.public as ECPublicKey).toBytes()
        val shared =
            KeyAgreement.getInstance("ECDH").run {
                init(keys.private)
                doPhase(phone, true)
                generateSecret()
            }
        val secret = hash(key = Base64.getUrlDecoder().decode(endpoint.auth), text = shared)
        val input =
            expand(key = secret, info = "WebPush: info\u0000".encodeToByteArray() + phone.toBytes() + relayPoint)
        val first = hash(key = salt, text = input)
        val key = expand(key = first, info = "Content-Encoding: aes128gcm\u0000".encodeToByteArray()).copyOf(KEY)
        val nonce = expand(key = first, info = "Content-Encoding: nonce\u0000".encodeToByteArray()).copyOf(NONCE)
        val body =
            Cipher.getInstance("AES/GCM/NoPadding").run {
                init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
                doFinal(text + LAST_RECORD)
            }
        val sizes = ByteBuffer.allocate(Int.SIZE_BYTES + 1).putInt(RECORD).put(relayPoint.size.toByte())
        return salt + sizes.array() + relayPoint + body
    }

    private fun expand(
        key: ByteArray,
        info: ByteArray,
    ): ByteArray = hash(key = key, text = info + 1)

    private fun hash(
        key: ByteArray,
        text: ByteArray,
    ): ByteArray =
        Mac.getInstance("HmacSHA256").run {
            init(SecretKeySpec(key, "HmacSHA256"))
            doFinal(text)
        }

    private companion object {
        const val SALT = 16
        const val KEY = 16
        const val NONCE = 12
        const val TAG_BITS = 128
        const val RECORD = 4096
        const val LAST_RECORD: Byte = 2
    }
}
