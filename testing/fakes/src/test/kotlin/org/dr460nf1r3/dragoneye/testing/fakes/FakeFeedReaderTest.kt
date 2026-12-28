package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.model.Feed
import org.dr460nf1r3.dragoneye.testing.fakes.contract.FeedReaderContract

class FakeFeedReaderTest : FeedReaderContract() {
    override val reader = FakeFeedReader(listOf(Feed.Entry(title = "A", text = "", date = null, link = "")))
    override val site = "feed.example.org:8443"
    override val other = "feed.example.org:9443"
    override val asked get() = reader.asked

    override fun redirectTo(address: String) {
        reader.redirects[site] = address
    }
}
