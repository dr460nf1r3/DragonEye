package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.auth.TransportTrust
import javax.net.ssl.X509TrustManager

/** Gives the trust managers of the test, for example the one of `TestStack` or of a `MockWebServer`. */
class FakeTransportTrust(
    private val system: X509TrustManager,
    private val systemAndUser: X509TrustManager = system,
) : TransportTrust {
    override fun trustManager(includesUserStore: Boolean): X509TrustManager =
        if (includesUserStore) systemAndUser else system
}
