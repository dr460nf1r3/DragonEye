package org.dr460nf1r3.dragoneye.testing.stack

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.decodeCertificatePem
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.Proxy
import javax.net.ssl.X509TrustManager

/** The addresses and the certificate authority of the stack that `nix run .#stack` starts. */
object TestStack {
    private const val START = "Start it with `nix run .#stack`."
    private val domain = setting("DRAGONEYE_DOMAIN")

    val issuer: String = "https://auth.$domain:8443"
    val grafanaUrl: String = "https://grafana.$domain:8443"

    val profile: Profile =
        Profile(
            id = ProfileId("test-stack"),
            name = "Test stack",
            issuer = issuer,
            clientId = "dragoneye",
            grafanaUrl = grafanaUrl,
            prometheusUid = "prometheus",
            alertmanagerUid = "alertmanager",
            relayUrl = null,
            areUserCertificatesTrusted = false,
        )

    private val certificates: HandshakeCertificates by lazy {
        val file = File(setting("DRAGONEYE_STATE"), "caddy/pki/authorities/local/root.crt")
        check(file.isFile) { "The test stack never ran, because $file is missing. $START" }
        HandshakeCertificates.Builder().addTrustedCertificate(file.readText().decodeCertificatePem()).build()
    }

    /** Trusts only the certificate authority of the test stack. */
    val trustManager: X509TrustManager
        get() = certificates.trustManager

    private val connected: OkHttpClient by lazy {
        val loopback = InetAddress.getLoopbackAddress().address
        val client =
            OkHttpClient
                .Builder()
                .dns { host -> listOf(InetAddress.getByAddress(host, loopback)) }
                .proxy(Proxy.NO_PROXY)
                .sslSocketFactory(certificates.sslSocketFactory(), trustManager)
                .followRedirects(false)
                .build()
        client.also(::requireAnswer)
    }

    /** Fails if the stack does not run. It connects each host to this machine, where Caddy listens. */
    fun client(): OkHttpClient = connected

    private fun requireAnswer(client: OkHttpClient) {
        val request = Request.Builder().url("$issuer/api/health").build()
        try {
            client.newCall(request).execute().use { check(it.isSuccessful) { "Authelia is not ready: $it" } }
        } catch (exception: IOException) {
            throw IllegalStateException("The test stack does not answer at ${request.url}. $START", exception)
        }
    }

    private fun setting(name: String): String =
        checkNotNull(System.getenv(name)) { "$name is not set. Run the test with the Gradle task stackTest." }
}
