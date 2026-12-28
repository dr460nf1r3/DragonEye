package org.dr460nf1r3.dragoneye.core.device.network

import okhttp3.tls.HeldCertificate
import org.junit.Assert.assertThrows
import org.junit.Test
import java.security.KeyStore
import java.security.cert.CertificateException

/** Proves the choice of the store. Robolectric has neither the store of Android nor its trust manager. */
class AndroidTransportTrustTest {
    private val authority = HeldCertificate.Builder().certificateAuthority(0).build()
    private val server = HeldCertificate.Builder().signedBy(authority).build()
    private val trust =
        AndroidTransportTrust {
            KeyStore.getInstance(KeyStore.getDefaultType()).apply {
                load(null)
                setCertificateEntry("user:home", authority.certificate)
            }
        }

    @Test
    fun `trusts an authority of the user only if the profile says so`() {
        trust.trustManager(includesUserStore = true).checkServerTrusted(chain(), "ECDHE_ECDSA")

        assertThrows(CertificateException::class.java) {
            trust.trustManager(includesUserStore = false).checkServerTrusted(chain(), "ECDHE_ECDSA")
        }
    }

    private fun chain() = arrayOf(server.certificate, authority.certificate)
}
