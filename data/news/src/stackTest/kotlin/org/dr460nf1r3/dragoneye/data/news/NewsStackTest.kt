package org.dr460nf1r3.dragoneye.data.news

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.Feed
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems.Problem
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant

class NewsStackTest {
    private val reader = HttpFeedReader(TestStack.client(), Clock.systemUTC())
    private val site = TestStack.feedUrl.removePrefix("https://").substringBefore('/')

    @Test
    fun `reads the feed of the test stack as plain text`() =
        runTest {
            val feed = reader.read(TestStack.feedUrl, setOf(site))

            val first =
                Feed.Entry(
                    title = "The second entry",
                    text = "With markup and a script.",
                    date = Instant.parse("2026-01-02T08:00:00Z"),
                    link = "https://example.org/second",
                )
            assertEquals(null, feed.problem)
            assertEquals(listOf(first.title, "The first entry"), feed.entries.map { it.title })
            assertEquals(first, feed.entries.first())
        }

    @Test
    fun `asks nothing without the permission for the host`() =
        runTest {
            assertEquals(Feed(site, problem = Problem.LOCKED), reader.read(TestStack.feedUrl, emptySet()))
        }
}
