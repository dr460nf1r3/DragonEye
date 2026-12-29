package org.dr460nf1r3.dragoneye.data.news

import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.junit.rules.ExternalResource

/** Two servers with the same name and different ports, and a client that trusts them. */
class FeedServers : ExternalResource() {
    val first = MockWebServer()
    val second = MockWebServer()

    private val certificate = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
    private val trust = HandshakeCertificates.Builder().addTrustedCertificate(certificate.certificate).build()
    val client: OkHttpClient =
        OkHttpClient.Builder().sslSocketFactory(trust.sslSocketFactory(), trust.trustManager).build()

    val site get() = "localhost:${first.port}"
    val otherSite get() = "localhost:${second.port}"

    override fun before() {
        val held = HandshakeCertificates.Builder().heldCertificate(certificate).build()
        listOf(first, second).forEach { server ->
            server.useHttps(held.sslSocketFactory())
            server.start()
        }
    }

    override fun after() {
        listOf(first, second).forEach(MockWebServer::close)
    }
}
