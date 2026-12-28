package org.dr460nf1r3.dragoneye.core.query.target

import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget.Health
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration

class TargetFilterTest {
    private val node = target(pool = "node", url = "http://b:9100/metrics", health = Health.UP)
    private val broken =
        target(pool = "node", url = "http://c:9100/metrics", health = Health.DOWN, error = "connection refused")
    private val fresh = target(pool = "api", url = "http://a:80/metrics", health = Health.UNKNOWN)
    private val all = listOf(node, broken, fresh)

    @Test
    fun `an empty filter accepts all targets`() {
        assertEquals(all, found(TargetFilter()))
    }

    @Test
    fun `accepts a target that passes each part`() {
        assertEquals(listOf(broken), found(TargetFilter(health = setOf(Health.DOWN))))
        assertEquals(listOf(node, broken), found(TargetFilter(pools = setOf("node"))))
        assertEquals(emptyList<ScrapeTarget>(), found(TargetFilter(setOf(Health.DOWN), pools = setOf("api"))))
    }

    @Test
    fun `searches the address, the labels and the error`() {
        assertEquals(listOf(fresh), found(TargetFilter(search = "A:80")))
        assertEquals(listOf(broken), found(TargetFilter(search = " refused ")))
        assertEquals(listOf(fresh), found(TargetFilter(search = "job=api")))
    }

    @Test
    fun `pools and targets with a problem come first`() {
        val pools = all.byPool()

        assertEquals(listOf("node", "api"), pools.map { it.name })
        assertEquals(listOf(broken, node), pools.first().targets)
        assertEquals(1 to 1, pools.first().count(Health.UP) to pools.first().count(Health.DOWN))
    }

    private fun found(filter: TargetFilter) = all.filter(filter::accepts)

    private fun target(
        pool: String,
        url: String,
        health: Health,
        error: String? = null,
    ) = ScrapeTarget(
        pool = pool,
        url = url,
        labels = mapOf("job" to pool),
        health = health,
        lastError = error,
        lastScrape = null,
        scrapeDuration = Duration.ZERO,
        interval = "5s",
    )
}
