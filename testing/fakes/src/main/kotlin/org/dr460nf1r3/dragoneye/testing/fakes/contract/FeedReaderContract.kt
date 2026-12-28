package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.FeedReader
import org.dr460nf1r3.dragoneye.core.dashboard.model.Feed
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems.Problem
import org.junit.Assert.assertEquals
import org.junit.Test

/** The permission of the user is for one host and one port, and a fake that asks more hides a leak of the app. */
abstract class FeedReaderContract {
    protected abstract val reader: FeedReader

    /** A server with a feed of one entry. The [other] one has the same name and another port. */
    protected abstract val site: String

    protected abstract val other: String

    /** The servers that got a request, in their order. */
    protected abstract val asked: List<String>

    /** From now on, [site] sends each request to the [address]. */
    protected abstract fun redirectTo(address: String)

    @Test
    fun `a host without the permission is not asked`() =
        runTest {
            assertEquals(Feed(site, problem = Problem.LOCKED), read())
            assertEquals(emptyList<String>(), asked)
        }

    @Test
    fun `the permission for another port or for the name alone is not enough`() =
        runTest {
            assertEquals(Feed(site, problem = Problem.LOCKED), read(other, site.substringBefore(':')))
            assertEquals(emptyList<String>(), asked)
        }

    @Test
    fun `a permitted host gives its feed, also if it was refused before`() =
        runTest {
            read()

            assertEquals(1, read(site).entries.size)
            assertEquals(listOf(site), asked)
        }

    @Test
    fun `a redirect to a host without the permission ends there and names it`() =
        runTest {
            redirectTo("https://$other/new.xml")

            assertEquals(Feed(other, problem = Problem.LOCKED), read(site))
            assertEquals(listOf(site), asked)
        }

    @Test
    fun `a redirect to a permitted host gives its feed`() =
        runTest {
            redirectTo("https://$other/new.xml")

            val feed = read(site, other)

            assertEquals(other to 1, feed.host to feed.entries.size)
            assertEquals(listOf(site, other), asked)
        }

    private suspend fun read(vararg hosts: String): Feed = reader.read("https://$site/feed.xml", hosts.toSet())
}
