package org.dr460nf1r3.dragoneye.data.news

import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockResponseBody
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import mockwebserver3.SocketEffect
import okhttp3.Call
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.Credentials
import okhttp3.EventListener
import okhttp3.Headers.Companion.headersOf
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import okio.BufferedSink
import org.dr460nf1r3.dragoneye.core.dashboard.model.Feed
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems.Problem
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.zip.GZIPOutputStream

private const val ITEM =
    "<item><title>A &amp;amp; B</title><link>/post</link><pubDate>Thu, 10 Feb 2022 16:00:17 GMT</pubDate>" +
        "<description>&lt;p&gt;Text&lt;/p&gt;</description></item>"

// Names with a colon are the parts of the address in HTTP 2.
private val OF_EACH_CLIENT =
    setOf(":method", ":scheme", ":authority", ":path", "host", "connection", "accept-encoding", "user-agent")

class HttpFeedReaderTest {
    private val server = MockWebServer()
    private val other = MockWebServer()

    private val clock = MovingClock()
    private val certificate = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
    private val trust = HandshakeCertificates.Builder().addTrustedCertificate(certificate.certificate).build()
    private val client = OkHttpClient.Builder().sslSocketFactory(trust.sslSocketFactory(), trust.trustManager).build()
    private val site get() = "localhost:${server.port}"
    private val otherSite get() = "localhost:${other.port}"
    private val address get() = "https://$site/feed.xml"

    @Before
    fun encrypt() {
        val held = HandshakeCertificates.Builder().heldCertificate(certificate).build()
        listOf(server, other).forEach { stand ->
            stand.useHttps(held.sslSocketFactory())
            stand.start()
        }
    }

    @After
    fun close() {
        listOf(server, other).forEach(MockWebServer::close)
    }

    @Test
    fun `gives entries without markup and with a full link`() =
        runTest {
            server.enqueue(feed(ITEM))

            val entry =
                Feed.Entry(
                    title = "A & B",
                    text = "Text",
                    date = Instant.parse("2022-02-10T16:00:17Z"),
                    link = "https://$site/post",
                )
            assertEquals(Feed(site, listOf(entry)), read())
        }

    /** The client of the app has the login of Grafana. This test gives such a client to the reader. */
    @Test
    fun `sends no credential, no cookie and no word about the app or the dashboard`() =
        runTest {
            server.enqueue(MockResponse(code = 401, headers = headersOf("WWW-Authenticate", "Basic realm=\"x\"")))
            server.enqueue(feed(ITEM))
            val login = Credentials.basic(username = "user", password = "word")
            val grafana =
                client
                    .newBuilder()
                    .cookieJar(FixedCookies)
                    .authenticator { _, response -> response.request.withLogin(login) }
                    .build()

            assertEquals(Problem.REFUSED, HttpFeedReader(grafana, clock).read(address, setOf(site)).problem)

            assertEquals(1, server.requestCount)
            val headers =
                server
                    .takeRequest()
                    .headers
                    .names()
                    .map { it.lowercase() }
            assertEquals(emptyList<String>(), headers - OF_EACH_CLIENT)
        }

