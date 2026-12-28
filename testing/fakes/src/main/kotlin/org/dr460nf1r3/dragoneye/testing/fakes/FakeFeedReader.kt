package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.FeedReader
import org.dr460nf1r3.dragoneye.core.dashboard.model.Feed
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems

/** Has one feed at the host of each address, and gives it only for a permitted host. */
class FakeFeedReader(
    var entries: List<Feed.Entry> = emptyList(),
) : FeedReader {
    /** Each host that got a request. */
    val asked = mutableListOf<String>()

    /** The address that a host sends each request to. */
    val redirects = mutableMapOf<String, String>()

    override suspend fun read(
        address: String,
        hosts: Set<String>,
    ): Feed {
        val host = address.removePrefix("https://").substringBefore('/')
        if (host !in hosts) return Feed(host, problem = NewsItems.Problem.LOCKED)
        asked += host
        return redirects[host]?.let { read(it, hosts) } ?: Feed(host, entries)
    }
}
