package org.dr460nf1r3.dragoneye.relay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import java.math.BigInteger
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.KeyPair
import java.security.spec.ECPrivateKeySpec
import java.util.Base64

/** The values are the example in section 5 and appendix A of RFC 8291. */
class WebPushCipherTest {
    private val text = "When I grow up, I want to be a watermelon"

    @Test
    fun `encrypts the example of the RFC`() {
        val expected =
            "DGv6ra1nlYgDCS1FRnbzlwAAEABBBP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8" +
                "wEqKK6PBru3jl7A_yl95bQpu6cVPTpK4Mqgkf1CXztLVBSt2Ks3oZwbuwXPXLWyouBWLVWGNWQexSgSxsj_Qulcy4a-fN"
        val cipher = WebPushCipher(newKeys = ::keysOfRelay, newSalt = { bytes("DGv6ra1nlYgDCS1FRnbzlw") })

        val body = cipher.encrypt(text.encodeToByteArray(), SUBSCRIPTION)

        assertEquals(expected, Base64.getUrlEncoder().withoutPadding().encodeToString(body))
    }

    /** The same key and salt for two messages would show both of them. */
    @Test
    fun `each message has a new key and salt`() {
        val (one, other) = List(2) { WebPushCipher().encrypt(text.encodeToByteArray(), SUBSCRIPTION) }

        assertFalse(one.take(16) == other.take(16))
        assertFalse(one.slice(21..85) == other.slice(21..85))
    }

    @Test
    fun `refuses a key that is not on the curve`() {
        val broken = SUBSCRIPTION.copy(publicKey = "B" + "A".repeat(86))

        assertThrows(GeneralSecurityException::class.java) { WebPushCipher().encrypt(ByteArray(1), broken) }
    }

    private fun keysOfRelay(): KeyPair {
        val public =
            pointOf("BP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A8")
        val number = BigInteger(1, bytes("yfWPiYE-n46HLnH0KqZOF1fJJU3MYrct3AELtAQ-oRw"))
        return KeyPair(public, KeyFactory.getInstance("EC").generatePrivate(ECPrivateKeySpec(number, public.params)))
    }

    private fun bytes(text: String) = Base64.getUrlDecoder().decode(text)
}
