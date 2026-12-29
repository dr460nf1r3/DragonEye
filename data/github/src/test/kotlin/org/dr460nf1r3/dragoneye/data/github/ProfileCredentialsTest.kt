package org.dr460nf1r3.dragoneye.data.github

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Headers.Companion.headersOf
import okhttp3.OkHttpClient
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.Authentication
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceNetwork
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLocalNetworkAccess
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakePendingEnds
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.dr460nf1r3.dragoneye.testing.fakes.FakeTransportTrust
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import java.time.Clock
import java.util.concurrent.TimeUnit

private const val RELEASE_PATH = "/releases/latest"
private const val PASSWORD_LOGIN = "Basic ZHJhZ29uOnBhc3N3b3JkLXNlY3JldA==" // trufflehog:ignore
private const val RELAY_LOGIN = "Bearer relay-secret"

/**
 * All servers have the host name of the simulated GitHub, so a cookie or a login that the process keeps for a host
 * would go there too.
 */
class ProfileCredentialsTest {
    private val github = MockWebServer()
    private val grafana = MockWebServer()
    private val relay = MockWebServer()

    @get:Rule
    val rules: RuleChain =
        RuleChain.outerRule(CloseRule(github)).around(CloseRule(grafana)).around(CloseRule(relay))

    private val certificate = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
    private val trusted = HandshakeCertificates.Builder().addTrustedCertificate(certificate.certificate).build()
    private val login =
        Authentication(
            transport =
                Transport(
                    client = OkHttpClient(),
                    trust = FakeTransportTrust(trusted.trustManager),
                    localNetwork = FakeLocalNetworkAccess(),
                    network = FakeDeviceNetwork(),
                ),
            storage = FakeSealedStorage(),
            endedLogins = FakePendingEnds(),
            clock = Clock.systemUTC(),
            logger = FakeLogger(),
        )

    @Before
    fun start() {
        val identity = HandshakeCertificates.Builder().heldCertificate(certificate).build()
        listOf(grafana, relay).forEach { server ->
            server.useHttps(identity.sslSocketFactory())
            server.start()
        }
        github.start()
    }

    @Test
    fun `GitHub gets no login, no token and no cookie of a profile, also with a redirect or a question for a login`() {
        proveThatTheProfileSendsItsCredentials()
        val answers =
            listOf(
                MockResponse(body = """{"tag_name":"1.3.0"}"""),
                answer(status = 302, "Location", grafana.url("/api/user").toString()),
                answer(status = 302, "Location", github.url("/other").toString()),
                answer(status = 401, "WWW-Authenticate", "Basic realm=\"Grafana\""),
                answer(status = 407, "Proxy-Authenticate", "Basic realm=\"Grafana\""),
            )
        answers.forEach(github::enqueue)
        val releases = GithubReleases(github.url(RELEASE_PATH))
        runBlocking { repeat(answers.size) { releases.latest() } }

        val requests = github.takeNewRequests()
        assertEquals(List(answers.size) { RELEASE_PATH }, requests.map { it.target })
        val credentials = setOf("authorization", "proxy-authorization", "cookie")
        val sent = requests.flatMap { request -> request.headers.names().filter { it.lowercase() in credentials } }
        assertEquals(emptyList<String>(), sent)
        assertEquals("A redirect reached Grafana", emptyList<RecordedRequest>(), grafana.takeNewRequests())
    }

    private fun proveThatTheProfileSendsItsCredentials() {
        val cookie = headersOf("Set-Cookie", "grafana_session=cookie-secret; Path=/")
        repeat(2) { grafana.enqueue(MockResponse(headers = cookie, body = """{"login":"dragon"}""")) }
        relay.enqueue(MockResponse(headers = cookie))
        val profile =
            SAMPLE_PROFILE.copy(
                login = LoginMethod.Password,
                grafanaUrl = grafana.url("/").toString(),
                relayUrl = relay.url("/").toString(),
            )
        val request = ApiRequest(ApiRequest.Method.GET, "/api/user")

        runBlocking {
            val result = login.sessions.signIn(profile, userName = "dragon", password = "password-secret")
            assertEquals(LoginResult.SignedIn, result)
            login.relayTokens.save(profile, "relay-secret").expectSuccess()
            login.http.send(profile, request).expectSuccess()
            login.relayHttp.send(profile, request).expectSuccess()
        }

        assertEquals(List(2) { PASSWORD_LOGIN }, grafana.takeNewRequests().map { it.headers["Authorization"] })
        assertEquals(listOf(RELAY_LOGIN), relay.takeNewRequests().map { it.headers["Authorization"] })
    }

    private fun answer(
        status: Int,
        vararg header: String,
    ) = MockResponse(code = status, headers = headersOf(*header))

    private fun MockWebServer.takeNewRequests(): List<RecordedRequest> =
        generateSequence { takeRequest(timeout = 0, TimeUnit.MILLISECONDS) }.toList()
}
