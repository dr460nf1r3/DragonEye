package org.dr460nf1r3.dragoneye.testing.stack

import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.decodeCertificatePem
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.Proxy
import java.net.UnknownHostException
import javax.net.ssl.X509TrustManager

/** The addresses and the certificate authority of the stack that `nix run .#stack` starts. */
object TestStack {
    internal const val CLIENT_ID = "dragoneye"

    /** A user that only Grafana knows. It has the role Editor. */
    const val LOCAL_USER = "local"
    const val LOCAL_PASSWORD = "dragon:eye"
    private const val START = "Start it with `nix run .#stack`."
    private val domain = setting("DRAGONEYE_DOMAIN")

    val issuer: String = "https://auth.$domain:8443"
    val grafanaUrl: String = "https://grafana.$domain:8443"
    val feedUrl: String = "https://feed.$domain:8443/feed.xml"
    val relayUrl: String = "https://relay.$domain:8443"

    /** The push server of UnifiedPush. */
    val ntfyUrl: String = "https://ntfy.$domain:8443"

    /** The directory with the files that the stack makes. */
    val state: File = File(setting("DRAGONEYE_STATE"))

    val profile: Profile =
        Profile(
            id = ProfileId("test-stack"),
            name = "Test stack",
            login = LoginMethod.Oidc(issuer, CLIENT_ID),
            grafanaUrl = grafanaUrl,
            prometheusUid = "prometheus",
            alertmanagerUid = "alertmanager",
            lokiUid = "loki",
            relayUrl = relayUrl,
            areUserCertificatesTrusted = false,
        )

    /** The token of a service account with the role Viewer, which Grafana makes when the stack starts. */
    val serviceToken: String by lazy { read("grafana-viewer-token") }

    /** The access token of the relay, which `scripts/stack-setup.sh` makes. */
    val relayToken: String by lazy { read("relay/access-token") }

    private val certificates: HandshakeCertificates by lazy {
        val file = File(state, "caddy/pki/authorities/local/root.crt")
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

    /** The same client on a device that lost its connection. */
    fun disconnectedClient(): OkHttpClient =
        client()
            .newBuilder()
            .connectionPool(ConnectionPool())
            .dns { host -> throw UnknownHostException(host) }
            .build()

    private fun requireAnswer(client: OkHttpClient) {
        val request = Request.Builder().url("$issuer/api/health").build()
        try {
            client.newCall(request).execute().use { check(it.isSuccessful) { "Authelia is not ready: $it" } }
        } catch (exception: IOException) {
            throw IllegalStateException("The test stack does not answer at ${request.url}. $START", exception)
        }
    }

    private fun read(name: String): String {
        val file = File(state, name)
        check(file.isFile) { "The test stack has no token, because $file is missing. $START" }
        return file.readText().trim()
    }

    private fun setting(name: String): String =
        checkNotNull(System.getenv(name)) { "$name is not set. Run the test with the Gradle task stackTest." }
}
