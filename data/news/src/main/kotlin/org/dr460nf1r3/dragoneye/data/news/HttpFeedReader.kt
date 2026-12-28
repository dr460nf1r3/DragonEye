package org.dr460nf1r3.dragoneye.data.news

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Authenticator
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.coroutines.executeAsync
import org.dr460nf1r3.dragoneye.core.dashboard.FeedReader
import org.dr460nf1r3.dragoneye.core.dashboard.model.Feed
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems.Problem
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

private const val LARGEST_ANSWER = 1_000_000L
private const val MOST_ENTRIES = 100
private const val MOST_REDIRECTS = 5
private const val HTTPS_PORT = 443

// Android sends a link to the browser through a buffer of a fixed size, and a larger one stops the app.
private const val LONGEST_LINK = 2_048
private val LONGEST_CALL = Duration.ofSeconds(15)

// A dashboard can refresh each second, and a feed has a new entry a few times a day.
private val KEEP = Duration.ofMinutes(5)

// The user or the network can change these at any time.
private val PASSING = setOf(Problem.LOCKED, Problem.UNREACHABLE)

/**
 * Reads RSS and Atom with a client of its own. It has no login, no cookies and no cache, and it follows a redirect only
 * to a permitted host. The body still arrives when the call returns, so it is read on the threads for the [network].
 */
public class HttpFeedReader(
    client: OkHttpClient,
    private val clock: Clock,
    private val calculation: CoroutineDispatcher = Dispatchers.Default,
    private val network: CoroutineDispatcher = Dispatchers.IO,
) : FeedReader {
    private val client =
        client
            .newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .cookieJar(CookieJar.NO_COOKIES)
            .authenticator(Authenticator.NONE)
            .cache(null)
            .callTimeout(LONGEST_CALL)
            .build()
    private val kept = ConcurrentHashMap<String, Kept>()

    override suspend fun read(
        address: String,
        hosts: Set<String>,
    ): Feed {
        val recent = kept[address]?.takeIf { it.readAt > clock.instant() - KEEP && hosts.containsAll(it.hosts) }
        val url = address.trim().toHttpUrlOrNull()
        return when {
            recent != null -> recent.feed
            url != null -> ask(address, url, hosts)
            address.isBlank() -> Feed(host = "", problem = Problem.NO_ADDRESS)
            else -> Feed(host = "", problem = Problem.NOT_ENCRYPTED)
        }
    }

    private suspend fun ask(
        address: String,
        url: HttpUrl,
        hosts: Set<String>,
    ): Feed {
        val call = FeedCall(hosts)
        val feed = call.read(url)
        if (feed.problem !in PASSING) kept[address] = Kept(feed, call.asked.toSet(), clock.instant())
        return feed
    }

    private inner class FeedCall(
        private val hosts: Set<String>,
    ) {
        val asked = mutableSetOf<String>()
        private var redirects = 0

        suspend fun read(url: HttpUrl): Feed {
            val host = url.site
            return when {
                !url.isHttps -> Feed(host, problem = Problem.NOT_ENCRYPTED)
                host !in hosts -> Feed(host, problem = Problem.LOCKED)
                else -> ask(url)
            }
        }

        private suspend fun ask(url: HttpUrl): Feed {
            asked += url.site
            val request = Request.Builder().url(url).build()
            val answer =
                try {
                    withContext(network) { client.newCall(request).executeAsync().use(::answerOf) }
                } catch (_: IOException) {
                    FeedAnswer.Failure(Problem.UNREACHABLE)
                }
            return when (answer) {
                is FeedAnswer.Failure -> Feed(url.site, problem = answer.problem)
                is FeedAnswer.Document -> feedOf(url, answer)
                is FeedAnswer.Redirect -> follow(url, answer)
            }
        }

        private suspend fun feedOf(
            url: HttpUrl,
            document: FeedAnswer.Document,
        ): Feed {
            val entries = withContext(calculation) { entriesOf(document, url) }
            return if (entries == null) Feed(url.site, problem = Problem.NO_FEED) else Feed(url.site, entries)
        }

        private suspend fun follow(
            from: HttpUrl,
            redirect: FeedAnswer.Redirect,
        ): Feed {
            val next = from.resolve(redirect.location)
            redirects += 1
            return if (next == null || redirects > MOST_REDIRECTS) {
                Feed(from.site, problem = Problem.REFUSED)
            } else {
                read(next)
            }
        }
    }

    private data class Kept(
        val feed: Feed,
        /** Without the permission for one of them the app must not show the feed again. */
        val hosts: Set<String>,
        val readAt: Instant,
    )
}

// An address of IP version 6 has brackets, because its last part looks like a port.
private val HttpUrl.site: String
    get() {
        val name = if (':' in host) "[$host]" else host
        return if (port == HTTPS_PORT) name else "$name:$port"
    }

private fun answerOf(response: Response): FeedAnswer {
    val location = response.header("Location")
    return when {
        response.isRedirect && location != null -> {
            FeedAnswer.Redirect(location)
        }

        !response.isSuccessful -> {
            FeedAnswer.Failure(Problem.REFUSED)
        }

        response.body.source().request(LARGEST_ANSWER + 1) -> {
            FeedAnswer.Failure(Problem.TOO_LARGE)
        }

        else -> {
            response.body.run { FeedAnswer.Document(bytes(), contentType()?.charset()) }
        }
    }
}

private fun entriesOf(
    document: FeedAnswer.Document,
    address: HttpUrl,
): List<Feed.Entry>? =
    FeedDocument
        .parse(document.text())
        ?.run { take(MOST_ENTRIES).map { it.toEntry(address) } }

// A link can be a part of an address, which starts at the address of the feed.
private fun FeedDocument.Item.toEntry(feed: HttpUrl): Feed.Entry =
    Feed.Entry(
        title = plainText(title),
        text = plainText(content),
        date = feedDate(date),
        link = if (link.isBlank()) "" else feed.linkTo(link),
    )

private fun HttpUrl.linkTo(address: String): String =
    "${resolve(address) ?: ""}".takeIf { it.length <= LONGEST_LINK }.orEmpty()
