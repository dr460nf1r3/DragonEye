package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.FeedReader
import org.dr460nf1r3.dragoneye.core.dashboard.model.Feed
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems

/** Has one feed at the host of each address, and gives it only for a permitted host. */
class FakeFeedReader(
    var entries: List<Feed.Entry> = emptyList(),
) : FeedReader {
    override suspend fun read(
        address: String,
        hosts: Set<String>,
    ): Feed {
        val host = address.removePrefix("https://").substringBefore('/')
        return if (host in hosts) Feed(host, entries) else Feed(host, problem = NewsItems.Problem.LOCKED)
    }
}
