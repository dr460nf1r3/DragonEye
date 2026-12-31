package org.dr460nf1r3.dragoneye

import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import java.net.HttpURLConnection
import java.util.concurrent.ConcurrentHashMap

private val ANSWERS =
    mapOf(
        "/api/user" to """{"login":"kim","name":"Kim"}""",
        "/api/search" to
            """
            [{"uid":"node","title":"Node overview","folderTitle":"Linux","tags":["os"],"isStarred":true},
            {"uid":"traefik","title":"Traefik","folderTitle":"Network","isStarred":true},
            {"uid":"disks","title":"Disks","folderTitle":"Linux","tags":["os","hardware"]},
            {"uid":"mysql","title":"MySQL","folderTitle":"Databases"}]
            """.trimIndent(),
    )

/** A Grafana on this computer with a user and a list of dashboards. The user of the phone installed its authority. */
class LocalGrafana : TestRule {
    private val certificate =
        HeldCertificate
            .Builder()
            .addSubjectAlternativeName("localhost")
            .addSubjectAlternativeName("127.0.0.1")
            .build()
    private val server = MockWebServer()
    private val answers = ConcurrentHashMap(ANSWERS.mapValues { (_, body) -> { MockResponse(body = body) } })

    /** The path of each request. */
    val asked: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val dispatcher =
        object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.url.encodedPath.also(asked::add)
                return answers[path]?.invoke() ?: MockResponse(code = HttpURLConnection.HTTP_NOT_FOUND)
            }
        }

    /** The same server with another host, because the app refuses a relay that has the address of Grafana. */
    val otherUrl: String get() = "https://127.0.0.1:${server.port}"

    override fun apply(
        base: Statement,
        description: Description,
    ): Statement = RuleChain.outerRule(Running()).around(FakeKeystore(certificate.certificate)).apply(base, description)

    /** The [answer] runs on a thread of the server, so it can wait. */
    fun answer(
        path: String,
        answer: () -> MockResponse,
    ) {
        answers[path] = answer
    }

    fun stop() {
        server.close()
    }

    fun profile(name: String): Profile =
        SAMPLE_PROFILE.copy(
            id = ProfileId(name),
            name = name,
            login = LoginMethod.ServiceAccount,
            grafanaUrl = "https://localhost:${server.port}",
            areUserCertificatesTrusted = true,
        )

    private inner class Running : ExternalResource() {
        override fun before() {
            server.useHttps(
                HandshakeCertificates
                    .Builder()
                    .heldCertificate(certificate)
                    .build()
                    .sslSocketFactory(),
            )
            server.dispatcher = dispatcher
            server.start()
        }

        override fun after() {
            stop()
        }
    }
}
