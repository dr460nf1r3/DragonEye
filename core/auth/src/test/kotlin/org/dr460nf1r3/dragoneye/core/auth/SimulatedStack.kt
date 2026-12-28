package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import mockwebserver3.SocketEffect
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Protocol
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.rules.ExternalResource
import java.net.URLEncoder
import java.security.MessageDigest
import java.time.Clock
import java.util.Base64
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.X509TrustManager

/**
 * An OIDC provider and Grafana on one port, and on another one a relay that only accepts [RELAY_TOKEN]. The provider
 * rotates the refresh tokens and accepts each one only once, and a test changes what it supports.
 */
internal class SimulatedStack(
    private val protocol: Protocol = Protocol.HTTP_1_1,
) : ExternalResource() {
    private val certificate = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
    private val server = MockWebServer()
    private val relay = MockWebServer()
    private val answers = Answers()
    private val relayAnswers = RelayAnswers()
    private val counter = AtomicInteger()
    private val codes = mutableMapOf<String, HttpUrl>()
    private val refreshTokens = CopyOnWriteArrayList<String>()
    private val identityTokens = CopyOnWriteArrayList<String>()
    val accessTokens = CopyOnWriteArrayList<String>()

    /** Who has which `Authorization` header, as the answer of Grafana for that user. */
    val grafanaUsers = mutableMapOf<String, String>()
    val requests = CopyOnWriteArrayList<RecordedRequest>()

    val relayRequests = CopyOnWriteArrayList<RecordedRequest>()
    var relayOverride: MockResponse? = null

    /** Replaces every answer of Grafana, as [relayOverride] does for the relay. */
    var grafanaOverride: MockResponse? = null

    /** What the test changes: the answer for a path, before the simulated one. */
    var override: (RecordedRequest) -> MockResponse? = { null }
    var tokenLifetime: Int? = 3600

    /** Fields that replace those of the provider. A field with null is not in the answer. */
    var metadata = emptyMap<String, JsonElement?>()
    var tokenFields = emptyMap<String, JsonElement?>()
    var identityClaims = emptyMap<String, JsonElement?>()

    /** The time that the ID tokens use. */
    var clock: Clock = MovableClock()
    var isIdentityRenewed = false

    val base get() = "https://localhost:${server.port}"
    val relayUrl get() = "https://localhost:${relay.port}/relay"
    val trustManager = trustIn(certificate)

    /** Knows a certificate authority, but not the one of the server. */
    val otherTrustManager = trustIn(HeldCertificate.Builder().build())
    val profile get() =
        SAMPLE_PROFILE.copy(
            login = LoginMethod.Oidc(issuer = base, clientId = "dragoneye"),
            grafanaUrl = "$base/grafana",
            relayUrl = relayUrl,
        )

    override fun before() {
        start(server, answers)
        start(relay, relayAnswers)
    }

    fun stopGrafana() = server.close()

    override fun after() {
        stopGrafana()
        relay.close()
    }

    private fun start(
        server: MockWebServer,
        dispatcher: Dispatcher,
    ) {
        val identity = HandshakeCertificates.Builder().heldCertificate(certificate).build()
        server.useHttps(identity.sslSocketFactory())
        server.protocols = listOf(protocol, Protocol.HTTP_1_1).distinct()
        server.dispatcher = dispatcher
        server.start()
    }

    /** What the browser does: the user signs in, and the server redirects to the app. */
    fun approve(authorizationUrl: String): String {
        val page = authorizationUrl.toHttpUrl()
        val state = page.queryParameter("state").orEmpty()
        val code = "code-${counter.incrementAndGet()}"
        codes[code] = page
        return "${page.queryParameter("redirect_uri").orEmpty()}?code=$code&iss=${URLEncoder.encode(base, "UTF-8")}" +
            "&state=$state"
    }

    fun requestsTo(path: String): List<RecordedRequest> = requests.filter { it.url.encodedPath == path }

    fun revokeAccess() {
        accessTokens.clear()
        identityTokens.clear()
    }

    fun revokeAll() {
        revokeAccess()
        refreshTokens.clear()
    }

    private fun answer(request: RecordedRequest): MockResponse =
        when (request.url.encodedPath) {
            "/.well-known/openid-configuration" -> json(configuration())
            TOKEN_PATH -> tokenAnswer(formOf(request))
            "/userinfo" -> authorized(request) { json(IDENTITY) }
            REVOCATION_PATH -> MockResponse().also { refreshTokens -= formOf(request)["token"].orEmpty() }
            else -> authorized(request) { json("""{"path":"${request.target}"}""") }
        }

    private fun configuration() =
        jsonOf(
            "issuer" to base,
            "authorization_endpoint" to "$base/authorize",
            "token_endpoint" to base + TOKEN_PATH,
            "userinfo_endpoint" to "$base/userinfo",
            "revocation_endpoint" to base + REVOCATION_PATH,
            "authorization_response_iss_parameter_supported" to true,
        ).with(metadata).toString()

    private fun tokenAnswer(form: Map<String, String>): MockResponse {
        val page = codes.remove(form["code"])
        val isKnown =
            if (form["grant_type"] == "refresh_token") {
                refreshTokens.remove(form["refresh_token"])
            } else {
                page?.queryParameter("code_challenge") == challengeOf(form["code_verifier"].orEmpty())
            }
        if (!isKnown || form["client_id"] != "dragoneye") return INVALID_GRANT
        val number = counter.incrementAndGet()
        accessTokens += "access-secret-$number"
        refreshTokens += "refresh-secret-$number"
        return json(
            jsonOf(
                "access_token" to "access-secret-$number",
                "refresh_token" to "refresh-secret-$number",
                "expires_in" to tokenLifetime,
                "id_token" to if (page != null || isIdentityRenewed) identityOf(page, number) else null,
            ).with(tokenFields).toString(),
        )
    }

    private fun identityOf(
        page: HttpUrl?,
        number: Int,
    ): String {
        val claims =
            jsonOf(
                "iss" to base,
                "sub" to "user-1",
                "aud" to "dragoneye",
                "nonce" to page?.queryParameter("nonce"),
                "exp" to clock.instant().epochSecond + IDENTITY_LIFETIME,
                "jti" to "$number",
            ).with(identityClaims)
        val parts = listOf("{}", claims.toString(), "signature")
        return parts.joinToString(".") { BASE64.encodeToString(it.toByteArray()) }.also(identityTokens::add)
    }

    private fun authorized(
        request: RecordedRequest,
        answer: () -> MockResponse,
    ): MockResponse {
        val header = request.headers["Authorization"].orEmpty()
        val sent = header.removePrefix("Bearer ")
        return when {
            header in grafanaUsers -> json(grafanaUsers.getValue(header))
            sent in accessTokens || sent in identityTokens -> answer()
            else -> MockResponse(code = 401, body = """{"message":"Invalid JWT"}""")
        }
    }

    private inner class Answers : Dispatcher() {
        override fun dispatch(request: RecordedRequest): MockResponse {
            requests += request
            return grafanaOverride ?: override(request) ?: answer(request)
        }

        /** MockWebServer takes the end of an HTTP/2 connection from here, and not from [dispatch]. */
        override fun peek(): MockResponse = grafanaOverride ?: super.peek()
    }

    private inner class RelayAnswers : Dispatcher() {
        override fun dispatch(request: RecordedRequest): MockResponse {
            relayRequests += request
            val isAccepted = request.headers["Authorization"] == "Bearer $RELAY_TOKEN"
            return relayOverride ?: if (isAccepted) json("{}") else MockResponse(code = 401, body = REFUSAL)
        }

        override fun peek(): MockResponse = relayOverride ?: super.peek()
    }

    companion object {
        const val RELAY_TOKEN = "relay-secret"

        /** The connection ends after the server has the request. */
        val LOST_ANSWER = MockResponse.Builder().onResponseStart(SocketEffect.CloseSocket()).build()
        private const val REFUSAL = """{"message":"Not the token of the relay"}"""
        const val TOKEN_PATH = "/token"
        const val REVOCATION_PATH = "/revoke"
        const val IDENTITY_LIFETIME = 600
        const val IDENTITY =
            """{"sub":"user-1","preferred_username":"dragon","name":"Dragon Admin","email":"dragon@example.org"}"""
        val INVALID_GRANT = MockResponse(code = 400, body = """{"error":"invalid_grant"}""")
        private val BASE64 = Base64.getUrlEncoder().withoutPadding()

        private fun trustIn(certificate: HeldCertificate): X509TrustManager =
            HandshakeCertificates
                .Builder()
                .addTrustedCertificate(certificate.certificate)
                .build()
                .trustManager

        private fun jsonOf(vararg fields: Pair<String, Any?>): JsonObject =
            JsonObject(
                fields.toMap().mapValues { (_, value) ->
                    when (value) {
                        is Boolean -> JsonPrimitive(value)
                        is Number -> JsonPrimitive(value)
                        is String -> JsonPrimitive(value)
                        else -> JsonNull
                    }
                },
            )

        private fun JsonObject.with(changes: Map<String, JsonElement?>): JsonObject =
            JsonObject((this + changes).mapNotNull { (name, value) -> value?.let { name to it } }.toMap())

        fun json(text: String): MockResponse = MockResponse(body = text)

        fun formOf(request: RecordedRequest): Map<String, String> {
            val query = "https://localhost/?${request.body?.utf8().orEmpty()}".toHttpUrl()
            return query.queryParameterNames.associateWith { query.queryParameter(it).orEmpty() }
        }

        private fun challengeOf(verifier: String): String =
            BASE64.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
    }
}
