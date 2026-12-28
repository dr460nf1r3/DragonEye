package org.dr460nf1r3.dragoneye.data.news

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.QueueDispatcher
import okhttp3.Headers.Companion.headersOf
import org.dr460nf1r3.dragoneye.testing.fakes.contract.FeedReaderContract
import org.junit.Before
import org.junit.Rule

class HttpFeedReaderContractTest : FeedReaderContract() {
    @get:Rule
    val servers = FeedServers()

    override val reader = HttpFeedReader(servers.client, MovingClock())
    override val site get() = servers.site
    override val other get() = servers.otherSite
    override val asked get() =
        List(servers.first.requestCount) { site } + List(servers.second.requestCount) { other }

    @Before
    fun answer() {
        listOf(servers.first, servers.second).forEach {
            it.answerAll(MockResponse(body = "<rss><channel><item><title>A</title></item></channel></rss>"))
        }
    }

    override fun redirectTo(address: String) {
        servers.first.answerAll(MockResponse(code = 302, headers = headersOf("Location", address)))
    }

    private fun MockWebServer.answerAll(response: MockResponse) {
        (dispatcher as QueueDispatcher).setFailFast(response)
    }
}