    @Test
    fun `asks no host that the user did not permit`() =
        runTest {
            assertEquals(Feed(site, problem = Problem.LOCKED), read(hosts = setOf(otherSite, "localhost")))
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `follows a redirect only to a permitted host`() =
        runTest {
            repeat(2) { server.enqueue(redirect("https://$otherSite/new")) }
            other.enqueue(feed(ITEM))

            assertEquals(Feed(otherSite, problem = Problem.LOCKED), read())
            assertEquals(0, other.requestCount)
            assertEquals(1, read(hosts = setOf(site, otherSite)).entries.size)
        }

    @Test
    fun `follows no redirect to an address without encryption and no circle`() =
        runTest {
            server.enqueue(redirect("http://$site/feed.xml"))
            assertEquals(Problem.NOT_ENCRYPTED, read().problem)

            repeat(10) { server.enqueue(redirect("/feed.xml")) }
            assertEquals(Problem.REFUSED, read().problem)
            assertEquals(1 + 6, server.requestCount)
        }

    @Test
    fun `an address that is missing or not encrypted is not asked`() =
        runTest {
            val reader = HttpFeedReader(client, clock)

            assertEquals(Feed("", problem = Problem.NO_ADDRESS), reader.read(" ", emptySet()))
            assertEquals(Problem.NOT_ENCRYPTED, reader.read("http://example.org/x", setOf("example.org:80")).problem)
            assertEquals(Problem.NOT_ENCRYPTED, reader.read("file:///etc/hosts", emptySet()).problem)
        }

    @Test
    fun `the usual port is no part of the host`() =
        runTest {
            val feed = HttpFeedReader(client, clock).read("https://feed.example.org/news.xml", emptySet())

            assertEquals("feed.example.org", feed.host)
        }

    @Test
    fun `refuses an answer that is too large, also a compressed one`() =
        runTest {
            server.enqueue(feed(" ".repeat(999_000) + ITEM))
            assertEquals(1, read().entries.size)

            server.enqueue(feed(" ".repeat(1_000_000)))
            assertEquals(Problem.TOO_LARGE, read(path = "/large").problem)

            val small = Compressed("<rss>" + " ".repeat(2_000_000) + "</rss>")
            server.enqueue(
                MockResponse
                    .Builder()
                    .body(small)
                    .setHeader(name = "Content-Encoding", value = "gzip")
                    .build(),
            )
            assertEquals(Problem.TOO_LARGE, read(path = "/gzip").problem)
        }

    @Test
    fun `an error of the server, a page and no answer are different problems`() =
        runTest {
            server.enqueue(MockResponse(code = 500))
            assertEquals(Problem.REFUSED, read().problem)
            server.enqueue(MockResponse(body = "<html></html>"))
            assertEquals(Problem.NO_FEED, read().problem)
            server.close()
            assertEquals(Problem.UNREACHABLE, read().problem)
        }

    @Test
    fun `asks for the same feed again only after some minutes`() =
        runTest {
            val reader = HttpFeedReader(client, clock)
            repeat(2) { server.enqueue(feed(ITEM)) }

            reader.read(address, setOf(site))
            clock.now = clock.now.plusSeconds(299)
            assertEquals(1, reader.read(address, setOf(site)).entries.size)
            assertEquals(1, server.requestCount)
            clock.now = clock.now.plusSeconds(2)
            reader.read(address, setOf(site))
            assertEquals(2, server.requestCount)
        }

    @Test
    fun `a server that refuses is not asked again at once, and one that does not answer is`() =
        runTest {
            val reader = HttpFeedReader(client, clock)
            server.enqueue(MockResponse(code = 500))
            repeat(2) { assertEquals(Problem.REFUSED, reader.read(address, setOf(site)).problem) }
            assertEquals(1, server.requestCount)

            other.protocols = listOf(Protocol.HTTP_1_1)
            other.dispatcher = Unstable
            val address = "https://$otherSite/feed.xml"
            repeat(2) { assertEquals(Problem.UNREACHABLE, reader.read(address, setOf(otherSite)).problem) }
            Unstable.isDown = false
            assertEquals(null, reader.read(address, setOf(otherSite)).problem)
        }

    @Test
    fun `a long feed has only its first entries`() =
        runTest {
            server.enqueue(feed(ITEM.repeat(101)))

            assertEquals(100, read().entries.size)
        }

    @Test
    fun `a host that is not permitted any more also loses its earlier answer`() =
        runTest {
            val reader = HttpFeedReader(client, clock)
            server.enqueue(redirect("https://$otherSite/new"))
            other.enqueue(feed(ITEM))
            reader.read(address, setOf(site, otherSite))

            server.enqueue(redirect("https://$otherSite/new"))

            assertEquals(Feed(otherSite, problem = Problem.LOCKED), reader.read(address, setOf(site)))
        }

    @Test
    fun `a title and a text have at most 500 characters and no hidden sign`() =
        runTest {
            val long = "a".repeat(450_000)
            server.enqueue(feed("<item><title>\u202Efdp.$long</title><description>$long</description></item>"))

            val entry = read().entries.single()

            assertEquals(listOf(500, 500), listOf(entry.title.length, entry.text.length))
            assertEquals("fdp.aaaa", entry.title.take(8))
        }

    /** Android sends a link to the browser through a buffer of one megabyte, and a larger one stops the app. */
    @Test
    fun `an entry with an endless link leads nowhere`() =
        runTest {
            val start = "https://$site/"
            listOf(2_048 to true, 2_049 to false, 600_000 to false).forEach { (length, isKept) ->
                val link = start + "a".repeat(length - start.length)
                server.enqueue(feed("<item><title>A</title><link>$link</link></item>"))

                val entry = read(path = "/$length").entries.single()

                assertEquals("$length", if (isKept) link else "", entry.link)
            }
        }

    /** The body still arrives after the head, and the few threads for calculations must not wait for a slow server. */
    @Test
    fun `waits for the body on the threads for the network`() =
        runTest {
            val threads = BodyThreads()
            val watched = client.newBuilder().eventListener(threads).build()
            server.enqueue(feed(ITEM))

            Executors.newSingleThreadExecutor { Thread(it, "network") }.asCoroutineDispatcher().use { network ->
                val feed = HttpFeedReader(watched, clock, network = network).read(address, setOf(site))

                assertEquals(1, feed.entries.size)
            }
            assertEquals(setOf("network"), threads.names)
        }

    private suspend fun read(
        path: String = "/feed.xml",
        hosts: Set<String> = setOf(site),
    ) = HttpFeedReader(client, clock).read("https://$site$path", hosts)

    private fun feed(items: String) = MockResponse(body = "<rss><channel>$items</channel></rss>")

    private fun redirect(address: String) = MockResponse(code = 302, headers = headersOf("Location", address))

    private fun Request.withLogin(login: String) = newBuilder().header(name = "Authorization", value = login).build()

    private class BodyThreads : EventListener() {
        val names: MutableSet<String> = ConcurrentHashMap.newKeySet()

        override fun responseBodyEnd(
            call: Call,
            byteCount: Long,
        ) {
            names += Thread.currentThread().name.substringBefore(" @")
        }
    }

    private class Compressed(
        text: String,
    ) : MockResponseBody {
        private val bytes =
            ByteArrayOutputStream().also { target -> GZIPOutputStream(target).use { it.write(text.toByteArray()) } }
        override val contentLength get() = bytes.size().toLong()

        override fun writeTo(sink: BufferedSink) {
            sink.write(ByteBuffer.wrap(bytes.toByteArray()))
        }
    }

    private object Unstable : Dispatcher() {
        var isDown = true

        override fun dispatch(request: RecordedRequest): MockResponse =
            if (isDown) {
                MockResponse.Builder().onResponseStart(SocketEffect.CloseSocket()).build()
            } else {
                MockResponse(body = "<rss/>")
            }
    }

    private object FixedCookies : CookieJar {
        override fun loadForRequest(url: HttpUrl) =
            listOf(
                Cookie
                    .Builder()
                    .name("grafana_session")
                    .value("secret")
                    .domain(url.host)
                    .build(),
            )

        override fun saveFromResponse(
            url: HttpUrl,
            cookies: List<Cookie>,
        ) = Unit
    }
}
