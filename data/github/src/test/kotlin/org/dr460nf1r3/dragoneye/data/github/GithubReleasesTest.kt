package org.dr460nf1r3.dragoneye.data.github

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.SocketEffect
import org.dr460nf1r3.dragoneye.core.update.CHANGELOG_LIMIT
import org.dr460nf1r3.dragoneye.core.update.CheckFailure
import org.dr460nf1r3.dragoneye.core.update.Release
import org.dr460nf1r3.dragoneye.core.update.ReleaseAnswer
import org.dr460nf1r3.dragoneye.core.update.ReleaseVersion
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val PATH = "/repos/dr460nf1r3/dragoneye/releases/latest"
private val VERSION = ReleaseVersion(major = 1, minor = 3, patch = 0)

class GithubReleasesTest {
    private val server = MockWebServer()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(Timeout.seconds(30)).around(CloseRule(server))
    private val releases by lazy { GithubReleases(server.url(PATH), timeout = 10.seconds) }

    @Before
    fun start() {
        server.start()
    }

    @Test
    fun `reads the version and the changes, and nothing else of the answer`() {
        val body = """{"tag_name":"1.3.0","body":"- A\r\n- B","html_url":"https://evil.example","draft":false}"""

        assertEquals(found("- A\r\n- B"), answerTo(MockResponse(body = body)))
        assertEquals(found(""), answerTo(MockResponse(body = """{"tag_name":"1.3.0","body":null}""")))
        assertEquals(found(""), answerTo(MockResponse(body = """{"tag_name":"1.3.0"}""")))
    }

    /** GitHub gets nothing about the user, so a new header must be a decision. */
    @Test
    fun `the request has only the fixed headers`() {
        val cookie =
            MockResponse
                .Builder()
                .addHeader(name = "Set-Cookie", value = "id=1")
                .addHeader(name = "ETag", value = "\"1\"")
        repeat(2) { answerTo(cookie.body(RELEASE).build()) }

        repeat(2) {
            val request = server.takeRequest()
            val expected =
                mapOf(
                    "Accept" to "application/vnd.github+json",
                    "Accept-Encoding" to "gzip",
                    "Connection" to "Keep-Alive",
                    "Host" to "${server.hostName}:${server.port}",
                    "User-Agent" to "DragonEye",
                    "X-GitHub-Api-Version" to "2026-03-10",
                )
            assertEquals(expected, request.headers.toMap())
            assertEquals("GET $PATH", "${request.method} ${request.target}")
        }
    }

    @Test
    fun `gives the reason for each status`() {
        val expected =
            mapOf(
                301 to CheckFailure.UNREADABLE,
                401 to CheckFailure.UNREADABLE,
                403 to CheckFailure.LIMIT_REACHED,
                404 to CheckFailure.NO_RELEASE,
                429 to CheckFailure.LIMIT_REACHED,
                500 to CheckFailure.UNREADABLE,
            )

        assertEquals(expected, expected.mapValues { (status, _) -> failureOf(MockResponse(code = status)) })
    }

    @Test
    fun `does not follow a redirect to another address`() {
        val location = server.url("/other").toString()

        assertEquals(
            CheckFailure.UNREADABLE,
            failureOf(
                MockResponse
                    .Builder()
                    .code(302)
                    .addHeader(name = "Location", value = location)
                    .build(),
            ),
        )
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `refuses an answer that is not a release`() {
        val bodies =
            listOf(
                "",
                "<html>",
                "[]",
                """{"tag_name":"1.3.0"""",
                """{"body":"- A"}""",
                """{"tag_name":"v1.3.0"}""",
                """{"tag_name":"1.3.0/../../../evil"}""",
                """{"tag_name":"1.300.0"}""",
            )

        val others = bodies.filter { failureOf(MockResponse(body = it)) != CheckFailure.UNREADABLE }

        assertEquals(emptyList<String>(), others)
    }

    @Test
    fun `keeps only the start of a long text`() {
        val answer = answerTo(MockResponse(body = releaseWith("x".repeat(500_000)))) as ReleaseAnswer.Found

        assertEquals(CHANGELOG_LIMIT, answer.release.changes.length)
    }

    @Test
    fun `stops to read an answer of more than one megabyte`() {
        val large = MockResponse.Builder().chunkedBody(releaseWith("x".repeat(1_048_576)), 65_536).build()

        assertEquals(CheckFailure.UNREADABLE, failureOf(large))
    }

    @Test
    fun `a server that does not answer in time or closes the connection is not reachable`() {
        val slow =
            MockResponse
                .Builder()
                .body(RELEASE)
                .headersDelay(20, TimeUnit.SECONDS)
                .build()
        val impatient = GithubReleases(server.url(PATH), timeout = 200.milliseconds)
        server.enqueue(slow)
        assertEquals(ReleaseAnswer.Failed(CheckFailure.UNREACHABLE), runBlocking { impatient.latest() })

        server.close()
        assertEquals(ReleaseAnswer.Failed(CheckFailure.UNREACHABLE), runBlocking { releases.latest() })
    }

    @Test
    fun `an answer that ends too early is not reachable`() {
        val broken =
            MockResponse
                .Builder()
                .body(RELEASE)
                .onResponseBody(SocketEffect.ShutdownConnection)
                .build()

        assertEquals(CheckFailure.UNREACHABLE, failureOf(broken))
    }

    @Test
    fun `asks the API of this project and opens its page`() {
        assertEquals("https://api.github.com$PATH", LATEST_RELEASE.toString())
        assertEquals("https://github.com/dr460nf1r3/dragoneye/releases/tag/1.3.0", releases.pageOf(VERSION))
    }

    private fun answerTo(response: MockResponse): ReleaseAnswer {
        server.enqueue(response)
        return runBlocking { releases.latest() }
    }

    private fun failureOf(response: MockResponse): CheckFailure? =
        (answerTo(response) as? ReleaseAnswer.Failed)?.failure

    private fun found(changes: String) = ReleaseAnswer.Found(Release(VERSION, changes))

    private companion object {
        val RELEASE = releaseWith("- A")

        fun releaseWith(changes: String) = """{"tag_name":"1.3.0","body":"$changes"}"""
    }
}
